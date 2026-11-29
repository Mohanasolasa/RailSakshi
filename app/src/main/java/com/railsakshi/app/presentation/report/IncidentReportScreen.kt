package com.railsakshi.app.presentation.report

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.railsakshi.app.R
import com.railsakshi.app.domain.model.IncidentBundle
import com.railsakshi.app.presentation.common.BadgeTone
import com.railsakshi.app.presentation.common.InfoSectionCard
import com.railsakshi.app.presentation.common.PrimaryActionButton
import com.railsakshi.app.presentation.common.ProvenanceBadge
import com.railsakshi.app.presentation.common.RailSakshiTopBar
import com.railsakshi.app.presentation.common.SecondaryActionButton
import com.railsakshi.app.presentation.theme.RailSakshiTokens
import com.railsakshi.app.presentation.viewmodel.EvidenceUiFeedback

@Composable
fun IncidentReportScreen(
    bundle: IncidentBundle?,
    feedback: EvidenceUiFeedback,
    isOnline: Boolean,
    onRegenerateDraft: (String?) -> Unit,
    onApproveReport: () -> Unit,
    onExportPdf: () -> Unit,
    onProceedToComplaint: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val spacing = RailSakshiTokens.spacing
    val sem = RailSakshiTokens.colors
    val report = bundle?.report

    LaunchedEffect(bundle?.incident?.id) {
        if (bundle != null && bundle.report == null) {
            onRegenerateDraft(null)
        }
    }

    var summaryText by remember(report?.complaintSummary) {
        mutableStateOf(report?.complaintSummary.orEmpty())
    }
    var confirmChecked by remember(report?.passengerApproved) {
        mutableStateOf(report?.passengerApproved ?: false)
    }

    Scaffold(
        topBar = {
            RailSakshiTopBar(
                title = stringResource(R.string.report_title),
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

            if (bundle == null) return@Column

            InfoSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Incident ID: ${bundle.incident.id.take(12)}", style = MaterialTheme.typography.titleMedium)
                    ProvenanceBadge(
                        label = if (report?.passengerApproved == true) "PASSENGER APPROVED" else "DRAFT",
                        tone = if (report?.passengerApproved == true) BadgeTone.VERIFIED else BadgeTone.WARNING
                    )
                }
                Text(
                    text = "Evidences: ${bundle.evidences.size} | Transcripts: ${bundle.transcripts.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.inkMuted
                )
            }

            InfoSectionCard {
                Text("Report Summary Preview and Correction", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = summaryText,
                    onValueChange = { summaryText = it },
                    minLines = 8,
                    label = { Text("Structured Incident Summary") },
                    modifier = Modifier.fillMaxWidth()
                )
                SecondaryActionButton(
                    text = "Save Report Edits",
                    onClick = { onRegenerateDraft(summaryText) }
                )
            }

            SecondaryActionButton(
                text = stringResource(R.string.export_pdf_button),
                enabled = !feedback.isBusy,
                onClick = onExportPdf
            )

            if (feedback.exportedPdfUri != null) {
                InfoSectionCard(containerColor = sem.verifiedContainer, borderColor = sem.verified) {
                    Text(
                        text = "PDF Generated: ${feedback.exportedPdfFileName ?: "IncidentReport.pdf"}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    SecondaryActionButton(
                        text = "Share / Open Exported PDF",
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, feedback.exportedPdfUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Export RailSakshi Evidence PDF"))
                        }
                    )
                }
            }

            if (feedback.errorMessage != null) {
                Text(text = feedback.errorMessage, style = MaterialTheme.typography.bodySmall, color = sem.recording)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = confirmChecked,
                        role = Role.Checkbox,
                        onValueChange = { confirmChecked = it }
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = confirmChecked,
                    onCheckedChange = null
                )
                Text(
                    text = "I have reviewed all details in this evidence report and approve it before complaint preparation.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            if (report?.passengerApproved != true) {
                PrimaryActionButton(
                    text = stringResource(R.string.approve_report_button),
                    enabled = confirmChecked,
                    onClick = {
                        onRegenerateDraft(summaryText)
                        onApproveReport()
                    }
                )
            } else {
                PrimaryActionButton(
                    text = "Proceed to Complaint Assistance",
                    onClick = onProceedToComplaint
                )
            }
        }
    }
}
