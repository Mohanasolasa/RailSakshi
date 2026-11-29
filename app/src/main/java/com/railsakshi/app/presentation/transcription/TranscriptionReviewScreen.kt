package com.railsakshi.app.presentation.transcription

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.railsakshi.app.R
import com.railsakshi.app.core.audio.PlaybackState
import com.railsakshi.app.domain.model.EvidenceType
import com.railsakshi.app.domain.model.IncidentBundle
import com.railsakshi.app.domain.model.Transcript
import com.railsakshi.app.domain.model.TranscriptType
import com.railsakshi.app.domain.model.TranscriptionState
import com.railsakshi.app.presentation.common.AudioPlaybackBar
import com.railsakshi.app.presentation.common.BadgeTone
import com.railsakshi.app.presentation.common.InfoSectionCard
import com.railsakshi.app.presentation.common.PrimaryActionButton
import com.railsakshi.app.presentation.common.ProvenanceBadge
import com.railsakshi.app.presentation.common.RailSakshiTopBar
import com.railsakshi.app.presentation.common.SecondaryActionButton
import com.railsakshi.app.presentation.theme.RailSakshiTokens
import com.railsakshi.app.presentation.viewmodel.EvidenceUiFeedback

@Composable
fun TranscriptionReviewScreen(
    bundle: IncidentBundle?,
    playbackState: PlaybackState,
    feedback: EvidenceUiFeedback,
    isOnline: Boolean,
    onTranscribeAll: () -> Unit,
    onTogglePlayback: (String) -> Unit,
    onSaveCorrection: (transcriptId: String, corrected: String) -> Unit,
    onRunAnalysis: () -> Unit,
    onBack: () -> Unit
) {
    val spacing = RailSakshiTokens.spacing
    val sem = RailSakshiTokens.colors

    val vendorAudio = bundle?.evidences?.lastOrNull { it.evidenceType == EvidenceType.VENDOR_AUDIO }
    val passengerAudio = bundle?.evidences?.lastOrNull { it.evidenceType == EvidenceType.PASSENGER_AUDIO }
    val vendorTranscript = bundle?.transcripts?.firstOrNull { it.transcriptType == TranscriptType.VENDOR_CONVERSATION }
    val passengerTranscript = bundle?.transcripts?.firstOrNull { it.transcriptType == TranscriptType.PASSENGER_STATEMENT }

    Scaffold(
        topBar = {
            RailSakshiTopBar(
                title = stringResource(R.string.transcription_review_title),
                isOnline = isOnline,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            if (feedback.isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            InfoSectionCard {
                Text(
                    text = "Separate Evidence Preservation",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Original audio recordings and automated transcripts are preserved unmodified. Any manual corrections are stored separately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.inkMuted
                )
                SecondaryActionButton(
                    text = if (vendorTranscript?.state == TranscriptionState.FAILED ||
                        passengerTranscript?.state == TranscriptionState.FAILED
                    ) {
                        "Retry Audio Transcription"
                    } else {
                        "Transcribe Audio via Server"
                    },
                    enabled = !feedback.isBusy,
                    onClick = onTranscribeAll
                )
                if (feedback.errorMessage != null) {
                    Text(text = feedback.errorMessage, style = MaterialTheme.typography.bodySmall, color = sem.recording)
                }
                if (feedback.statusMessage != null) {
                    Text(text = feedback.statusMessage, style = MaterialTheme.typography.bodySmall, color = sem.verified)
                }
            }

            TranscriptCard(
                title = "1. Vendor Conversation Transcript",
                audioPath = vendorAudio?.localFilePath,
                transcript = vendorTranscript,
                playbackState = playbackState,
                onTogglePlayback = onTogglePlayback,
                onSaveCorrection = onSaveCorrection
            )

            TranscriptCard(
                title = "2. Independent Passenger Statement Transcript",
                audioPath = passengerAudio?.localFilePath,
                transcript = passengerTranscript,
                playbackState = playbackState,
                onTogglePlayback = onTogglePlayback,
                onSaveCorrection = onSaveCorrection
            )

            PrimaryActionButton(
                text = "Run Evidence Intelligence Analysis",
                enabled = !feedback.isBusy,
                onClick = onRunAnalysis
            )
        }
    }
}

@Composable
private fun TranscriptCard(
    title: String,
    audioPath: String?,
    transcript: Transcript?,
    playbackState: PlaybackState,
    onTogglePlayback: (String) -> Unit,
    onSaveCorrection: (String, String) -> Unit
) {
    val sem = RailSakshiTokens.colors
    var editedText by remember(transcript?.id, transcript?.correctedText, transcript?.originalText) {
        mutableStateOf(transcript?.correctedText ?: transcript?.originalText.orEmpty())
    }

    InfoSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (transcript != null) {
                ProvenanceBadge(
                    label = transcript.state.name,
                    tone = when (transcript.state) {
                        TranscriptionState.COMPLETED -> BadgeTone.VERIFIED
                        TranscriptionState.FAILED -> BadgeTone.RECORDING
                        else -> BadgeTone.NEUTRAL
                    }
                )
            }
        }

        if (audioPath != null) {
            AudioPlaybackBar(
                label = "Original Audio Recording",
                isPlaying = playbackState.activeFilePath == audioPath && playbackState.isPlaying,
                positionMs = if (playbackState.activeFilePath == audioPath) playbackState.positionMs else 0L,
                durationMs = if (playbackState.activeFilePath == audioPath) playbackState.durationMs else 0L,
                onTogglePlay = { onTogglePlayback(audioPath) }
            )
        } else {
            Text(
                text = "No audio file attached for this section.",
                style = MaterialTheme.typography.bodySmall,
                color = sem.inkMuted
            )
        }

        if (transcript != null) {
            Text(
                text = "Language: ${transcript.language.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = sem.inkMuted
            )
            if (!transcript.uncertaintyNote.isNullOrBlank()) {
                Text(
                    text = "Recognition Note: ${transcript.uncertaintyNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.warning
                )
            }
            if (transcript.originalText.isNotBlank()) {
                Text(
                    text = "Original Recognized Text (Read-Only):",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = transcript.originalText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = editedText,
                onValueChange = { editedText = it },
                label = { Text("Passenger-Verified / Corrected Transcript") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryActionButton(
                text = stringResource(R.string.action_save),
                onClick = { onSaveCorrection(transcript.id, editedText) }
            )
        }
    }
}
