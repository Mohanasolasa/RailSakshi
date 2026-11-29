package com.railsakshi.app.presentation.splash

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.railsakshi.app.R
import com.railsakshi.app.domain.model.SupportedLanguage
import com.railsakshi.app.presentation.common.BadgeTone
import com.railsakshi.app.presentation.common.InfoSectionCard
import com.railsakshi.app.presentation.common.PrimaryActionButton
import com.railsakshi.app.presentation.common.ProvenanceBadge
import com.railsakshi.app.presentation.common.RailSakshiTopBar
import com.railsakshi.app.presentation.theme.RailSakshiTokens
import com.railsakshi.app.presentation.theme.SlateNavy
import com.railsakshi.app.presentation.viewmodel.StartupDestination

@Composable
fun SplashScreen(
    startupDestination: StartupDestination,
    onNavigate: (StartupDestination) -> Unit
) {
    LaunchedEffect(startupDestination) {
        if (startupDestination !is StartupDestination.Loading) {
            onNavigate(startupDestination)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateNavy)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = stringResource(R.string.app_name),
                tint = Color.White,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFCBD5E1)
            )
            Spacer(modifier = Modifier.height(16.dp))
            CircularProgressIndicator(color = Color(0xFFF59E0B), strokeWidth = 3.dp)
            Text(
                text = stringResource(R.string.app_disclaimer_short),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF94A3B8)
            )
        }
    }
}

@Composable
fun LanguageSelectionScreen(
    currentLanguage: SupportedLanguage,
    isOnline: Boolean,
    fromSettings: Boolean,
    onSelectLanguage: (SupportedLanguage) -> Unit,
    onContinue: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    var selected by remember(currentLanguage) { mutableStateOf(currentLanguage) }
    val spacing = RailSakshiTokens.spacing
    val sem = RailSakshiTokens.colors

    Scaffold(
        topBar = {
            RailSakshiTopBar(
                title = stringResource(R.string.app_name),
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.select_language_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            Text(
                text = stringResource(R.string.select_language_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SupportedLanguage.entries.forEach { lang ->
                val isSelected = selected == lang
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.RadioButton) {
                            selected = lang
                            onSelectLanguage(lang)
                        },
                    shape = MaterialTheme.shapes.medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else sem.border
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.md, vertical = spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = lang.nativeLabel,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = lang.englishLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.xs))
            PrimaryActionButton(
                text = if (fromSettings) stringResource(R.string.action_save) else stringResource(R.string.action_continue),
                onClick = {
                    onSelectLanguage(selected)
                    onContinue()
                }
            )
        }
    }
}

@Composable
fun OnboardingConsentScreen(
    isOnline: Boolean,
    onAccept: () -> Unit,
    onOpenLegal: (String) -> Unit
) {
    var accepted by remember { mutableStateOf(false) }
    val spacing = RailSakshiTokens.spacing

    Scaffold(
        topBar = {
            RailSakshiTopBar(
                title = stringResource(R.string.consent_title),
                isOnline = isOnline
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
            InfoSectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Explicit Recording Safeguard",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Text(
                    text = stringResource(R.string.consent_body),
                    style = MaterialTheme.typography.bodyMedium
                )
                ProvenanceBadge("NO CONTINUOUS OR COVERT RECORDING", BadgeTone.INFO)
            }

            InfoSectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Evidence Assistance Only",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Text(
                    text = "RailSakshi helps organize audio recordings, photos, OCR text, and reference railway tariffs. It does not declare any vendor guilty, does not fabricate prices, and does not automatically submit complaints without your review.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = { onOpenLegal("privacy") }) {
                    Text("Privacy Policy")
                }
                TextButton(onClick = { onOpenLegal("terms") }) {
                    Text("Terms & Conditions")
                }
                TextButton(onClick = { onOpenLegal("consent") }) {
                    Text("Recording Notice")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = accepted,
                        role = Role.Checkbox,
                        onValueChange = { accepted = it }
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = accepted,
                    onCheckedChange = null
                )
                Text(
                    text = stringResource(R.string.consent_checkbox),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            PrimaryActionButton(
                text = stringResource(R.string.consent_accept_button),
                enabled = accepted,
                onClick = onAccept
            )
        }
    }
}

@Composable
fun LegalDocumentScreen(
    docType: String,
    isOnline: Boolean,
    onBack: () -> Unit
) {
    val spacing = RailSakshiTokens.spacing
    val (title, body) = when (docType) {
        "privacy" -> "Privacy Policy" to """
            RailSakshi Privacy Notice (Draft for Publication Review)

            1. Data Collected Locally:
            - Journey reference details (PNR or UTS number, train details, route, date) entered by you.
            - Explicit passenger-initiated audio recordings (vendor conversation and independent passenger statement).
            - Supporting photographs of products, receipts, or tickets.
            - Transcripts, analysis summaries, and exported PDF reports.

            2. Storage and Isolation:
            - Original audio, photographs, and generated PDFs are stored in app-private internal storage and excluded from automatic OS cloud backups.
            - Cloud synchronization occurs only when connectivity is available or scheduled by you, transmitting structured data and consented evidence to the configured backend using HTTPS.

            3. Data Retention & Deletion:
            - You control draft retention duration (7 to 365 days) in Settings and can delete any incident record and its associated local files at any time.

            4. Third-Party Services:
            - On-device OCR uses Google ML Kit locally.
            - Optional server-side transcription and evidence enrichment occur strictly on the RailSakshi backend server; private AI keys are never stored in the Android app.
        """.trimIndent()

        "terms" -> "Terms and Conditions" to """
            RailSakshi Terms and Conditions (Draft for Publication Review)

            1. Platform Role:
            - RailSakshi is an independent passenger evidence-documentation tool. It is not affiliated with Indian Railways, IRCTC, or RailMadad.
            - RailSakshi does not adjudicate disputes or declare any individual or vendor guilty.

            2. Passenger Responsibility:
            - You must verify all OCR-extracted fields, transcripts, and report summaries before approving a report or filing a grievance.
            - Do not confront vendors or engage in unsafe altercations.
            - Use recording features strictly in accordance with applicable Indian laws and public transport rules.

            3. Verification Limitations:
            - Live PNR status and live dynamic catering tariffs require authorised railway API access. Where unavailable, journey details are marked unverified and prices that cannot be matched to printed MRP or static reference tariffs are marked "Price could not be independently verified."
        """.trimIndent()

        else -> "Recording and Evidence Consent Information" to """
            Recording and Evidence Preservation Notice

            1. Explicit Action Required:
            - Audio recording starts ONLY when you press Start Recording and stops when you press Stop and Save.
            - A persistent notification and live on-screen indicator remain visible while the microphone is active.

            2. Evidence Integrity:
            - Vendor conversation recordings and independent passenger statements are always saved as separate files.
            - Original audio files and original recognition transcripts are never silently overwritten when you make manual corrections.
        """.trimIndent()
    }

    Scaffold(
        topBar = {
            RailSakshiTopBar(title = title, isOnline = isOnline, onBack = onBack)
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
                Text(text = body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
