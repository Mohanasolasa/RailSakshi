package com.railsakshi.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ApiResponse<T>(
    val success: Boolean,
    val data: T? = null,
    val error: ApiError? = null,
    val timestamp: String? = null
)

@Serializable
data class ApiError(
    val code: String,
    val message: String
)

@Serializable
data class JourneySyncRequest(
    val id: String,
    val journeyType: String,
    val identifier: String,
    val trainNumber: String,
    val trainName: String,
    val source: String,
    val destination: String,
    val journeyDate: String,
    val status: String,
    val isVerified: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class JourneyResponseDto(
    val id: String,
    val journeyType: String,
    val identifier: String,
    val trainNumber: String,
    val trainName: String,
    val source: String,
    val destination: String,
    val journeyDate: String,
    val status: String,
    val isVerified: Boolean
)

@Serializable
data class IncidentSyncRequest(
    val id: String,
    val journeyId: String,
    val productName: String? = null,
    val brand: String? = null,
    val packageSize: String? = null,
    val quantity: Int = 1,
    val printedMrp: Double? = null,
    val amountDemanded: Double? = null,
    val amountPaid: Double? = null,
    val purchaseCompleted: Boolean = true,
    val status: String,
    val complaintReference: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class IncidentResponseDto(
    val id: String,
    val journeyId: String,
    val status: String,
    val syncVersion: Int = 1
)

@Serializable
data class TranscriptionResponseDto(
    val transcript: String,
    val detectedLanguage: String,
    val uncertaintyNote: String? = null,
    val provider: String = "unavailable"
)

@Serializable
data class OcrRequestDto(
    val imageBase64: String,
    val evidenceType: String
)

@Serializable
data class OcrResponseDto(
    val rawText: String,
    val productName: String? = null,
    val brand: String? = null,
    val packageSize: String? = null,
    val printedMrp: Double? = null,
    val pnrOrUtsCandidate: String? = null
)

@Serializable
data class AnalyzeEvidenceRequestDto(
    val incidentId: String,
    val vendorTranscript: String?,
    val passengerTranscript: String?,
    val productOcrText: String?,
    val receiptOcrText: String?,
    val passengerProvidedDetails: PassengerClaimDto
)

@Serializable
data class PassengerClaimDto(
    val productName: String? = null,
    val brand: String? = null,
    val packageSize: String? = null,
    val quantity: Int = 1,
    val printedMrp: Double? = null,
    val amountDemanded: Double? = null,
    val amountPaid: Double? = null,
    val purchaseCompleted: Boolean = true
)

@Serializable
data class AnalyzeEvidenceResponseDto(
    val extractedData: ExtractedDataDto,
    val contradictions: List<ContradictionDto> = emptyList(),
    val missingInformation: List<String> = emptyList(),
    val findingsSummary: String,
    val outcome: String,
    val verificationStatus: String,
    val priceSource: String? = null,
    val isAiEnriched: Boolean = false
)

@Serializable
data class ExtractedDataDto(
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
data class ContradictionDto(
    val field: String,
    val sourceA: String,
    val valueA: String,
    val sourceB: String,
    val valueB: String,
    val description: String
)

@Serializable
data class ReportSyncRequestDto(
    val id: String,
    val incidentId: String,
    val complaintSummary: String,
    val helplineScript: String,
    val passengerApproved: Boolean,
    val createdAt: Long
)

@Serializable
data class ReportResponseDto(
    val id: String,
    val incidentId: String,
    val passengerApproved: Boolean
)
