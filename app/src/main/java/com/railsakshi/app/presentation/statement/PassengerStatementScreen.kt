package com.railsakshi.app.presentation.statement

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.railsakshi.app.R
import com.railsakshi.app.core.audio.ActiveRecordingState
import com.railsakshi.app.core.audio.PlaybackState
import com.railsakshi.app.core.audio.RecordingPhase
import com.railsakshi.app.domain.model.EvidenceType
import com.railsakshi.app.domain.model.IncidentBundle
import com.railsakshi.app.domain.model.SupportedLanguage
import com.railsakshi.app.domain.model.TranscriptType
import com.railsakshi.app.presentation.common.AudioPlaybackBar
import com.railsakshi.app.presentation.common.AudioWaveformStrip
import com.railsakshi.app.presentation.common.BadgeTone
import com.railsakshi.app.presentation.common.InfoSectionCard
import com.railsakshi.app.presentation.common.PrimaryActionButton
import com.railsakshi.app.presentation.common.ProvenanceBadge
import com.railsakshi.app.presentation.common.RailSakshiTopBar
import com.railsakshi.app.presentation.common.formatDurationSeconds
import com.railsakshi.app.presentation.theme.RailSakshiTokens
import com.railsakshi.app.presentation.theme.TabularNumberStyle

@Composable
fun PassengerStatementScreen(
    incidentId: String,
    bundle: IncidentBundle?,
    recordingState: ActiveRecordingState,
    playbackState: PlaybackState,
    language: SupportedLanguage,
    voiceGuidanceEnabled: Boolean,
    isOnline: Boolean,
    onSpeakPrompt: (String) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onTogglePlayback: (String) -> Unit,
    onSaveDetails: (
        productName: String,
        brand: String,
        packageSize: String,
        quantityText: String,
        printedMrpText: String,
        amountDemandedText: String,
        amountPaidText: String,
        purchaseCompleted: Boolean,
        manualStatement: String
    ) -> Unit,
    onContinueToEvidence: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val spacing = RailSakshiTokens.spacing
    val sem = RailSakshiTokens.colors
    val promptText = stringResource(R.string.passenger_statement_prompt)

    val isRecordingPassenger = recordingState.phase == RecordingPhase.RECORDING &&
        recordingState.incidentId == incidentId

    BackHandler(enabled = isRecordingPassenger) {}

    val savedPassengerAudio = bundle?.evidences?.lastOrNull { it.evidenceType == EvidenceType.PASSENGER_AUDIO }
    val existingStatementText = bundle?.transcripts
        ?.firstOrNull { it.transcriptType == TranscriptType.PASSENGER_STATEMENT }
        ?.effectiveText.orEmpty()

    var productName by remember(bundle?.incident?.id) { mutableStateOf(bundle?.incident?.productName.orEmpty()) }
    var brand by remember(bundle?.incident?.id) { mutableStateOf(bundle?.incident?.brand.orEmpty()) }
    var packageSize by remember(bundle?.incident?.id) { mutableStateOf(bundle?.incident?.packageSize.orEmpty()) }
    var quantity by remember(bundle?.incident?.id) { mutableStateOf((bundle?.incident?.quantity ?: 1).toString()) }
    var printedMrp by remember(bundle?.incident?.id) { mutableStateOf(bundle?.incident?.printedMrp?.toString().orEmpty()) }
    var amountDemanded by remember(bundle?.incident?.id) { mutableStateOf(bundle?.incident?.amountDemanded?.toString().orEmpty()) }
    var amountPaid by remember(bundle?.incident?.id) { mutableStateOf(bundle?.incident?.amountPaid?.toString().orEmpty()) }
    var purchaseCompleted by remember(bundle?.incident?.id) { mutableStateOf(bundle?.incident?.purchaseCompleted ?: true) }
    var manualStatement by remember(existingStatementText) { mutableStateOf(existingStatementText) }

    LaunchedEffect(Unit) {
        if (voiceGuidanceEnabled) {
            onSpeakPrompt(promptText)
        }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.RECORD_AUDIO] == true) {
            onStartRecording()
        }
    }

    Scaffold(
        topBar = {
            RailSakshiTopBar(
                title = stringResource(R.string.passenger_statement_title),
                isOnline = isOnline,
                onBack = { if (!isRecordingPassenger) onBack() }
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
                Text(text = promptText, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Your statement is saved separately from the vendor recording and never merged with it.",
                    style = MaterialTheme.typography.bodySmall
                )
                ProvenanceBadge("SEPARATE PASSENGER AUDIO", BadgeTone.INFO)
            }

            // Passenger Audio Recording Card
            InfoSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Voice Explanation", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = formatDurationSeconds(if (isRecordingPassenger) recordingState.elapsedSeconds else 0L),
                        style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle),
                        color = if (isRecordingPassenger) sem.recording else MaterialTheme.colorScheme.onSurface
                    )
                }

                AudioWaveformStrip(
                    amplitudes = if (isRecordingPassenger) recordingState.waveformHistory else emptyList(),
                    isRecording = isRecordingPassenger
                )

                if (!isRecordingPassenger) {
                    Button(
                        onClick = {
                            val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                needed += Manifest.permission.POST_NOTIFICATIONS
                            }
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartRecording() else permissionsLauncher.launch(needed.toTypedArray())
                        },
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(containerColor = sem.recording, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Default.FiberManualRecord, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("Record Passenger Statement")
                    }
                } else {
                    PrimaryActionButton(
                        text = stringResource(R.string.stop_recording),
                        onClick = onStopRecording
                    )
                }

                if (savedPassengerAudio != null && !isRecordingPassenger) {
                    AudioPlaybackBar(
                        label = "Passenger Statement Audio",
                        isPlaying = playbackState.activeFilePath == savedPassengerAudio.localFilePath && playbackState.isPlaying,
                        positionMs = if (playbackState.activeFilePath == savedPassengerAudio.localFilePath) playbackState.positionMs else 0L,
                        durationMs = if (playbackState.activeFilePath == savedPassengerAudio.localFilePath) playbackState.durationMs else 0L,
                        onTogglePlay = { onTogglePlayback(savedPassengerAudio.localFilePath) }
                    )
                }
            }

            // Structured Claim Fields
            InfoSectionCard {
                Text(text = "Transaction Details (Passenger Claim)", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it },
                    label = { Text("Product / Food Item") },
                    placeholder = { Text("e.g. Rail Neer Water 1L, Standard Tea") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Brand (Optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = packageSize,
                        onValueChange = { packageSize = it },
                        label = { Text("Size (e.g. 1L)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = printedMrp,
                        onValueChange = { printedMrp = it },
                        label = { Text("Printed MRP (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (purchaseCompleted) "Purchase Completed" else "Refused to Purchase",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = purchaseCompleted,
                        onCheckedChange = { purchaseCompleted = it }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountDemanded,
                        onValueChange = { amountDemanded = it },
                        label = { Text("Amount Demanded (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = if (purchaseCompleted) amountPaid else "0",
                        onValueChange = { amountPaid = it },
                        enabled = purchaseCompleted,
                        label = { Text("Amount Paid (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = manualStatement,
                    onValueChange = { manualStatement = it },
                    label = { Text("Written Explanation (Optional)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            PrimaryActionButton(
                text = "Save and Add Supporting Photos",
                enabled = !isRecordingPassenger,
                onClick = {
                    onSaveDetails(
                        productName,
                        brand,
                        packageSize,
                        quantity,
                        printedMrp,
                        amountDemanded,
                        amountPaid,
                        purchaseCompleted,
                        manualStatement
                    )
                    onContinueToEvidence()
                }
            )
        }
    }
}
