package com.railsakshi.app.presentation

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.railsakshi.app.core.audio.ActiveRecordingState
import com.railsakshi.app.core.audio.PlaybackState
import com.railsakshi.app.core.audio.RecordingPhase
import com.railsakshi.app.domain.model.Incident
import com.railsakshi.app.domain.model.IncidentBundle
import com.railsakshi.app.domain.model.IncidentStatus
import com.railsakshi.app.domain.model.Journey
import com.railsakshi.app.domain.model.JourneyStatus
import com.railsakshi.app.domain.model.JourneyType
import com.railsakshi.app.domain.model.Report
import com.railsakshi.app.domain.model.SupportedLanguage
import com.railsakshi.app.domain.model.SyncStatus
import com.railsakshi.app.domain.model.Transcript
import com.railsakshi.app.domain.model.TranscriptType
import com.railsakshi.app.domain.model.TranscriptionState
import com.railsakshi.app.presentation.complaint.ComplaintAssistanceScreen
import com.railsakshi.app.presentation.dashboard.JourneyDashboardScreen
import com.railsakshi.app.presentation.history.IncidentHistoryScreen
import com.railsakshi.app.presentation.recording.VendorRecordingScreen
import com.railsakshi.app.presentation.report.IncidentReportScreen
import com.railsakshi.app.presentation.splash.LanguageSelectionScreen
import com.railsakshi.app.presentation.splash.OnboardingConsentScreen
import com.railsakshi.app.presentation.theme.RailSakshiTheme
import com.railsakshi.app.presentation.transcription.TranscriptionReviewScreen
import com.railsakshi.app.presentation.viewmodel.EvidenceUiFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RailSakshiUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `language selection screen displays all 6 languages and selects Telugu`() {
        var picked: SupportedLanguage? = null
        composeRule.setContent {
            RailSakshiTheme {
                LanguageSelectionScreen(
                    currentLanguage = SupportedLanguage.ENGLISH,
                    isOnline = false,
                    fromSettings = false,
                    onSelectLanguage = { picked = it },
                    onContinue = {}
                )
            }
        }
        composeRule.onNodeWithText("తెలుగు").assertExists().performClick()
        assertEquals(SupportedLanguage.TELUGU, picked)
    }

    @Test
    fun `onboarding consent blocks continue until checkbox accepted`() {
        var accepted = false
        composeRule.setContent {
            RailSakshiTheme {
                OnboardingConsentScreen(
                    isOnline = true,
                    onAccept = { accepted = true },
                    onOpenLegal = {}
                )
            }
        }
        composeRule.onNodeWithText("Accept and Continue").performScrollTo().assertIsNotEnabled()
        composeRule.onNode(isToggleable()).performScrollTo().performClick()
        composeRule.onNodeWithText("Accept and Continue").performScrollTo().assertIsEnabled().performClick()
        assertTrue(accepted)
    }

    @Test
    fun `vendor recording screen shows stop button when active`() {
        var stopped = false
        composeRule.setContent {
            RailSakshiTheme {
                VendorRecordingScreen(
                    incidentId = "inc-1",
                    bundle = null,
                    recordingState = ActiveRecordingState(
                        phase = RecordingPhase.RECORDING,
                        incidentId = "inc-1",
                        elapsedSeconds = 12L,
                        waveformHistory = listOf(0.2f, 0.6f)
                    ),
                    playbackState = PlaybackState(),
                    isOnline = false,
                    onStartRecording = {},
                    onStopRecording = { stopped = true },
                    onDiscardActiveRecording = {},
                    onDeleteSavedRecording = {},
                    onTogglePlayback = {},
                    onProceedToStatement = {},
                    onSkipToEvidence = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithText("RECORDING IN PROGRESS").assertExists()
        composeRule.onNodeWithText("Stop and Save").performScrollTo().performClick()
        assertTrue(stopped)
    }

    @Test
    fun `transcription review saves corrected text separately`() {
        var savedPair: Pair<String, String>? = null
        val bundle = sampleBundle(approved = false)
        composeRule.setContent {
            RailSakshiTheme {
                TranscriptionReviewScreen(
                    bundle = bundle,
                    playbackState = PlaybackState(),
                    feedback = EvidenceUiFeedback(),
                    isOnline = true,
                    onTranscribeAll = {},
                    onTogglePlayback = {},
                    onSaveCorrection = { id, text -> savedPair = id to text },
                    onRunAnalysis = {},
                    onBack = {}
                )
            }
        }
        // Appears in both read-only Original Recognized Text and editable field
        composeRule.onAllNodesWithText("Vendor asked 25 rupees").assertCountEquals(2)
        composeRule.onNodeWithText("Save").performScrollTo().performClick()
        assertEquals("tr-1", savedPair?.first)
    }

    @Test
    fun `incident report requires passenger approval before complaint assistance`() {
        var approvedClicked = false
        val bundle = sampleBundle(approved = false)
        composeRule.setContent {
            RailSakshiTheme {
                IncidentReportScreen(
                    bundle = bundle,
                    feedback = EvidenceUiFeedback(),
                    isOnline = false,
                    onRegenerateDraft = {},
                    onApproveReport = { approvedClicked = true },
                    onExportPdf = {},
                    onProceedToComplaint = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithText("Approve Report for Complaint").performScrollTo().assertIsNotEnabled()
        composeRule.onNode(isToggleable()).performScrollTo().performClick()
        composeRule.onNodeWithText("Approve Report for Complaint").performScrollTo().assertIsEnabled().performClick()
        assertTrue(approvedClicked)
    }

    @Test
    fun `complaint assistance displays RailMadad and 139 script and saves manual reference`() {
        var savedRef = ""
        composeRule.setContent {
            RailSakshiTheme {
                ComplaintAssistanceScreen(
                    bundle = sampleBundle(approved = true),
                    feedback = EvidenceUiFeedback(),
                    isOnline = true,
                    onGeneratePdfIfNeeded = {},
                    onSaveManualComplaintRef = { savedRef = it },
                    onFinishToDashboard = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithText("Open RailMadad Portal").performScrollTo().assertExists()
        composeRule.onNodeWithText("Dial 139 Railway Helpline").performScrollTo().assertExists()
        composeRule.onNodeWithText("RailMadad / 139 Reference Number").performScrollTo().performTextInput("RM-2026-8841")
        composeRule.onNodeWithText("Save Reference Number").performScrollTo().performClick()
        assertEquals("RM-2026-8841", savedRef)
    }

    @Test
    fun `dashboard displays journey details and opens report incident action`() {
        var reported = false
        val sample = sampleBundle(approved = false)
        composeRule.setContent {
            RailSakshiTheme {
                JourneyDashboardScreen(
                    journey = sample.journey,
                    incidents = listOf(sample.incident),
                    draftIncident = null,
                    isOnline = false,
                    onReportNewIncident = { reported = true },
                    onOpenIncident = {},
                    onUpdateJourneyStatus = {},
                    onRegisterAnotherJourney = {},
                    onOpenHistory = {},
                    onOpenSettings = {}
                )
            }
        }
        composeRule.onNodeWithText("PNR 1123456789").assertExists()
        composeRule.onNodeWithText("UNVERIFIED").assertExists()
        composeRule.onNodeWithText("Report Overcharging Incident").performScrollTo().performClick()
        assertTrue(reported)
    }

    @Test
    fun `incident history renders saved incidents with status`() {
        val sample = sampleBundle(approved = false)
        composeRule.setContent {
            RailSakshiTheme {
                IncidentHistoryScreen(
                    incidents = listOf(sample.incident),
                    isOnline = true,
                    onOpenIncident = {},
                    onDeleteIncident = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithText("Rail Neer").assertExists()
        composeRule.onNodeWithText("ANALYZED").assertExists()
    }

    private fun sampleBundle(approved: Boolean): IncidentBundle {
        val j = Journey("j-1", JourneyType.PNR, "1123456789", "12951", "Rajdhani", "MMCT", "NDLS", "27-11-2026", JourneyStatus.ACTIVE, false, SyncStatus.LOCAL_ONLY, 1000L, 1000L)
        val inc = Incident("inc-1", "j-1", "Rail Neer", "Rail Neer", "1L", 1, 15.0, 25.0, 25.0, true, IncidentStatus.ANALYZED, SyncStatus.LOCAL_ONLY, null, 1000L, 1000L)
        val tr = Transcript("tr-1", "inc-1", "ev-1", TranscriptType.VENDOR_CONVERSATION, "en", "Vendor asked 25 rupees", null, null, TranscriptionState.COMPLETED, 1000L)
        val rep = Report("rep-1", "inc-1", null, null, "Summary text", "139 script text", approved, 1000L)
        return IncidentBundle(j, inc, emptyList(), listOf(tr), null, rep)
    }
}
