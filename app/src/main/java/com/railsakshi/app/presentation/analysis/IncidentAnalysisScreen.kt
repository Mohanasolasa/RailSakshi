package com.railsakshi.app.presentation.analysis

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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.railsakshi.app.R
import com.railsakshi.app.domain.model.AnalysisOutcome
import com.railsakshi.app.domain.model.IncidentBundle
import com.railsakshi.app.domain.model.PriceVerificationStatus
import com.railsakshi.app.presentation.common.BadgeTone
import com.railsakshi.app.presentation.common.InfoSectionCard
import com.railsakshi.app.presentation.common.PrimaryActionButton
import com.railsakshi.app.presentation.common.ProvenanceBadge
import com.railsakshi.app.presentation.common.RailSakshiTopBar
import com.railsakshi.app.presentation.common.SecondaryActionButton
import com.railsakshi.app.presentation.theme.RailSakshiTokens
import com.railsakshi.app.presentation.theme.TabularNumberStyle
import com.railsakshi.app.presentation.viewmodel.EvidenceUiFeedback

@Composable
fun IncidentAnalysisScreen(
    bundle: IncidentBundle?,
    feedback: EvidenceUiFeedback,
    isOnline: Boolean,
    onRunAnalysis: (allowRemoteAi: Boolean) -> Unit,
    onMarkReviewedAndProceed: () -> Unit,
    onBack: () -> Unit
) {
    val spacing = RailSakshiTokens.spacing
    val sem = RailSakshiTokens.colors
    val analysis = bundle?.analysis

    LaunchedEffect(bundle?.incident?.id) {
        if (bundle != null && bundle.analysis == null) {
            onRunAnalysis(isOnline)
        }
    }

    Scaffold(
        topBar = {
            RailSakshiTopBar(
                title = stringResource(R.string.analysis_title),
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

            if (bundle == null) {
                Text("Loading incident...", style = MaterialTheme.typography.bodyMedium)
                return@Column
            }

            // Evidence Completeness Card
            val completeness = bundle.completenessScore()
            InfoSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Evidence Completeness", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${(completeness * 100).toInt()}%",
                        style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle)
                    )
                }
                LinearProgressIndicator(
                    progress = { completeness },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (analysis != null) {
                // Findings Card
                val outcomeTone = when (analysis.outcome) {
                    AnalysisOutcome.POTENTIAL_OVERCHARGING -> BadgeTone.WARNING
                    AnalysisOutcome.NO_APPARENT_DISCREPANCY -> BadgeTone.VERIFIED
                    AnalysisOutcome.INSUFFICIENT_EVIDENCE -> BadgeTone.NEUTRAL
                    AnalysisOutcome.UNABLE_TO_VERIFY_PRICE -> BadgeTone.INFO
                }

                InfoSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ProvenanceBadge(analysis.outcome.name, outcomeTone)
                        ProvenanceBadge(
                            if (analysis.isAiEnriched) "AI-ASSISTED OBSERVATION" else "DETERMINISTIC CHECK",
                            BadgeTone.INFO
                        )
                    }
                    Text(
                        text = analysis.findingsSummary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                // Price Verification Card
                InfoSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Price Verification", style = MaterialTheme.typography.titleMedium)
                        ProvenanceBadge(
                            label = analysis.verificationStatus.name,
                            tone = if (analysis.verificationStatus == PriceVerificationStatus.UNVERIFIED) {
                                BadgeTone.WARNING
                            } else {
                                BadgeTone.VERIFIED
                            }
                        )
                    }

                    if (analysis.verificationStatus == PriceVerificationStatus.UNVERIFIED) {
                        Text(
                            text = stringResource(R.string.price_unverified_exact),
                            style = MaterialTheme.typography.bodyMedium,
                            color = sem.warning
                        )
                    } else {
                        Text(
                            text = "Reference Unit Price: ₹${analysis.applicableUnitPrice ?: "-"}",
                            style = MaterialTheme.typography.bodyLarge.merge(TabularNumberStyle)
                        )
                        Text(
                            text = "Source: ${analysis.priceSource ?: "-"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Effective Date: ${analysis.priceEffectiveDate ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = sem.inkMuted
                        )
                    }
                }

                // Extracted Structured Facts
                InfoSectionCard {
                    Text("Extracted Transaction Facts", style = MaterialTheme.typography.titleMedium)
                    val ex = analysis.extractedData
                    Text("Product: ${ex.productName ?: "Unspecified"}", style = MaterialTheme.typography.bodyMedium)
                    Text("Quantity: ${ex.quantity ?: 1}", style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle))
                    Text("Printed MRP: ${ex.printedMrp?.let { "₹$it" } ?: "Not recorded"}", style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle))
                    Text("Amount Demanded: ${ex.amountDemanded?.let { "₹$it" } ?: "Not recorded"}", style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle))
                    Text("Amount Paid: ${ex.amountPaid?.let { "₹$it" } ?: "Not recorded"}", style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle))
                    Text("Purchase Status: ${if (ex.purchaseCompleted == true) "Purchased" else "Refused / Not Purchased"}", style = MaterialTheme.typography.bodyMedium)
                }

                // Contradictions
                if (analysis.contradictions.isNotEmpty()) {
                    InfoSectionCard(containerColor = sem.warningContainer, borderColor = sem.warning) {
                        Text("Detected Contradictions (${analysis.contradictions.size})", style = MaterialTheme.typography.titleMedium)
                        analysis.contradictions.forEach { c ->
                            Text(
                                text = "- ${c.description}\n  [${c.sourceA}: ${c.valueA}] vs [${c.sourceB}: ${c.valueB}]",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Missing Information
                if (analysis.missingInformation.isNotEmpty()) {
                    InfoSectionCard {
                        Text("Missing Information (${analysis.missingInformation.size})", style = MaterialTheme.typography.titleMedium)
                        analysis.missingInformation.forEach { missing ->
                            Text("- $missing", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            SecondaryActionButton(
                text = "Re-Run Evidence Analysis",
                enabled = !feedback.isBusy,
                onClick = { onRunAnalysis(isOnline) }
            )

            PrimaryActionButton(
                text = "Confirm Review & Generate Incident Report",
                enabled = analysis != null && !feedback.isBusy,
                onClick = onMarkReviewedAndProceed
            )
        }
    }
}
