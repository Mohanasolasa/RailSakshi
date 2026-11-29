package com.railsakshi.app.presentation.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.railsakshi.app.core.camera.OcrProcessor
import com.railsakshi.app.core.network.SyncScheduler
import com.railsakshi.app.core.speech.SpeechCaptureState
import com.railsakshi.app.core.speech.VoicePromptAndRecognitionManager
import com.railsakshi.app.data.local.preferences.UserPreferencesRepository
import com.railsakshi.app.domain.model.Incident
import com.railsakshi.app.domain.model.IncidentStatus
import com.railsakshi.app.domain.model.Journey
import com.railsakshi.app.domain.model.JourneyStatus
import com.railsakshi.app.domain.model.JourneyType
import com.railsakshi.app.domain.model.SupportedLanguage
import com.railsakshi.app.domain.model.SyncStatus
import com.railsakshi.app.domain.repository.IncidentRepository
import com.railsakshi.app.domain.repository.JourneyRepository
import com.railsakshi.app.domain.usecase.PnrUtsExtractor
import com.railsakshi.app.domain.usecase.TicketExtractionResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class JourneyFormState(
    val journeyType: JourneyType = JourneyType.PNR,
    val identifierInput: String = "",
    val trainNumber: String = "",
    val trainName: String = "",
    val source: String = "",
    val destination: String = "",
    val journeyDate: String = SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).format(Date()),
    val isConfirmationStep: Boolean = false,
    val extractionMessage: String? = null,
    val validationError: String? = null,
    val ocrRawSnippet: String? = null
)

@HiltViewModel
class JourneyViewModel @Inject constructor(
    private val journeyRepository: JourneyRepository,
    private val incidentRepository: IncidentRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val voiceManager: VoicePromptAndRecognitionManager,
    private val ocrProcessor: OcrProcessor,
    private val syncScheduler: SyncScheduler
) : ViewModel() {

    val speechState: StateFlow<SpeechCaptureState> = voiceManager.captureState

    val allJourneys: StateFlow<List<Journey>> = journeyRepository.observeJourneys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allIncidents: StateFlow<List<Incident>> = incidentRepository.observeAllIncidents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _formState = MutableStateFlow(JourneyFormState())
    val formState: StateFlow<JourneyFormState> = _formState.asStateFlow()

    private val _draftIncident = MutableStateFlow<Incident?>(null)
    val draftIncident: StateFlow<Incident?> = _draftIncident.asStateFlow()

    init {
        viewModelScope.launch {
            voiceManager.captureState.collect { capture ->
                val text = capture.finalText
                if (!text.isNullOrBlank()) {
                    applySpokenOrOcrText(text)
                }
            }
        }
        refreshDraftIncident()
    }

    fun refreshDraftIncident() {
        viewModelScope.launch {
            _draftIncident.value = incidentRepository.getLatestDraftIncident()
        }
    }

    fun observeJourney(journeyId: String): Flow<Journey?> =
        journeyRepository.observeJourney(journeyId)

    fun observeIncidentsForJourney(journeyId: String): Flow<List<Incident>> =
        incidentRepository.observeIncidentsForJourney(journeyId)

    fun speakWelcomePrompt(promptText: String, language: SupportedLanguage, enabled: Boolean) {
        voiceManager.speakPrompt(promptText, language, enabled)
    }

    fun startVoiceTicketInput(language: SupportedLanguage) {
        voiceManager.clearCaptureState()
        voiceManager.startListening(language)
    }

    fun stopVoiceTicketInput() {
        voiceManager.stopListening()
    }

    fun updateJourneyType(type: JourneyType) {
        _formState.value = _formState.value.copy(
            journeyType = type,
            validationError = null
        )
    }

    fun updateIdentifier(value: String) {
        _formState.value = _formState.value.copy(
            identifierInput = value,
            validationError = null,
            isConfirmationStep = false
        )
    }

    fun updateTrainDetails(
        trainNumber: String = _formState.value.trainNumber,
        trainName: String = _formState.value.trainName,
        source: String = _formState.value.source,
        destination: String = _formState.value.destination,
        journeyDate: String = _formState.value.journeyDate
    ) {
        _formState.value = _formState.value.copy(
            trainNumber = trainNumber,
            trainName = trainName,
            source = source,
            destination = destination,
            journeyDate = journeyDate
        )
    }

    fun processTicketImage(uri: Uri) {
        viewModelScope.launch {
            val result = ocrProcessor.processUri(uri)
            if (result.error != null) {
                _formState.value = _formState.value.copy(validationError = result.error)
                return@launch
            }
            if (result.rawText.isNotBlank()) {
                _formState.value = _formState.value.copy(ocrRawSnippet = result.rawText)
                applySpokenOrOcrText(result.rawText)
            } else {
                _formState.value = _formState.value.copy(
                    validationError = "No readable ticket numbers detected in image. Enter PNR or UTS manually."
                )
            }
        }
    }

    fun applySpokenOrOcrText(raw: String) {
        when (val result = PnrUtsExtractor.extractFromSpeechOrText(raw, _formState.value.journeyType)) {
            is TicketExtractionResult.Valid -> {
                _formState.value = _formState.value.copy(
                    journeyType = result.journeyType,
                    identifierInput = result.identifier,
                    isConfirmationStep = true,
                    extractionMessage = "Detected ${result.journeyType.name} number ${result.identifier}. Please confirm before saving.",
                    validationError = null
                )
            }
            is TicketExtractionResult.Uncertain -> {
                _formState.value = _formState.value.copy(
                    journeyType = result.suggestedType ?: _formState.value.journeyType,
                    identifierInput = result.candidateDigits,
                    isConfirmationStep = false,
                    extractionMessage = null,
                    validationError = result.reason
                )
            }
            is TicketExtractionResult.Invalid -> {
                _formState.value = _formState.value.copy(
                    isConfirmationStep = false,
                    validationError = result.reason
                )
            }
        }
    }

    fun reviewManualTicketForConfirmation() {
        val current = _formState.value
        when (val check = PnrUtsExtractor.validateManualEntry(current.journeyType, current.identifierInput)) {
            is TicketExtractionResult.Valid -> {
                _formState.value = current.copy(
                    identifierInput = check.identifier,
                    isConfirmationStep = true,
                    extractionMessage = "Verify ${check.journeyType.name} ${check.identifier} and train details.",
                    validationError = null
                )
            }
            is TicketExtractionResult.Invalid -> {
                _formState.value = current.copy(validationError = check.reason)
            }
            is TicketExtractionResult.Uncertain -> {
                _formState.value = current.copy(validationError = check.reason)
            }
        }
    }

    fun editBeforeConfirm() {
        _formState.value = _formState.value.copy(isConfirmationStep = false)
    }

    fun confirmAndSaveJourney(onSaved: (String) -> Unit) {
        val current = _formState.value
        val check = PnrUtsExtractor.validateManualEntry(current.journeyType, current.identifierInput)
        if (check !is TicketExtractionResult.Valid) {
            _formState.value = current.copy(
                validationError = (check as? TicketExtractionResult.Invalid)?.reason ?: "Invalid ticket number."
            )
            return
        }

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val journeyId = UUID.randomUUID().toString()
            val journey = Journey(
                id = journeyId,
                journeyType = check.journeyType,
                identifier = check.identifier,
                trainNumber = current.trainNumber.trim(),
                trainName = current.trainName.trim(),
                source = current.source.trim().uppercase(),
                destination = current.destination.trim().uppercase(),
                journeyDate = current.journeyDate.trim(),
                status = JourneyStatus.ACTIVE,
                // Authorised IRCTC/CRIS lookup requires external credentials; manual entry is marked unverified.
                isVerified = false,
                syncStatus = SyncStatus.PENDING_SYNC,
                createdAt = now,
                updatedAt = now
            )
            journeyRepository.saveJourney(journey)
            preferencesRepository.setActiveJourneyId(journeyId)
            val prefs = preferencesRepository.preferences.first()
            syncScheduler.enqueueSync(prefs.autoSyncOnWifiOnly)
            _formState.value = JourneyFormState()
            onSaved(journeyId)
        }
    }

    fun updateJourneyStatus(journeyId: String, status: JourneyStatus) {
        viewModelScope.launch {
            journeyRepository.updateJourneyStatus(journeyId, status)
        }
    }

    fun createNewIncident(journeyId: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val incidentId = UUID.randomUUID().toString()
            val incident = Incident(
                id = incidentId,
                journeyId = journeyId,
                productName = null,
                brand = null,
                packageSize = null,
                quantity = 1,
                printedMrp = null,
                amountDemanded = null,
                amountPaid = null,
                purchaseCompleted = true,
                status = IncidentStatus.DRAFT,
                syncStatus = SyncStatus.LOCAL_ONLY,
                complaintReference = null,
                createdAt = now,
                updatedAt = now
            )
            incidentRepository.createOrUpdateIncident(incident)
            _draftIncident.value = incident
            onCreated(incidentId)
        }
    }

    fun deleteIncident(incidentId: String) {
        viewModelScope.launch {
            incidentRepository.deleteIncident(incidentId)
            refreshDraftIncident()
        }
    }
}
