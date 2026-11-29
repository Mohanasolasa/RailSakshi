package com.railsakshi.app.presentation.complaint

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.railsakshi.app.BuildConfig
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
fun ComplaintAssistanceScreen(
    bundle: IncidentBundle?,
    feedback: EvidenceUiFeedback,
    isOnline: Boolean,
    onGeneratePdfIfNeeded: () -> Unit,
    onSaveManualComplaintRef: (String) -> Unit,
    onFinishToDashboard: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val spacing = RailSakshiTokens.spacing
    val sem = RailSakshiTokens.colors
    val report = bundle?.report

    var complaintRefInput by remember(bundle?.incident?.complaintReference) {
        mutableStateOf(bundle?.incident?.complaintReference.orEmpty())
    }
    var copiedNotice by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            RailSakshiTopBar(
                title = stringResource(R.string.complaint_title),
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
            InfoSectionCard(containerColor = sem.infoContainer, borderColor = sem.info) {
                ProvenanceBadge("PASSENGER-INITIATED SUBMISSION", BadgeTone.INFO)
                Text(
                    text = "RailSakshi prepares your complaint summary and evidence PDF. RailSakshi does not submit complaints automatically on your behalf or fabricate reference numbers.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Option A: RailMadad Portal
            InfoSectionCard {
                Text("Option A: RailMadad Official Portal", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "1. Copy the complaint summary below.\n2. Export your evidence PDF.\n3. Open RailMadad, paste the summary under Catering / Overcharging, and attach the PDF.",
                    style = MaterialTheme.typography.bodyMedium
                )
                SecondaryActionButton(
                    text = "Copy Complaint Summary",
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(
                            ClipData.newPlainText("RailSakshi Summary", report?.complaintSummary.orEmpty())
                        )
                        copiedNotice = true
                    }
                )
                if (copiedNotice) {
                    Text("Complaint summary copied to clipboard.", style = MaterialTheme.typography.bodySmall, color = sem.verified)
                }
                SecondaryActionButton(
                    text = if (feedback.exportedPdfUri != null) "Share Evidence PDF" else "Generate Evidence PDF",
                    onClick = {
                        val uri = feedback.exportedPdfUri
                        if (uri != null) {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Attach Evidence PDF"))
                        } else {
                            onGeneratePdfIfNeeded()
                        }
                    }
                )
                PrimaryActionButton(
                    text = stringResource(R.string.open_railmadad),
                    onClick = {
                        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.RAILMADAD_URL))
                        context.startActivity(browserIntent)
                    }
                )
            }

            // Option B: 139 Helpline
            InfoSectionCard {
                Text("Option B: 139 Railway Helpline Script", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = report?.helplineScript ?: "Generate report draft to view spoken script.",
                    style = MaterialTheme.typography.bodySmall
                )
                SecondaryActionButton(
                    text = stringResource(R.string.call_139_helpline),
                    onClick = {
                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:139"))
                        context.startActivity(dialIntent)
                    }
                )
            }

            // Optional manual complaint reference storage
            InfoSectionCard {
                Text("Record Official Reference Number (Optional)", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "After submitting via RailMadad or 139, store the reference number given to you for your records.",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.inkMuted
                )
                OutlinedTextField(
                    value = complaintRefInput,
                    onValueChange = { complaintRefInput = it },
                    label = { Text("RailMadad / 139 Reference Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SecondaryActionButton(
                    text = "Save Reference Number",
                    onClick = { onSaveManualComplaintRef(complaintRefInput) }
                )
                if (feedback.statusMessage != null) {
                    Text(feedback.statusMessage, style = MaterialTheme.typography.bodySmall, color = sem.verified)
                }
            }

            PrimaryActionButton(
                text = "Return to Journey Dashboard",
                onClick = onFinishToDashboard
            )
        }
    }
}
