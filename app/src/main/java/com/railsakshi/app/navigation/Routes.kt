package com.railsakshi.app.navigation

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Language : Screen("language/{fromSettings}") {
        fun create(fromSettings: Boolean = false) = "language/$fromSettings"
    }
    data object OnboardingConsent : Screen("onboarding_consent")
    data object JourneyRegistration : Screen("journey_registration")
    data object Dashboard : Screen("dashboard/{journeyId}") {
        fun create(journeyId: String) = "dashboard/$journeyId"
    }
    data object VendorRecording : Screen("vendor_recording/{incidentId}") {
        fun create(incidentId: String) = "vendor_recording/$incidentId"
    }
    data object PassengerStatement : Screen("passenger_statement/{incidentId}") {
        fun create(incidentId: String) = "passenger_statement/$incidentId"
    }
    data object SupportingEvidence : Screen("supporting_evidence/{incidentId}") {
        fun create(incidentId: String) = "supporting_evidence/$incidentId"
    }
    data object TranscriptionReview : Screen("transcription_review/{incidentId}") {
        fun create(incidentId: String) = "transcription_review/$incidentId"
    }
    data object IncidentAnalysis : Screen("incident_analysis/{incidentId}") {
        fun create(incidentId: String) = "incident_analysis/$incidentId"
    }
    data object IncidentReport : Screen("incident_report/{incidentId}") {
        fun create(incidentId: String) = "incident_report/$incidentId"
    }
    data object ComplaintAssistance : Screen("complaint_assistance/{incidentId}") {
        fun create(incidentId: String) = "complaint_assistance/$incidentId"
    }
    data object IncidentHistory : Screen("incident_history")
    data object Settings : Screen("settings")
    data object LegalDocument : Screen("legal/{docType}") {
        fun create(docType: String) = "legal/$docType"
    }
}
