package com.railsakshi.app.presentation.recording

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.railsakshi.app.R
import com.railsakshi.app.core.audio.ActiveRecordingState
import com.railsakshi.app.core.audio.PlaybackState
import com.railsakshi.app.core.audio.RecordingPhase
import com.railsakshi.app.domain.model.Evidence
import com.railsakshi.app.domain.model.EvidenceType
import com.railsakshi.app.domain.model.IncidentBundle
import com.railsakshi.app.presentation.common.AudioPlaybackBar
import com.railsakshi.app.presentation.common.AudioWaveformStrip
import com.railsakshi.app.presentation.common.BadgeTone
import com.railsakshi.app.presentation.common.DestructiveActionButton
import com.railsakshi.app.presentation.common.InfoSectionCard
import com.railsakshi.app.presentation.common.PrimaryActionButton
import com.railsakshi.app.presentation.common.ProvenanceBadge
import com.railsakshi.app.presentation.common.RailSakshiTopBar
import com.railsakshi.app.presentation.common.SecondaryActionButton
import com.railsakshi.app.presentation.common.formatDurationSeconds
import com.railsakshi.app.presentation.theme.RailSakshiTokens
import com.railsakshi.app.presentation.theme.TabularNumberStyle

@Composable
fun VendorRecordingScreen(
    incidentId: String,
    bundle: IncidentBundle?,
    recordingState: ActiveRecordingState,
    playbackState: PlaybackState,
    isOnline: Boolean,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onDiscardActiveRecording: () -> Unit,
    onDeleteSavedRecording: (Evidence) -> Unit,
    onTogglePlayback: (String) -> Unit,
    onProceedToStatement: () -> Unit,
    onSkipToEvidence: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val spacing = RailSakshiTokens.spacing
    val sem = RailSakshiTokens.colors
    val isRecordingVendor = recordingState.phase == RecordingPhase.RECORDING &&
        recordingState.incidentId == incidentId

    var permissionDeniedError by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var evidenceToDelete by remember { mutableStateOf<Evidence?>(null) }
    var showBackBlockedNotice by remember { mutableStateOf(false) }

    // Prevent accidental back navigation while recording is active
    BackHandler(enabled = isRecordingVendor) {
        showBackBlockedNotice = true
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val micGranted = grants[Manifest.permission.RECORD_AUDIO] == true
        if (micGranted) {
            permissionDeniedError = null
            onStartRecording()
        } else {
            permissionDeniedError = "Microphone permission is required to record vendor interaction. You can continue with manual statement or photo evidence."
        }
    }

    val savedVendorAudio = bundle?.evidences?.lastOrNull { it.evidenceType == EvidenceType.VENDOR_AUDIO }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard Active Recording?") },
            text = { Text(stringResource(R.string.discard_recording_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onDiscardActiveRecording()
                }) {
                    Text(stringResource(R.string.action_discard), color = sem.recording)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (evidenceToDelete != null) {
        AlertDialog(
            onDismissRequest = { evidenceToDelete = null },
            title = { Text("Delete Saved Vendor Audio?") },
            text = { Text(stringResource(R.string.discard_recording_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    evidenceToDelete?.let(onDeleteSavedRecording)
                    evidenceToDelete = null
                }) {
                    Text(stringResource(R.string.action_discard), color = sem.recording)
                }
            },
            dismissButton = {
                TextButton(onClick = { evidenceToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            RailSakshiTopBar(
                title = stringResource(R.string.vendor_recording_title),
                isOnline = isOnline,
                onBack = {
                    if (isRecordingVendor) {
                        showBackBlockedNotice = true
                    } else {
                        onBack()
                    }
                }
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
            InfoSectionCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Explicit Transaction Documentation",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = stringResource(R.string.vendor_recording_instruction),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (showBackBlockedNotice && isRecordingVendor) {
                InfoSectionCard(containerColor = sem.warningContainer, borderColor = sem.warning) {
                    Text(
                        text = "Stop or discard the active recording before leaving this screen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = sem.warning
                    )
                }
            }

            // Recording Control Card
            InfoSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isRecordingVendor) {
                        ProvenanceBadge(stringResource(R.string.recording_active_badge), BadgeTone.RECORDING)
                    } else {
                        ProvenanceBadge(
                            if (savedVendorAudio != null) "ORIGINAL AUDIO PRESERVED" else "READY TO RECORD",
                            if (savedVendorAudio != null) BadgeTone.VERIFIED else BadgeTone.NEUTRAL
                        )
                    }
                    Text(
                        text = formatDurationSeconds(if (isRecordingVendor) recordingState.elapsedSeconds else 0L),
                        style = MaterialTheme.typography.headlineMedium.merge(TabularNumberStyle),
                        color = if (isRecordingVendor) sem.recording else MaterialTheme.colorScheme.onSurface
                    )
                }

                AudioWaveformStrip(
                    amplitudes = if (isRecordingVendor) recordingState.waveformHistory else emptyList(),
                    isRecording = isRecordingVendor
                )

                if (recordingState.phase == RecordingPhase.ERROR && recordingState.errorMessage != null) {
                    Text(
                        text = recordingState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = sem.recording
                    )
                }
                if (permissionDeniedError != null) {
                    Text(
                        text = permissionDeniedError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = sem.recording
                    )
                }

                if (!isRecordingVendor) {
                    Button(
                        onClick = {
                            val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                needed += Manifest.permission.POST_NOTIFICATIONS
                            }
                            val micGranted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (micGranted) {
                                permissionDeniedError = null
                                onStartRecording()
                            } else {
                                permissionsLauncher.launch(needed.toTypedArray())
                            }
                        },
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = sem.recording,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Default.FiberManualRecord, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text(stringResource(R.string.start_recording), style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    PrimaryActionButton(
                        text = stringResource(R.string.stop_recording),
                        onClick = onStopRecording
                    )
                    DestructiveActionButton(
                        text = stringResource(R.string.action_discard),
                        onClick = { showDiscardDialog = true }
                    )
                }
            }

            // Saved playback
            if (savedVendorAudio != null && !isRecordingVendor) {
                InfoSectionCard {
                    Text(text = "Saved Vendor Audio", style = MaterialTheme.typography.titleMedium)
                    AudioPlaybackBar(
                        label = "Vendor Interaction (${savedVendorAudio.fileSize / 1024} KB)",
                        isPlaying = playbackState.activeFilePath == savedVendorAudio.localFilePath && playbackState.isPlaying,
                        positionMs = if (playbackState.activeFilePath == savedVendorAudio.localFilePath) playbackState.positionMs else 0L,
                        durationMs = if (playbackState.activeFilePath == savedVendorAudio.localFilePath) playbackState.durationMs else 0L,
                        onTogglePlay = { onTogglePlayback(savedVendorAudio.localFilePath) }
                    )
                    if (playbackState.error != null) {
                        Text(text = playbackState.error, style = MaterialTheme.typography.bodySmall, color = sem.recording)
                    }
                    DestructiveActionButton(
                        text = "Discard Saved Audio",
                        onClick = { evidenceToDelete = savedVendorAudio }
                    )
                }
            }

            PrimaryActionButton(
                text = "Next: Independent Passenger Statement",
                enabled = !isRecordingVendor,
                onClick = onProceedToStatement
            )

            SecondaryActionButton(
                text = "Skip to Product / Receipt Photo",
                enabled = !isRecordingVendor,
                onClick = onSkipToEvidence
            )
        }
    }
}
