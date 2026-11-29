package com.railsakshi.app.presentation.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.railsakshi.app.data.local.preferences.UserPreferences
import com.railsakshi.app.domain.model.Incident
import com.railsakshi.app.presentation.common.BadgeTone
import com.railsakshi.app.presentation.common.InfoSectionCard
import com.railsakshi.app.presentation.common.ProvenanceBadge
import com.railsakshi.app.presentation.common.RailSakshiTopBar
import com.railsakshi.app.presentation.common.SecondaryActionButton
import com.railsakshi.app.presentation.theme.RailSakshiTokens
import com.railsakshi.app.presentation.theme.TabularNumberStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun IncidentHistoryScreen(
    incidents: List<Incident>,
    isOnline: Boolean,
    onOpenIncident: (Incident) -> Unit,
    onDeleteIncident: (String) -> Unit,
    onBack: () -> Unit
) {
    val spacing = RailSakshiTokens.spacing
    val sem = RailSakshiTokens.colors
    val dateFmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.ENGLISH)
    var deleteCandidate by remember { mutableStateOf<Incident?>(null) }

    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Incident and Local Files?") },
            text = { Text("This removes the incident record and all app-private audio/photo files for it.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteCandidate?.let { onDeleteIncident(it.id) }
                    deleteCandidate = null
                }) {
                    Text("Delete", color = sem.recording)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            RailSakshiTopBar(title = "All Documented Incidents", isOnline = isOnline, onBack = onBack)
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
            if (incidents.isEmpty()) {
                InfoSectionCard {
                    Text("No incidents saved on this device.", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                incidents.forEach { inc ->
                    InfoSectionCard(modifier = Modifier.clickable { onOpenIncident(inc) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = inc.productName ?: "Incident ${inc.id.take(8)}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            ProvenanceBadge(inc.status.name, BadgeTone.INFO)
                        }
                        Text(
                            text = "Demanded: ${inc.amountDemanded?.let { "₹$it" } ?: "-"} | MRP: ${inc.printedMrp?.let { "₹$it" } ?: "-"}",
                            style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle)
                        )
                        if (!inc.complaintReference.isNullOrBlank()) {
                            Text(
                                text = "Complaint Ref: ${inc.complaintReference}",
                                style = MaterialTheme.typography.bodySmall,
                                color = sem.verified
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${dateFmt.format(Date(inc.createdAt))} | ${inc.syncStatus.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = sem.inkMuted
                            )
                            TextButton(onClick = { deleteCandidate = inc }) {
                                Text("Delete", color = sem.recording)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    availableStorageMb: Long,
    maintenanceMessage: String?,
    isOnline: Boolean,
    onChangeLanguage: () -> Unit,
    onToggleVoiceGuidance: (Boolean) -> Unit,
    onToggleWifiOnlySync: (Boolean) -> Unit,
    onSetRetentionDays: (Int) -> Unit,
    onManualSync: () -> Unit,
    onCleanupDrafts: () -> Unit,
    onOpenLegal: (String) -> Unit,
    onBack: () -> Unit
) {
    val spacing = RailSakshiTokens.spacing
    val sem = RailSakshiTokens.colors

    Scaffold(
        topBar = {
            RailSakshiTopBar(title = "Settings and Privacy", isOnline = isOnline, onBack = onBack)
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
            InfoSectionCard {
                Text("Language and Accessibility", style = MaterialTheme.typography.titleMedium)
                Text("Current Language: ${preferences.language.nativeLabel} (${preferences.language.englishLabel})")
                SecondaryActionButton(text = "Change Language", onClick = onChangeLanguage)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Voice Prompt Guidance", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = preferences.voiceGuidanceEnabled,
                        onCheckedChange = onToggleVoiceGuidance
                    )
                }
            }

            InfoSectionCard {
                Text("Offline Storage and Synchronisation", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Available app-private storage: $availableStorageMb MB",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.inkMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sync Only on Unmetered Wi-Fi", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = preferences.autoSyncOnWifiOnly,
                        onCheckedChange = onToggleWifiOnlySync
                    )
                }
                SecondaryActionButton(text = "Sync Pending Evidence Now", onClick = onManualSync)
            }

            InfoSectionCard {
                Text("Draft Data Retention Policy", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Automatically expire unfinished non-submitted drafts after ${preferences.retentionDays} days.",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 90, 180).forEach { days ->
                        FilterChip(
                            selected = preferences.retentionDays == days,
                            onClick = { onSetRetentionDays(days) },
                            label = { Text("$days days") }
                        )
                    }
                }
                SecondaryActionButton(text = "Clean Expired Drafts Now", onClick = onCleanupDrafts)
                if (maintenanceMessage != null) {
                    Text(maintenanceMessage, style = MaterialTheme.typography.bodySmall, color = sem.verified)
                }
            }

            InfoSectionCard {
                Text("Legal and Consent Documents", style = MaterialTheme.typography.titleMedium)
                SecondaryActionButton(text = "Privacy Policy", onClick = { onOpenLegal("privacy") })
                SecondaryActionButton(text = "Terms and Conditions", onClick = { onOpenLegal("terms") })
                SecondaryActionButton(text = "Recording & Evidence Consent", onClick = { onOpenLegal("consent") })
            }
        }
    }
}
