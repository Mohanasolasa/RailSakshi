package com.railsakshi.app.presentation.journey

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.railsakshi.app.R
import com.railsakshi.app.core.speech.SpeechCaptureState
import com.railsakshi.app.domain.model.JourneyType
import com.railsakshi.app.domain.model.SupportedLanguage
import com.railsakshi.app.presentation.common.BadgeTone
import com.railsakshi.app.presentation.common.InfoSectionCard
import com.railsakshi.app.presentation.common.PrimaryActionButton
import com.railsakshi.app.presentation.common.ProvenanceBadge
import com.railsakshi.app.presentation.common.RailSakshiTopBar
import com.railsakshi.app.presentation.common.SecondaryActionButton
import com.railsakshi.app.presentation.theme.RailSakshiTokens
import com.railsakshi.app.presentation.viewmodel.JourneyFormState
import com.railsakshi.app.presentation.viewmodel.JourneyViewModel

@Composable
fun JourneyRegistrationScreen(
    formState: JourneyFormState,
    speechState: SpeechCaptureState,
    language: SupportedLanguage,
    voiceGuidanceEnabled: Boolean,
    isOnline: Boolean,
    viewModel: JourneyViewModel,
    onJourneySaved: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val spacing = RailSakshiTokens.spacing
    val sem = RailSakshiTokens.colors
    val promptText = stringResource(R.string.journey_voice_prompt)

    var micPermissionNotice by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionNotice = null
            viewModel.startVoiceTicketInput(language)
        } else {
            micPermissionNotice = "Microphone permission denied. Use manual input or ticket photo scan below."
        }
    }

    val ticketPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.processTicketImage(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.speakWelcomePrompt(promptText, language, voiceGuidanceEnabled)
    }

    Scaffold(
        topBar = {
            RailSakshiTopBar(
                title = stringResource(R.string.journey_reg_title),
                isOnline = isOnline,
                onBack = onBack,
                onSettings = onOpenSettings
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
                Text(
                    text = promptText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (speechState.isListening) {
                        SecondaryActionButton(
                            text = "Stop Listening",
                            onClick = { viewModel.stopVoiceTicketInput() },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        PrimaryActionButton(
                            text = stringResource(R.string.journey_tap_to_speak),
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    viewModel.startVoiceTicketInput(language)
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (speechState.isListening) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Mic, contentDescription = null, tint = sem.recording)
                        Text(
                            text = speechState.partialText.ifBlank { stringResource(R.string.journey_listening) },
                            style = MaterialTheme.typography.bodyMedium,
                            color = sem.recording
                        )
                    }
                }
                val err = micPermissionNotice ?: speechState.error
                if (err != null) {
                    Text(text = err, style = MaterialTheme.typography.bodySmall, color = sem.recording)
                }
            }

            // Ticket photo OCR upload
            SecondaryActionButton(
                text = stringResource(R.string.journey_upload_ticket),
                onClick = { ticketPickerLauncher.launch("image/*") }
            )

            // Journey type & manual fallback
            InfoSectionCard {
                Text(text = "Ticket Type", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JourneyType.entries.forEach { type ->
                        FilterChip(
                            selected = formState.journeyType == type,
                            onClick = { viewModel.updateJourneyType(type) },
                            label = { Text(type.name) }
                        )
                    }
                }

                OutlinedTextField(
                    value = formState.identifierInput,
                    onValueChange = { viewModel.updateIdentifier(it) },
                    label = { Text(stringResource(R.string.journey_manual_label)) },
                    placeholder = { Text(if (formState.journeyType == JourneyType.PNR) "e.g. 1123456789" else "e.g. 123456789") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (formState.journeyType == JourneyType.PNR) KeyboardType.Number else KeyboardType.Text
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (formState.validationError != null) {
                    Text(
                        text = formState.validationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = sem.recording
                    )
                }
                if (formState.extractionMessage != null) {
                    Text(
                        text = formState.extractionMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = sem.info
                    )
                }
            }

            // Train details & honest unverified status
            InfoSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Journey Details", style = MaterialTheme.typography.titleMedium)
                    ProvenanceBadge("UNVERIFIED MANUAL ENTRY", BadgeTone.WARNING)
                }
                Text(
                    text = stringResource(R.string.journey_unverified_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.inkMuted
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = formState.trainNumber,
                        onValueChange = { viewModel.updateTrainDetails(trainNumber = it) },
                        label = { Text("Train No.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = formState.journeyDate,
                        onValueChange = { viewModel.updateTrainDetails(journeyDate = it) },
                        label = { Text("Date (DD-MM-YYYY)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }

                OutlinedTextField(
                    value = formState.trainName,
                    onValueChange = { viewModel.updateTrainDetails(trainName = it) },
                    label = { Text("Train Name (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = formState.source,
                        onValueChange = { viewModel.updateTrainDetails(source = it) },
                        label = { Text("From Station") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = formState.destination,
                        onValueChange = { viewModel.updateTrainDetails(destination = it) },
                        label = { Text("To Station") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (formState.isConfirmationStep) {
                InfoSectionCard(
                    containerColor = sem.infoContainer,
                    borderColor = sem.info
                ) {
                    Text(
                        text = "Confirm Ticket Number: ${formState.journeyType.name} ${formState.identifierInput}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Verify every digit carefully. RailSakshi never guesses missing digits.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryActionButton(
                            text = stringResource(R.string.action_edit),
                            onClick = { viewModel.editBeforeConfirm() },
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryActionButton(
                            text = stringResource(R.string.journey_confirm_button),
                            onClick = { viewModel.confirmAndSaveJourney(onJourneySaved) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                PrimaryActionButton(
                    text = stringResource(R.string.action_continue),
                    onClick = { viewModel.reviewManualTicketForConfirmation() }
                )
            }
        }
    }
}
