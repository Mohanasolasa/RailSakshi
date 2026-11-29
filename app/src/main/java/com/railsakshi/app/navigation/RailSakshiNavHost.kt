package com.railsakshi.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.railsakshi.app.domain.model.IncidentStatus
import com.railsakshi.app.presentation.analysis.IncidentAnalysisScreen
import com.railsakshi.app.presentation.complaint.ComplaintAssistanceScreen
import com.railsakshi.app.presentation.dashboard.JourneyDashboardScreen
import com.railsakshi.app.presentation.evidence.SupportingEvidenceScreen
import com.railsakshi.app.presentation.history.IncidentHistoryScreen
import com.railsakshi.app.presentation.history.SettingsScreen
import com.railsakshi.app.presentation.journey.JourneyRegistrationScreen
import com.railsakshi.app.presentation.recording.VendorRecordingScreen
import com.railsakshi.app.presentation.report.IncidentReportScreen
import com.railsakshi.app.presentation.splash.LanguageSelectionScreen
import com.railsakshi.app.presentation.splash.LegalDocumentScreen
import com.railsakshi.app.presentation.splash.OnboardingConsentScreen
import com.railsakshi.app.presentation.splash.SplashScreen
import com.railsakshi.app.presentation.statement.PassengerStatementScreen
import com.railsakshi.app.presentation.transcription.TranscriptionReviewScreen
import com.railsakshi.app.presentation.viewmodel.IncidentFlowViewModel
import com.railsakshi.app.presentation.viewmodel.JourneyViewModel
import com.railsakshi.app.presentation.viewmodel.SessionViewModel
import com.railsakshi.app.presentation.viewmodel.StartupDestination

@Composable
fun RailSakshiNavHost(
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val prefs by sessionViewModel.preferences.collectAsState()
    val networkStatus by sessionViewModel.networkStatus.collectAsState()
    val startupDestination by sessionViewModel.startupDestination.collectAsState()
    val maintenanceMessage by sessionViewModel.maintenanceMessage.collectAsState()

    val journeyViewModel: JourneyViewModel = hiltViewModel()
    val isOnline = networkStatus.isOnline

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                startupDestination = startupDestination,
                onNavigate = { dest ->
                    val target = when (dest) {
                        StartupDestination.Loading -> return@SplashScreen
                        StartupDestination.LanguageSelection -> Screen.Language.create(false)
                        StartupDestination.OnboardingConsent -> Screen.OnboardingConsent.route
                        StartupDestination.JourneyRegistration -> Screen.JourneyRegistration.route
                        is StartupDestination.Dashboard -> Screen.Dashboard.create(dest.journeyId)
                    }
                    navController.navigate(target) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.Language.route,
            arguments = listOf(navArgument("fromSettings") { type = NavType.BoolType })
        ) { entry ->
            val fromSettings = entry.arguments?.getBoolean("fromSettings") ?: false
            LanguageSelectionScreen(
                currentLanguage = prefs.language,
                isOnline = isOnline,
                fromSettings = fromSettings,
                onSelectLanguage = { sessionViewModel.selectLanguage(it) },
                onContinue = {
                    if (fromSettings) {
                        navController.popBackStack()
                    } else if (prefs.onboardingCompleted) {
                        navController.navigate(Screen.JourneyRegistration.route) {
                            popUpTo(Screen.Language.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Screen.OnboardingConsent.route) {
                            popUpTo(Screen.Language.route) { inclusive = true }
                        }
                    }
                },
                onBack = if (fromSettings) { { navController.popBackStack() } } else null
            )
        }

        composable(Screen.OnboardingConsent.route) {
            OnboardingConsentScreen(
                isOnline = isOnline,
                onAccept = {
                    sessionViewModel.acceptConsentAndCompleteOnboarding()
                    navController.navigate(Screen.JourneyRegistration.route) {
                        popUpTo(Screen.OnboardingConsent.route) { inclusive = true }
                    }
                },
                onOpenLegal = { doc ->
                    navController.navigate(Screen.LegalDocument.create(doc))
                }
            )
        }

        composable(Screen.JourneyRegistration.route) {
            val formState by journeyViewModel.formState.collectAsState()
            val speechState by journeyViewModel.speechState.collectAsState()
            JourneyRegistrationScreen(
                formState = formState,
                speechState = speechState,
                language = prefs.language,
                voiceGuidanceEnabled = prefs.voiceGuidanceEnabled,
                isOnline = isOnline,
                viewModel = journeyViewModel,
                onJourneySaved = { journeyId ->
                    navController.navigate(Screen.Dashboard.create(journeyId)) {
                        popUpTo(Screen.JourneyRegistration.route) { inclusive = true }
                    }
                },
                onOpenSettings = { navController.navigate(Screen.Settings.route) },
                onBack = if (navController.previousBackStackEntry != null) {
                    { navController.popBackStack() }
                } else null
            )
        }

        composable(
            route = Screen.Dashboard.route,
            arguments = listOf(navArgument("journeyId") { type = NavType.StringType })
        ) { entry ->
            val journeyId = entry.arguments?.getString("journeyId") ?: return@composable
            val journey by journeyViewModel.observeJourney(journeyId).collectAsState(initial = null)
            val incidents by journeyViewModel.observeIncidentsForJourney(journeyId).collectAsState(initial = emptyList())
            val draft by journeyViewModel.draftIncident.collectAsState()

            LaunchedEffect(journeyId) {
                journeyViewModel.refreshDraftIncident()
            }

            JourneyDashboardScreen(
                journey = journey,
                incidents = incidents,
                draftIncident = draft,
                isOnline = isOnline,
                onReportNewIncident = {
                    journeyViewModel.createNewIncident(journeyId) { incidentId ->
                        navController.navigate(Screen.VendorRecording.create(incidentId))
                    }
                },
                onOpenIncident = { inc ->
                    val dest = when (inc.status) {
                        IncidentStatus.DRAFT, IncidentStatus.RECORDING_VENDOR ->
                            Screen.VendorRecording.create(inc.id)
                        IncidentStatus.RECORDING_PASSENGER ->
                            Screen.PassengerStatement.create(inc.id)
                        IncidentStatus.EVIDENCE_COLLECTED ->
                            Screen.SupportingEvidence.create(inc.id)
                        IncidentStatus.ANALYZED ->
                            Screen.IncidentAnalysis.create(inc.id)
                        IncidentStatus.REPORT_APPROVED ->
                            Screen.IncidentReport.create(inc.id)
                        IncidentStatus.COMPLAINT_PREPARED ->
                            Screen.ComplaintAssistance.create(inc.id)
                    }
                    navController.navigate(dest)
                },
                onUpdateJourneyStatus = { status ->
                    journeyViewModel.updateJourneyStatus(journeyId, status)
                },
                onRegisterAnotherJourney = {
                    navController.navigate(Screen.JourneyRegistration.route)
                },
                onOpenHistory = {
                    navController.navigate(Screen.IncidentHistory.route)
                },
                onOpenSettings = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        composable(
            route = Screen.VendorRecording.route,
            arguments = listOf(navArgument("incidentId") { type = NavType.StringType })
        ) { entry ->
            val incidentId = entry.arguments?.getString("incidentId") ?: return@composable
            val flowVm: IncidentFlowViewModel = hiltViewModel()
            LaunchedEffect(incidentId) { flowVm.bindIncident(incidentId) }

            val bundle by flowVm.bundle.collectAsState()
            val recordingState by flowVm.recordingState.collectAsState()
            val playbackState by flowVm.playbackState.collectAsState()

            VendorRecordingScreen(
                incidentId = incidentId,
                bundle = bundle,
                recordingState = recordingState,
                playbackState = playbackState,
                isOnline = isOnline,
                onStartRecording = { flowVm.startVendorRecording(incidentId) },
                onStopRecording = { flowVm.stopActiveRecording() },
                onDiscardActiveRecording = { flowVm.discardActiveRecording() },
                onDeleteSavedRecording = { flowVm.deleteAudioEvidence(it) },
                onTogglePlayback = { flowVm.toggleAudioPlayback(it) },
                onProceedToStatement = {
                    flowVm.stopAudioPlayback()
                    navController.navigate(Screen.PassengerStatement.create(incidentId))
                },
                onSkipToEvidence = {
                    flowVm.stopAudioPlayback()
                    navController.navigate(Screen.SupportingEvidence.create(incidentId))
                },
                onBack = {
                    flowVm.stopAudioPlayback()
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.PassengerStatement.route,
            arguments = listOf(navArgument("incidentId") { type = NavType.StringType })
        ) { entry ->
            val incidentId = entry.arguments?.getString("incidentId") ?: return@composable
            val flowVm: IncidentFlowViewModel = hiltViewModel()
            LaunchedEffect(incidentId) { flowVm.bindIncident(incidentId) }

            val bundle by flowVm.bundle.collectAsState()
            val recordingState by flowVm.recordingState.collectAsState()
            val playbackState by flowVm.playbackState.collectAsState()

            PassengerStatementScreen(
                incidentId = incidentId,
                bundle = bundle,
                recordingState = recordingState,
                playbackState = playbackState,
                language = prefs.language,
                voiceGuidanceEnabled = prefs.voiceGuidanceEnabled,
                isOnline = isOnline,
                onSpeakPrompt = { prompt -> flowVm.speakInstruction(prompt, prefs.language, prefs.voiceGuidanceEnabled) },
                onStartRecording = { flowVm.startPassengerStatementRecording(incidentId) },
                onStopRecording = { flowVm.stopActiveRecording() },
                onTogglePlayback = { flowVm.toggleAudioPlayback(it) },
                onSaveDetails = { product, brand, size, qty, mrp, demanded, paid, completed, statement ->
                    flowVm.savePassengerTransactionDetails(
                        product, brand, size, qty, mrp, demanded, paid, completed, statement
                    )
                },
                onContinueToEvidence = {
                    flowVm.stopAudioPlayback()
                    navController.navigate(Screen.SupportingEvidence.create(incidentId))
                },
                onBack = {
                    flowVm.stopAudioPlayback()
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.SupportingEvidence.route,
            arguments = listOf(navArgument("incidentId") { type = NavType.StringType })
        ) { entry ->
            val incidentId = entry.arguments?.getString("incidentId") ?: return@composable
            val flowVm: IncidentFlowViewModel = hiltViewModel()
            LaunchedEffect(incidentId) { flowVm.bindIncident(incidentId) }

            val bundle by flowVm.bundle.collectAsState()
            val feedback by flowVm.feedback.collectAsState()

            SupportingEvidenceScreen(
                incidentId = incidentId,
                bundle = bundle,
                feedback = feedback,
                isOnline = isOnline,
                onCreatePhotoFile = { type -> flowVm.createPhotoTargetFile(incidentId, type) },
                onPhotoCaptured = { file, type -> flowVm.attachCapturedImageFile(incidentId, file, type) },
                onGalleryImageSelected = { uri, type -> flowVm.attachGalleryImageUri(incidentId, uri, type) },
                onSaveCorrectedProductFields = { product, brand, size, mrp ->
                    val inc = bundle?.incident
                    flowVm.savePassengerTransactionDetails(
                        productName = product,
                        brand = brand,
                        packageSize = size,
                        quantityText = (inc?.quantity ?: 1).toString(),
                        printedMrpText = mrp,
                        amountDemandedText = inc?.amountDemanded?.toString().orEmpty(),
                        amountPaidText = inc?.amountPaid?.toString().orEmpty(),
                        purchaseCompleted = inc?.purchaseCompleted ?: true
                    )
                },
                onContinueToTranscription = {
                    navController.navigate(Screen.TranscriptionReview.create(incidentId))
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.TranscriptionReview.route,
            arguments = listOf(navArgument("incidentId") { type = NavType.StringType })
        ) { entry ->
            val incidentId = entry.arguments?.getString("incidentId") ?: return@composable
            val flowVm: IncidentFlowViewModel = hiltViewModel()
            LaunchedEffect(incidentId) { flowVm.bindIncident(incidentId) }

            val bundle by flowVm.bundle.collectAsState()
            val playbackState by flowVm.playbackState.collectAsState()
            val feedback by flowVm.feedback.collectAsState()

            TranscriptionReviewScreen(
                bundle = bundle,
                playbackState = playbackState,
                feedback = feedback,
                isOnline = isOnline,
                onTranscribeAll = { flowVm.transcribeAllAudio() },
                onTogglePlayback = { flowVm.toggleAudioPlayback(it) },
                onSaveCorrection = { id, text -> flowVm.updateTranscriptCorrection(id, text) },
                onRunAnalysis = {
                    flowVm.stopAudioPlayback()
                    flowVm.runEvidenceAnalysis(allowRemoteAi = isOnline)
                    navController.navigate(Screen.IncidentAnalysis.create(incidentId))
                },
                onBack = {
                    flowVm.stopAudioPlayback()
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.IncidentAnalysis.route,
            arguments = listOf(navArgument("incidentId") { type = NavType.StringType })
        ) { entry ->
            val incidentId = entry.arguments?.getString("incidentId") ?: return@composable
            val flowVm: IncidentFlowViewModel = hiltViewModel()
            LaunchedEffect(incidentId) { flowVm.bindIncident(incidentId) }

            val bundle by flowVm.bundle.collectAsState()
            val feedback by flowVm.feedback.collectAsState()

            IncidentAnalysisScreen(
                bundle = bundle,
                feedback = feedback,
                isOnline = isOnline,
                onRunAnalysis = { remote -> flowVm.runEvidenceAnalysis(remote) },
                onMarkReviewedAndProceed = {
                    flowVm.markAnalysisReviewed()
                    navController.navigate(Screen.IncidentReport.create(incidentId))
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.IncidentReport.route,
            arguments = listOf(navArgument("incidentId") { type = NavType.StringType })
        ) { entry ->
            val incidentId = entry.arguments?.getString("incidentId") ?: return@composable
            val flowVm: IncidentFlowViewModel = hiltViewModel()
            LaunchedEffect(incidentId) { flowVm.bindIncident(incidentId) }

            val bundle by flowVm.bundle.collectAsState()
            val feedback by flowVm.feedback.collectAsState()

            IncidentReportScreen(
                bundle = bundle,
                feedback = feedback,
                isOnline = isOnline,
                onRegenerateDraft = { flowVm.regenerateReportAndSave(it) },
                onApproveReport = { flowVm.approveReport() },
                onExportPdf = { flowVm.generateAndPreparePdf() },
                onProceedToComplaint = {
                    navController.navigate(Screen.ComplaintAssistance.create(incidentId))
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.ComplaintAssistance.route,
            arguments = listOf(navArgument("incidentId") { type = NavType.StringType })
        ) { entry ->
            val incidentId = entry.arguments?.getString("incidentId") ?: return@composable
            val flowVm: IncidentFlowViewModel = hiltViewModel()
            LaunchedEffect(incidentId) { flowVm.bindIncident(incidentId) }

            val bundle by flowVm.bundle.collectAsState()
            val feedback by flowVm.feedback.collectAsState()

            ComplaintAssistanceScreen(
                bundle = bundle,
                feedback = feedback,
                isOnline = isOnline,
                onGeneratePdfIfNeeded = { flowVm.generateAndPreparePdf() },
                onSaveManualComplaintRef = { flowVm.saveManualComplaintReference(it) },
                onFinishToDashboard = {
                    val journeyId = bundle?.journey?.id
                    if (journeyId != null) {
                        navController.navigate(Screen.Dashboard.create(journeyId)) {
                            popUpTo(Screen.Dashboard.route) { inclusive = true }
                        }
                    } else {
                        navController.popBackStack()
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.IncidentHistory.route) {
            val incidents by journeyViewModel.allIncidents.collectAsState()
            IncidentHistoryScreen(
                incidents = incidents,
                isOnline = isOnline,
                onOpenIncident = { inc ->
                    navController.navigate(Screen.IncidentReport.create(inc.id))
                },
                onDeleteIncident = { id -> journeyViewModel.deleteIncident(id) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                preferences = prefs,
                availableStorageMb = sessionViewModel.availableStorageMb(),
                maintenanceMessage = maintenanceMessage,
                isOnline = isOnline,
                onChangeLanguage = { navController.navigate(Screen.Language.create(true)) },
                onToggleVoiceGuidance = { sessionViewModel.setVoiceGuidance(it) },
                onToggleWifiOnlySync = { sessionViewModel.setWifiOnlySync(it) },
                onSetRetentionDays = { sessionViewModel.setRetentionDays(it) },
                onManualSync = { sessionViewModel.triggerManualSync() },
                onCleanupDrafts = { sessionViewModel.cleanupOldDraftsNow() },
                onOpenLegal = { doc -> navController.navigate(Screen.LegalDocument.create(doc)) },
                onBack = {
                    sessionViewModel.clearMessage()
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.LegalDocument.route,
            arguments = listOf(navArgument("docType") { type = NavType.StringType })
        ) { entry ->
            val docType = entry.arguments?.getString("docType") ?: "privacy"
            LegalDocumentScreen(
                docType = docType,
                isOnline = isOnline,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
