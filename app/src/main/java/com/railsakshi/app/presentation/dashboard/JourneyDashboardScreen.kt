package com.railsakshi.app.presentation.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.railsakshi.app.R
import com.railsakshi.app.domain.model.Incident
import com.railsakshi.app.domain.model.IncidentStatus
import com.railsakshi.app.domain.model.Journey
import com.railsakshi.app.domain.model.JourneyStatus
import com.railsakshi.app.presentation.common.BadgeTone
import com.railsakshi.app.presentation.common.InfoSectionCard
import com.railsakshi.app.presentation.common.PrimaryActionButton
import com.railsakshi.app.presentation.common.ProvenanceBadge
import com.railsakshi.app.presentation.common.RailSakshiTopBar
import com.railsakshi.app.presentation.common.SecondaryActionButton
import com.railsakshi.app.presentation.theme.RailSakshiTokens
import com.railsakshi.app.presentation.theme.TabularNumberStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JourneyDashboardScreen(
    journey: Journey?,
    incidents: List<Incident>,
    draftIncident: Incident?,
    isOnline: Boolean,
    onReportNewIncident: () -> Unit,
    onOpenIncident: (Incident) -> Unit,
    onUpdateJourneyStatus: (JourneyStatus) -> Unit,
    onRegisterAnotherJourney: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val spacing = RailSakshiTokens.spacing
    val sem = RailSakshiTokens.colors
    val dateFmt = SimpleDateFormat("dd MMM, HH:mm", Locale.ENGLISH)

    Scaffold(
        topBar = {
            RailSakshiTopBar(
                title = stringResource(R.string.dashboard_title),
                isOnline = isOnline,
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
            if (journey == null) {
                InfoSectionCard {
                    Text("No active journey selected.", style = MaterialTheme.typography.titleMedium)
                    PrimaryActionButton(
                        text = stringResource(R.string.journey_reg_title),
                        onClick = onRegisterAnotherJourney
                    )
                }
                return@Column
            }

            // Draft recovery notice if an active draft exists
            if (draftIncident != null && draftIncident.journeyId == journey.id) {
                InfoSectionCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    borderColor = MaterialTheme.colorScheme.secondary
                ) {
                    Text(
                        text = stringResource(R.string.resume_draft_banner),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Draft ID: ${draftIncident.id.take(8)} | Status: ${draftIncident.status.name}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    SecondaryActionButton(
                        text = "Resume Draft Incident",
                        onClick = { onOpenIncident(draftIncident) }
                    )
                }
            }

            // Journey header card
            InfoSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Train,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${journey.journeyType.name} ${journey.identifier}",
                            style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle)
                        )
                    }
                    ProvenanceBadge(
                        label = if (journey.isVerified) "VERIFIED" else "UNVERIFIED",
                        tone = if (journey.isVerified) BadgeTone.VERIFIED else BadgeTone.WARNING
                    )
                }

                Text(
                    text = "Train ${journey.trainNumber.ifBlank { "Not specified" }} ${journey.trainName}",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "${journey.source.ifBlank { "Origin" }} -> ${journey.destination.ifBlank { "Destination" }} | ${journey.journeyDate.ifBlank { "Date not set" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Journey ID: ${journey.id.take(8)} | Sync: ${journey.syncStatus.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.inkMuted
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Journey Status", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    JourneyStatus.entries.forEach { st ->
                        FilterChip(
                            selected = journey.status == st,
                            onClick = { onUpdateJourneyStatus(st) },
                            label = { Text(st.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            // Primary Report Incident CTA
            PrimaryActionButton(
                text = stringResource(R.string.report_incident_cta),
                onClick = onReportNewIncident
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onRegisterAnotherJourney) {
                    Text("+ Register Another Journey")
                }
                TextButton(onClick = onOpenHistory) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.History, contentDescription = null)
                        Text("All Incidents")
                    }
                }
            }

            // Journey incident history
            Text(
                text = "${stringResource(R.string.incident_history_title)} (${incidents.size})",
                style = MaterialTheme.typography.titleMedium
            )

            if (incidents.isEmpty()) {
                InfoSectionCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.AddAlert, contentDescription = null, tint = sem.inkMuted)
                        Text(
                            text = stringResource(R.string.no_incidents_yet),
                            style = MaterialTheme.typography.bodyMedium,
                            color = sem.inkMuted
                        )
                    }
                }
            } else {
                incidents.forEach { inc ->
                    InfoSectionCard(
                        modifier = Modifier.clickable { onOpenIncident(inc) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = inc.productName ?: "Draft Incident ${inc.id.take(6)}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            ProvenanceBadge(
                                label = inc.status.name,
                                tone = when (inc.status) {
                                    IncidentStatus.COMPLAINT_PREPARED, IncidentStatus.REPORT_APPROVED -> BadgeTone.VERIFIED
                                    IncidentStatus.ANALYZED -> BadgeTone.INFO
                                    else -> BadgeTone.NEUTRAL
                                }
                            )
                        }
                        val demandedText = inc.amountDemanded?.let { "Demanded: ₹$it" } ?: "Amount pending"
                        val mrpText = inc.printedMrp?.let { "MRP: ₹$it" } ?: "MRP not set"
                        Text(
                            text = "$demandedText | $mrpText | Qty: ${inc.quantity}",
                            style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle)
                        )
                        Text(
                            text = "Recorded: ${dateFmt.format(Date(inc.createdAt))} | Sync: ${inc.syncStatus.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = sem.inkMuted
                        )
                    }
                }
            }
        }
    }
}
