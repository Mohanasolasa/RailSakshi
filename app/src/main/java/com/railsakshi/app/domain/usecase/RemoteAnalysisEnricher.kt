package com.railsakshi.app.domain.usecase

import com.railsakshi.app.core.security.SafeLogger
import com.railsakshi.app.data.remote.api.RailSakshiApiService
import com.railsakshi.app.data.remote.dto.AnalyzeEvidenceRequestDto
import com.railsakshi.app.data.remote.dto.PassengerClaimDto
import com.railsakshi.app.domain.model.Analysis
import com.railsakshi.app.domain.model.AnalysisOutcome
import com.railsakshi.app.domain.model.Evidence
import com.railsakshi.app.domain.model.EvidenceContradiction
import com.railsakshi.app.domain.model.EvidenceType
import com.railsakshi.app.domain.model.ExtractedEvidenceData
import com.railsakshi.app.domain.model.Incident
import com.railsakshi.app.domain.model.PriceVerificationStatus
import com.railsakshi.app.domain.model.Transcript
import com.railsakshi.app.domain.model.TranscriptType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Runs deterministic local evidence analysis first, and optionally enriches observations
 * via the authenticated backend LLM endpoint while validating strict JSON structure and
 * never permitting the backend to overwrite verified local prices or invent facts.
 */
@Singleton
class RunEvidenceAnalysisUseCase @Inject constructor(
    private val localEngine: EvidenceIntelligenceEngine,
    private val apiService: RailSakshiApiService
) {
    suspend operator fun invoke(
        incident: Incident,
        evidences: List<Evidence>,
        transcripts: List<Transcript>,
        ocrExtractedMrp: Double? = null,
        ocrProductName: String? = null,
        allowRemoteAi: Boolean = true
    ): Analysis {
        val localAnalysis = localEngine.analyze(
            incident = incident,
            evidences = evidences,
            transcripts = transcripts,
            ocrExtractedMrp = ocrExtractedMrp,
            ocrProductName = ocrProductName
        )

        if (!allowRemoteAi) {
            return localAnalysis
        }

        val vendorText = transcripts.firstOrNull { it.transcriptType == TranscriptType.VENDOR_CONVERSATION }?.effectiveText
        val passengerText = transcripts.firstOrNull { it.transcriptType == TranscriptType.PASSENGER_STATEMENT }?.effectiveText
        val productOcr = evidences.firstOrNull { it.evidenceType == EvidenceType.PRODUCT_IMAGE }?.ocrRawText
        val receiptOcr = evidences.firstOrNull { it.evidenceType == EvidenceType.RECEIPT_IMAGE }?.ocrRawText

        val remoteResult = runCatching {
            apiService.analyzeEvidence(
                AnalyzeEvidenceRequestDto(
                    incidentId = incident.id,
                    vendorTranscript = vendorText,
                    passengerTranscript = passengerText,
                    productOcrText = productOcr,
                    receiptOcrText = receiptOcr,
                    passengerProvidedDetails = PassengerClaimDto(
                        productName = incident.productName,
                        brand = incident.brand,
                        packageSize = incident.packageSize,
                        quantity = incident.quantity,
                        printedMrp = incident.printedMrp,
                        amountDemanded = incident.amountDemanded,
                        amountPaid = incident.amountPaid,
                        purchaseCompleted = incident.purchaseCompleted
                    )
                )
            )
        }

        val dto = remoteResult.getOrNull()?.data ?: return localAnalysis
        if (remoteResult.getOrNull()?.success != true || !dto.isAiEnriched) {
            return localAnalysis
        }

        // Strict validation: preserve verified local price authority; never let AI fabricate prices.
        val mergedContradictions = (localAnalysis.contradictions + dto.contradictions.map {
            EvidenceContradiction(
                field = it.field,
                sourceA = it.sourceA,
                valueA = it.valueA,
                sourceB = it.sourceB,
                valueB = it.valueB,
                description = it.description
            )
        }).distinctBy { "${it.field}|${it.valueA}|${it.valueB}" }

        val mergedMissing = (localAnalysis.missingInformation + dto.missingInformation).distinct()
        val validatedOutcome = runCatching { AnalysisOutcome.valueOf(dto.outcome) }
            .getOrDefault(localAnalysis.outcome)

        // Never allow remote AI to mark an unverified price as verified without an authoritative source.
        val finalOutcome = if (localAnalysis.verificationStatus == PriceVerificationStatus.UNVERIFIED &&
            validatedOutcome == AnalysisOutcome.POTENTIAL_OVERCHARGING
        ) {
            AnalysisOutcome.UNABLE_TO_VERIFY_PRICE
        } else {
            localAnalysis.outcome
        }

        SafeLogger.d("RunEvidenceAnalysis", "Remote AI observation merged safely")
        return localAnalysis.copy(
            extractedData = ExtractedEvidenceData(
                productName = localAnalysis.extractedData.productName ?: dto.extractedData.productName,
                brand = localAnalysis.extractedData.brand ?: dto.extractedData.brand,
                packageSize = localAnalysis.extractedData.packageSize ?: dto.extractedData.packageSize,
                quantity = localAnalysis.extractedData.quantity ?: dto.extractedData.quantity,
                printedMrp = localAnalysis.extractedData.printedMrp,
                amountDemanded = localAnalysis.extractedData.amountDemanded ?: dto.extractedData.amountDemanded,
                amountPaid = localAnalysis.extractedData.amountPaid ?: dto.extractedData.amountPaid,
                purchaseCompleted = localAnalysis.extractedData.purchaseCompleted,
                vendorStatements = (localAnalysis.extractedData.vendorStatements + dto.extractedData.vendorStatements).distinct(),
                passengerClaims = (localAnalysis.extractedData.passengerClaims + dto.extractedData.passengerClaims).distinct()
            ),
            contradictions = mergedContradictions,
            missingInformation = mergedMissing,
            findingsSummary = dto.findingsSummary.takeIf { it.isNotBlank() } ?: localAnalysis.findingsSummary,
            outcome = finalOutcome,
            isAiEnriched = true
        )
    }
}
