package com.railsakshi.app.presentation.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.railsakshi.app.core.audio.ActiveRecordingState
import com.railsakshi.app.core.audio.AudioPlaybackManager
import com.railsakshi.app.core.audio.AudioRecorderController
import com.railsakshi.app.core.audio.PlaybackState
import com.railsakshi.app.core.audio.RecordingPhase
import com.railsakshi.app.core.camera.OcrProcessor
import com.railsakshi.app.core.camera.ProductOcrResult
import com.railsakshi.app.core.network.SyncScheduler
import com.railsakshi.app.core.report.IncidentReportGenerator
import com.railsakshi.app.core.speech.SpeechTranscriptionService
import com.railsakshi.app.core.speech.VoicePromptAndRecognitionManager
import com.railsakshi.app.core.storage.EvidenceStorageManager
import com.railsakshi.app.data.local.preferences.UserPreferencesRepository
import com.railsakshi.app.domain.model.Evidence
import com.railsakshi.app.domain.model.EvidenceType
import com.railsakshi.app.domain.model.IncidentBundle
import com.railsakshi.app.domain.model.IncidentStatus
import com.railsakshi.app.domain.model.SupportedLanguage
import com.railsakshi.app.domain.model.SyncStatus
import com.railsakshi.app.domain.model.Transcript
import com.railsakshi.app.domain.model.TranscriptType
import com.railsakshi.app.domain.model.TranscriptionState
import com.railsakshi.app.domain.repository.IncidentRepository
import com.railsakshi.app.domain.usecase.RunEvidenceAnalysisUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject

data class EvidenceUiFeedback(
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val lastOcrResult: ProductOcrResult? = null,
    val exportedPdfUri: Uri? = null,
    val exportedPdfFileName: String? = null
)

@HiltViewModel
class IncidentFlowViewModel @Inject constructor(
    private val incidentRepository: IncidentRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val recorderController: AudioRecorderController,
    private val playbackManager: AudioPlaybackManager,
    private val storageManager: EvidenceStorageManager,
    private val ocrProcessor: OcrProcessor,
    private val speechTranscriptionService: SpeechTranscriptionService,
    private val voiceManager: VoicePromptAndRecognitionManager,
    private val runEvidenceAnalysisUseCase: RunEvidenceAnalysisUseCase,
    private val reportGenerator: IncidentReportGenerator,
    private val syncScheduler: SyncScheduler
) : ViewModel() {

    private val _bundle = MutableStateFlow<IncidentBundle?>(null)
    val bundle: StateFlow<IncidentBundle?> = _bundle.asStateFlow()

    val recordingState: StateFlow<ActiveRecordingState> = recorderController.state
    val playbackState: StateFlow<PlaybackState> = playbackManager.playbackState

    private val _feedback = MutableStateFlow(EvidenceUiFeedback())
    val feedback: StateFlow<EvidenceUiFeedback> = _feedback.asStateFlow()

    private var boundIncidentId: String? = null

    init {
        viewModelScope.launch {
            recorderController.state.collectLatest { recState ->
                if (recState.phase == RecordingPhase.SAVED &&
                    !recState.filePath.isNullOrBlank() &&
                    !recState.incidentId.isNullOrBlank()
                ) {
                    persistRecordedAudioEvidence(
                        incidentId = recState.incidentId,
                        evidenceTag = recState.evidenceTag ?: "vendor",
                        filePath = recState.filePath
                    )
                }
            }
        }
    }

    fun bindIncident(incidentId: String) {
        if (boundIncidentId == incidentId) return
        boundIncidentId = incidentId
        viewModelScope.launch {
            incidentRepository.observeIncidentBundle(incidentId).collectLatest { latest ->
                _bundle.value = latest
                val existingPdfPath = latest?.report?.localFilePath
                if (!existingPdfPath.isNullOrBlank() && _feedback.value.exportedPdfUri == null) {
                    val pdfFile = File(existingPdfPath)
                    if (pdfFile.exists() && pdfFile.length() > 0L) {
                        _feedback.value = _feedback.value.copy(
                            exportedPdfUri = reportGenerator.getShareUri(pdfFile),
                            exportedPdfFileName = pdfFile.name
                        )
                    }
                }
            }
        }
    }

    fun speakInstruction(text: String, language: SupportedLanguage, enabled: Boolean) {
        voiceManager.speakPrompt(text, language, enabled)
    }

    fun startVendorRecording(incidentId: String) {
        viewModelScope.launch {
            incidentRepository.updateIncidentStatus(incidentId, IncidentStatus.RECORDING_VENDOR)
            val result = recorderController.startRecording(incidentId, TAG_VENDOR)
            result.onFailure { err ->
                _feedback.value = _feedback.value.copy(errorMessage = err.message)
            }
        }
    }

    fun startPassengerStatementRecording(incidentId: String) {
        viewModelScope.launch {
            incidentRepository.updateIncidentStatus(incidentId, IncidentStatus.RECORDING_PASSENGER)
            val result = recorderController.startRecording(incidentId, TAG_PASSENGER)
            result.onFailure { err ->
                _feedback.value = _feedback.value.copy(errorMessage = err.message)
            }
        }
    }

    fun stopActiveRecording() {
        recorderController.stopRecording()
    }

    fun discardActiveRecording() {
        recorderController.discardActiveRecording()
    }

    private suspend fun persistRecordedAudioEvidence(
        incidentId: String,
        evidenceTag: String,
        filePath: String
    ) {
        val evidenceType = if (evidenceTag == TAG_PASSENGER) {
            EvidenceType.PASSENGER_AUDIO
        } else {
            EvidenceType.VENDOR_AUDIO
        }
        val existingForType = incidentRepository.getEvidencesForIncident(incidentId)
            .firstOrNull { it.localFilePath == filePath }
        if (existingForType != null) return

        val evidenceId = UUID.randomUUID().toString()
        val evidence = Evidence(
            id = evidenceId,
            incidentId = incidentId,
            evidenceType = evidenceType,
            localFilePath = filePath,
            remoteFilePath = null,
            mimeType = "audio/mp4",
            fileSize = storageManager.fileSize(filePath),
            ocrRawText = null,
            ocrExtractedJson = null,
            syncStatus = SyncStatus.PENDING_SYNC,
            createdAt = System.currentTimeMillis()
        )
        incidentRepository.saveEvidence(evidence)

        // Ensure an initial pending transcript entry exists linked to this audio evidence
        val prefs = preferencesRepository.preferences.first()
        val transcriptType = if (evidenceType == EvidenceType.PASSENGER_AUDIO) {
            TranscriptType.PASSENGER_STATEMENT
        } else {
            TranscriptType.VENDOR_CONVERSATION
        }
        incidentRepository.saveTranscript(
            Transcript(
                id = UUID.randomUUID().toString(),
                incidentId = incidentId,
                evidenceId = evidenceId,
                transcriptType = transcriptType,
                language = prefs.language.code,
                originalText = "",
                correctedText = null,
                uncertaintyNote = "Not transcribed yet. Run transcription or enter manually.",
                state = TranscriptionState.NOT_STARTED,
                createdAt = System.currentTimeMillis()
            )
        )
        recorderController.resetState()
    }

    fun deleteAudioEvidence(evidence: Evidence) {
        viewModelScope.launch {
            playbackManager.stop()
            incidentRepository.deleteEvidence(evidence)
            _feedback.value = _feedback.value.copy(statusMessage = "Recording discarded.")
        }
    }

    fun toggleAudioPlayback(filePath: String) {
        playbackManager.togglePlayPause(filePath)
    }

    fun stopAudioPlayback() {
        playbackManager.stop()
    }

    fun savePassengerTransactionDetails(
        productName: String,
        brand: String,
        packageSize: String,
        quantityText: String,
        printedMrpText: String,
        amountDemandedText: String,
        amountPaidText: String,
        purchaseCompleted: Boolean,
        manualStatementText: String? = null
    ) {
        val currentBundle = _bundle.value ?: return
        viewModelScope.launch {
            val inc = currentBundle.incident
            val qty = quantityText.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val mrp = printedMrpText.toDoubleOrNull()
            val demanded = amountDemandedText.toDoubleOrNull()
            val paid = if (purchaseCompleted) amountPaidText.toDoubleOrNull() else 0.0

            val updated = inc.copy(
                productName = productName.trim().takeIf { it.isNotEmpty() },
                brand = brand.trim().takeIf { it.isNotEmpty() },
                packageSize = packageSize.trim().takeIf { it.isNotEmpty() },
                quantity = qty,
                printedMrp = mrp,
                amountDemanded = demanded,
                amountPaid = paid,
                purchaseCompleted = purchaseCompleted,
                status = IncidentStatus.EVIDENCE_COLLECTED,
                syncStatus = SyncStatus.PENDING_SYNC,
                updatedAt = System.currentTimeMillis()
            )
            incidentRepository.createOrUpdateIncident(updated)

            if (!manualStatementText.isNullOrBlank()) {
                val existingPassengerTranscript = currentBundle.transcripts
                    .firstOrNull { it.transcriptType == TranscriptType.PASSENGER_STATEMENT }
                if (existingPassengerTranscript != null) {
                    incidentRepository.updateCorrectedTranscript(
                        existingPassengerTranscript.id,
                        manualStatementText.trim()
                    )
                }
            }
            _feedback.value = _feedback.value.copy(statusMessage = "Details saved offline.")
        }
    }

    fun createPhotoTargetFile(incidentId: String, evidenceType: EvidenceType): Result<File> {
        val prefix = if (evidenceType == EvidenceType.RECEIPT_IMAGE) "receipt" else "product"
        return runCatching { storageManager.createImageFile(incidentId, prefix) }
    }

    fun attachCapturedImageFile(incidentId: String, file: File, evidenceType: EvidenceType) {
        viewModelScope.launch {
            _feedback.value = _feedback.value.copy(isBusy = true, errorMessage = null)
            val ocr = ocrProcessor.processImageFile(file)
            saveImageEvidenceWithOcr(incidentId, file, evidenceType, ocr)
        }
    }

    fun attachGalleryImageUri(incidentId: String, uri: Uri, evidenceType: EvidenceType) {
        viewModelScope.launch {
            _feedback.value = _feedback.value.copy(isBusy = true, errorMessage = null)
            val prefix = if (evidenceType == EvidenceType.RECEIPT_IMAGE) "receipt" else "product"
            val copied = runCatching { storageManager.copyUriToAppPrivateImage(uri, incidentId, prefix) }
            copied.onSuccess { file ->
                val ocr = ocrProcessor.processImageFile(file)
                saveImageEvidenceWithOcr(incidentId, file, evidenceType, ocr)
            }.onFailure { err ->
                _feedback.value = _feedback.value.copy(
                    isBusy = false,
                    errorMessage = err.message ?: "Failed to import selected image."
                )
            }
        }
    }

    private suspend fun saveImageEvidenceWithOcr(
        incidentId: String,
        file: File,
        evidenceType: EvidenceType,
        ocr: ProductOcrResult
    ) {
        val evidence = Evidence(
            id = UUID.randomUUID().toString(),
            incidentId = incidentId,
            evidenceType = evidenceType,
            localFilePath = file.absolutePath,
            remoteFilePath = null,
            mimeType = "image/jpeg",
            fileSize = file.length(),
            ocrRawText = ocr.rawText.takeIf { it.isNotBlank() },
            ocrExtractedJson = null,
            syncStatus = SyncStatus.PENDING_SYNC,
            createdAt = System.currentTimeMillis()
        )
        incidentRepository.saveEvidence(evidence)

        val currentIncident = _bundle.value?.incident
        if (currentIncident != null) {
            val updated = currentIncident.copy(
                productName = currentIncident.productName ?: ocr.productName,
                brand = currentIncident.brand ?: ocr.brand,
                packageSize = currentIncident.packageSize ?: ocr.packageSize,
                printedMrp = currentIncident.printedMrp ?: ocr.printedMrp,
                status = IncidentStatus.EVIDENCE_COLLECTED,
                syncStatus = SyncStatus.PENDING_SYNC,
                updatedAt = System.currentTimeMillis()
            )
            incidentRepository.createOrUpdateIncident(updated)
        }

        _feedback.value = _feedback.value.copy(
            isBusy = false,
            lastOcrResult = ocr,
            statusMessage = if (ocr.error != null) ocr.error else "Photo saved and OCR fields extracted for review."
        )
    }

    fun transcribeAllAudio() {
        val currentBundle = _bundle.value ?: return
        viewModelScope.launch {
            _feedback.value = _feedback.value.copy(isBusy = true, errorMessage = null)
            val prefs = preferencesRepository.preferences.first()
            val audioEvidences = currentBundle.evidences.filter {
                it.evidenceType == EvidenceType.VENDOR_AUDIO || it.evidenceType == EvidenceType.PASSENGER_AUDIO
            }
            if (audioEvidences.isEmpty()) {
                _feedback.value = _feedback.value.copy(
                    isBusy = false,
                    errorMessage = "No audio recordings found to transcribe."
                )
                return@launch
            }

            var anyFailure: String? = null
            for (ev in audioEvidences) {
                val transcriptType = if (ev.evidenceType == EvidenceType.PASSENGER_AUDIO) {
                    TranscriptType.PASSENGER_STATEMENT
                } else {
                    TranscriptType.VENDOR_CONVERSATION
                }
                val existing = currentBundle.transcripts.firstOrNull { it.evidenceId == ev.id }
                val baseId = existing?.id ?: UUID.randomUUID().toString()

                incidentRepository.saveTranscript(
                    Transcript(
                        id = baseId,
                        incidentId = currentBundle.incident.id,
                        evidenceId = ev.id,
                        transcriptType = transcriptType,
                        language = existing?.language ?: prefs.language.code,
                        originalText = existing?.originalText.orEmpty(),
                        correctedText = existing?.correctedText,
                        uncertaintyNote = "Transcribing...",
                        state = TranscriptionState.IN_PROGRESS,
                        createdAt = existing?.createdAt ?: System.currentTimeMillis()
                    )
                )

                val result = speechTranscriptionService.transcribeRecordedAudio(
                    audioFile = File(ev.localFilePath),
                    language = prefs.language,
                    incidentId = currentBundle.incident.id,
                    evidenceId = ev.id,
                    transcriptType = transcriptType
                )

                if (result.success) {
                    incidentRepository.saveTranscript(
                        Transcript(
                            id = baseId,
                            incidentId = currentBundle.incident.id,
                            evidenceId = ev.id,
                            transcriptType = transcriptType,
                            language = result.detectedLanguage,
                            originalText = result.transcriptText,
                            correctedText = existing?.correctedText,
                            uncertaintyNote = result.uncertaintyNote,
                            state = TranscriptionState.COMPLETED,
                            createdAt = existing?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                } else {
                    anyFailure = result.errorMessage
                    incidentRepository.saveTranscript(
                        Transcript(
                            id = baseId,
                            incidentId = currentBundle.incident.id,
                            evidenceId = ev.id,
                            transcriptType = transcriptType,
                            language = existing?.language ?: prefs.language.code,
                            originalText = existing?.originalText.orEmpty(),
                            correctedText = existing?.correctedText,
                            uncertaintyNote = result.errorMessage,
                            state = TranscriptionState.FAILED,
                            createdAt = existing?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                }
            }

            _feedback.value = _feedback.value.copy(
                isBusy = false,
                statusMessage = if (anyFailure == null) "Transcription completed." else null,
                errorMessage = anyFailure
            )
        }
    }

    fun updateTranscriptCorrection(transcriptId: String, correctedText: String) {
        viewModelScope.launch {
            incidentRepository.updateCorrectedTranscript(
                transcriptId = transcriptId,
                correctedText = correctedText.trim().takeIf { it.isNotEmpty() }
            )
            _feedback.value = _feedback.value.copy(statusMessage = "Corrected transcript saved (original preserved).")
        }
    }

    fun runEvidenceAnalysis(allowRemoteAi: Boolean) {
        val currentBundle = _bundle.value ?: return
        viewModelScope.launch {
            _feedback.value = _feedback.value.copy(isBusy = true, errorMessage = null)
            val productEvidence = currentBundle.evidences.firstOrNull {
                it.evidenceType == EvidenceType.PRODUCT_IMAGE
            }
            val parsedOcr = productEvidence?.ocrRawText?.let { OcrProcessor.parseProductText(it) }

            val analysis = runEvidenceAnalysisUseCase(
                incident = currentBundle.incident,
                evidences = currentBundle.evidences,
                transcripts = currentBundle.transcripts,
                ocrExtractedMrp = parsedOcr?.printedMrp,
                ocrProductName = parsedOcr?.productName,
                allowRemoteAi = allowRemoteAi
            )
            incidentRepository.saveAnalysis(analysis)
            incidentRepository.updateIncidentStatus(currentBundle.incident.id, IncidentStatus.ANALYZED)

            val updatedBundle = incidentRepository.getIncidentBundle(currentBundle.incident.id)
            if (updatedBundle != null) {
                val draftReport = reportGenerator.generateDraftReport(updatedBundle, updatedBundle.report)
                incidentRepository.saveReport(draftReport)
            }

            _feedback.value = _feedback.value.copy(
                isBusy = false,
                statusMessage = "Evidence analysis complete. Review findings carefully."
            )
        }
    }

    fun markAnalysisReviewed() {
        val incidentId = _bundle.value?.incident?.id ?: return
        viewModelScope.launch {
            incidentRepository.markAnalysisReviewed(incidentId)
        }
    }

    fun regenerateReportAndSave(customSummary: String? = null) {
        val currentBundle = _bundle.value ?: return
        viewModelScope.launch {
            val baseReport = reportGenerator.generateDraftReport(currentBundle, currentBundle.report)
            val finalReport = if (!customSummary.isNullOrBlank()) {
                baseReport.copy(complaintSummary = customSummary.trim())
            } else {
                baseReport
            }
            incidentRepository.saveReport(finalReport)
            _feedback.value = _feedback.value.copy(statusMessage = "Report draft updated.")
        }
    }

    fun approveReport() {
        val currentBundle = _bundle.value ?: return
        viewModelScope.launch {
            if (currentBundle.report == null) {
                val draft = reportGenerator.generateDraftReport(currentBundle, null)
                incidentRepository.saveReport(draft.copy(passengerApproved = true))
            } else {
                incidentRepository.approveReport(currentBundle.incident.id, true)
            }
            val prefs = preferencesRepository.preferences.first()
            syncScheduler.enqueueSync(prefs.autoSyncOnWifiOnly)
            _feedback.value = _feedback.value.copy(statusMessage = "Report approved by passenger.")
        }
    }

    fun generateAndPreparePdf() {
        val currentBundle = _bundle.value ?: return
        viewModelScope.launch {
            _feedback.value = _feedback.value.copy(isBusy = true, errorMessage = null)
            val report = currentBundle.report ?: reportGenerator.generateDraftReport(currentBundle, null)
            val pdfResult = reportGenerator.exportPdfReport(currentBundle, report)
            pdfResult.onSuccess { file ->
                val updatedReport = report.copy(localFilePath = file.absolutePath)
                incidentRepository.saveReport(updatedReport)
                val uri = reportGenerator.getShareUri(file)
                _feedback.value = _feedback.value.copy(
                    isBusy = false,
                    exportedPdfUri = uri,
                    exportedPdfFileName = file.name,
                    statusMessage = "PDF saved: ${file.name}"
                )
            }.onFailure { err ->
                _feedback.value = _feedback.value.copy(
                    isBusy = false,
                    errorMessage = err.message ?: "Failed to generate PDF report."
                )
            }
        }
    }

    fun saveManualComplaintReference(reference: String) {
        val incidentId = _bundle.value?.incident?.id ?: return
        viewModelScope.launch {
            incidentRepository.saveComplaintReference(
                incidentId = incidentId,
                reference = reference.trim().takeIf { it.isNotEmpty() }
            )
            val prefs = preferencesRepository.preferences.first()
            syncScheduler.enqueueSync(prefs.autoSyncOnWifiOnly)
            _feedback.value = _feedback.value.copy(statusMessage = "Complaint reference saved.")
        }
    }

    fun clearFeedback() {
        _feedback.value = _feedback.value.copy(statusMessage = null, errorMessage = null)
    }

    companion object {
        const val TAG_VENDOR = "vendor"
        const val TAG_PASSENGER = "passenger"
    }
}
