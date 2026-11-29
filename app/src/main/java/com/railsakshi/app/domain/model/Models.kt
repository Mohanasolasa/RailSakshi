package com.railsakshi.app.domain.model

import kotlinx.serialization.Serializable

enum class SupportedLanguage(
    val code: String,
    val nativeLabel: String,
    val englishLabel: String,
    val speechLocaleTag: String
) {
    TELUGU("te", "తెలుగు", "Telugu", "te-IN"),
    HINDI("hi", "हिन्दी", "Hindi", "hi-IN"),
    TAMIL("ta", "தமிழ்", "Tamil", "ta-IN"),
    KANNADA("kn", "ಕನ್ನಡ", "Kannada", "kn-IN"),
    MALAYALAM("ml", "മലയാളം", "Malayalam", "ml-IN"),
    ENGLISH("en", "English", "English", "en-IN");

    companion object {
        fun fromCode(code: String?): SupportedLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

enum class JourneyType {
    PNR,
    UTS,
    MANUAL
}

enum class JourneyStatus {
    ACTIVE,
    ARRIVAL_PENDING,
    COMPLETED,
    ARCHIVED
}

enum class IncidentStatus {
    DRAFT,
    RECORDING_VENDOR,
    RECORDING_PASSENGER,
    EVIDENCE_COLLECTED,
    ANALYZED,
    REPORT_APPROVED,
    COMPLAINT_PREPARED
}

enum class SyncStatus {
    LOCAL_ONLY,
    PENDING_SYNC,
    UPLOADING,
    SYNCED,
    PROCESSING,
    ANALYSIS_COMPLETED,
    SYNC_FAILED
}

enum class EvidenceType {
    VENDOR_AUDIO,
    PASSENGER_AUDIO,
    PRODUCT_IMAGE,
    RECEIPT_IMAGE,
    TICKET_IMAGE
}

enum class TranscriptType {
    VENDOR_CONVERSATION,
    PASSENGER_STATEMENT
}

enum class TranscriptionState {
    NOT_STARTED,
    IN_PROGRESS,
    COMPLETED,
    FAILED
}

@Serializable
enum class AnalysisOutcome {
    POTENTIAL_OVERCHARGING,
    NO_APPARENT_DISCREPANCY,
    INSUFFICIENT_EVIDENCE,
    UNABLE_TO_VERIFY_PRICE
}

@Serializable
enum class PriceVerificationStatus {
    VERIFIED_MRP,
    VERIFIED_RAILWAY_TARIFF,
    UNVERIFIED
}

data class Journey(
    val id: String,
    val journeyType: JourneyType,
    val identifier: String,
    val trainNumber: String,
    val trainName: String,
    val source: String,
    val destination: String,
    val journeyDate: String,
    val status: JourneyStatus,
    val isVerified: Boolean,
    val syncStatus: SyncStatus,
    val createdAt: Long,
    val updatedAt: Long
)

data class Incident(
    val id: String,
    val journeyId: String,
    val productName: String?,
    val brand: String?,
    val packageSize: String?,
    val quantity: Int,
    val printedMrp: Double?,
    val amountDemanded: Double?,
    val amountPaid: Double?,
    val purchaseCompleted: Boolean,
    val status: IncidentStatus,
    val syncStatus: SyncStatus,
    val complaintReference: String?,
    val createdAt: Long,
    val updatedAt: Long
)

data class Evidence(
    val id: String,
    val incidentId: String,
    val evidenceType: EvidenceType,
    val localFilePath: String,
    val remoteFilePath: String?,
    val mimeType: String,
    val fileSize: Long,
    val ocrRawText: String?,
    val ocrExtractedJson: String?,
    val syncStatus: SyncStatus,
    val createdAt: Long
)

data class Transcript(
    val id: String,
    val incidentId: String,
    val evidenceId: String,
    val transcriptType: TranscriptType,
    val language: String,
    val originalText: String,
    val correctedText: String?,
    val uncertaintyNote: String?,
    val state: TranscriptionState,
    val createdAt: Long
) {
    val effectiveText: String
        get() = correctedText?.takeIf { it.isNotBlank() } ?: originalText
}

@Serializable
data class ExtractedEvidenceData(
    val productName: String? = null,
    val brand: String? = null,
    val packageSize: String? = null,
    val quantity: Int? = null,
    val printedMrp: Double? = null,
    val amountDemanded: Double? = null,
    val amountPaid: Double? = null,
    val purchaseCompleted: Boolean? = null,
    val vendorStatements: List<String> = emptyList(),
    val passengerClaims: List<String> = emptyList()
)

@Serializable
data class EvidenceContradiction(
    val field: String,
    val sourceA: String,
    val valueA: String,
    val sourceB: String,
    val valueB: String,
    val description: String
)

data class Analysis(
    val id: String,
    val incidentId: String,
    val extractedData: ExtractedEvidenceData,
    val contradictions: List<EvidenceContradiction>,
    val missingInformation: List<String>,
    val findingsSummary: String,
    val outcome: AnalysisOutcome,
    val verificationStatus: PriceVerificationStatus,
    val applicableUnitPrice: Double?,
    val priceSource: String?,
    val priceEffectiveDate: String?,
    val isAiEnriched: Boolean,
    val passengerReviewed: Boolean,
    val createdAt: Long
)

data class Report(
    val id: String,
    val incidentId: String,
    val localFilePath: String?,
    val remoteFilePath: String?,
    val complaintSummary: String,
    val helplineScript: String,
    val passengerApproved: Boolean,
    val createdAt: Long
)

data class PriceRecord(
    val id: String,
    val productName: String,
    val normalizedKey: String,
    val category: String,
    val unitDescription: String,
    val applicablePrice: Double,
    val source: String,
    val sourceUrl: String,
    val effectiveDate: String,
    val applicability: String,
    val verificationStatus: PriceVerificationStatus
)

data class IncidentBundle(
    val journey: Journey,
    val incident: Incident,
    val evidences: List<Evidence>,
    val transcripts: List<Transcript>,
    val analysis: Analysis?,
    val report: Report?
) {
    fun completenessScore(): Float {
        var score = 0
        val total = 5
        if (evidences.any { it.evidenceType == EvidenceType.VENDOR_AUDIO }) score++
        if (evidences.any { it.evidenceType == EvidenceType.PASSENGER_AUDIO }) score++
        if (evidences.any { it.evidenceType == EvidenceType.PRODUCT_IMAGE || it.evidenceType == EvidenceType.RECEIPT_IMAGE }) score++
        if (transcripts.isNotEmpty() || !incident.productName.isNullOrBlank()) score++
        if (incident.amountDemanded != null) score++
        return score.toFloat() / total.toFloat()
    }
}
