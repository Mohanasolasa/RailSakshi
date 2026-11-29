package com.railsakshi.app.domain.usecase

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
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Deterministic, testable Evidence Intelligence Engine.
 * Reconciles vendor transcripts, passenger statements, OCR fields, and authoritative pricing
 * without fabricating facts, guessing missing prices, or declaring guilt.
 */
@Singleton
class EvidenceIntelligenceEngine @Inject constructor(
    private val priceVerificationService: PriceVerificationService
) {
    suspend fun analyze(
        incident: Incident,
        evidences: List<Evidence>,
        transcripts: List<Transcript>,
        ocrExtractedMrp: Double? = null,
        ocrProductName: String? = null
    ): Analysis {
        val vendorTranscript = transcripts
            .firstOrNull { it.transcriptType == TranscriptType.VENDOR_CONVERSATION }
            ?.effectiveText
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        val passengerTranscript = transcripts
            .firstOrNull { it.transcriptType == TranscriptType.PASSENGER_STATEMENT }
            ?.effectiveText
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        // Step 1: Structured extraction across all sources
        val vendorAmounts = vendorTranscript?.let { extractCurrencyAmounts(it) }.orEmpty()
        val passengerAmounts = passengerTranscript?.let { extractCurrencyAmounts(it) }.orEmpty()

        val resolvedProductName = incident.productName?.takeIf { it.isNotBlank() }
            ?: ocrProductName?.takeIf { it.isNotBlank() }
            ?: inferProductFromText(passengerTranscript ?: vendorTranscript)

        val resolvedQuantity = incident.quantity.coerceAtLeast(1)
        val resolvedMrp = incident.printedMrp ?: ocrExtractedMrp
        val resolvedDemanded = incident.amountDemanded
            ?: vendorAmounts.maxOrNull()
            ?: passengerAmounts.maxOrNull()
        val resolvedPaid = incident.amountPaid

        val extracted = ExtractedEvidenceData(
            productName = resolvedProductName,
            brand = incident.brand,
            packageSize = incident.packageSize,
            quantity = resolvedQuantity,
            printedMrp = resolvedMrp,
            amountDemanded = resolvedDemanded,
            amountPaid = resolvedPaid,
            purchaseCompleted = incident.purchaseCompleted,
            vendorStatements = vendorTranscript?.let { listOf(it) }.orEmpty(),
            passengerClaims = passengerTranscript?.let { listOf(it) }.orEmpty()
        )

        // Step 2 & 3: Evidence reconciliation and contradiction detection
        val contradictions = mutableListOf<EvidenceContradiction>()

        if (incident.printedMrp != null && ocrExtractedMrp != null &&
            abs(incident.printedMrp - ocrExtractedMrp) > 0.01
        ) {
            contradictions += EvidenceContradiction(
                field = "printedMrp",
                sourceA = "Passenger / Corrected Entry",
                valueA = "₹${formatMoney(incident.printedMrp)}",
                sourceB = "Product OCR",
                valueB = "₹${formatMoney(ocrExtractedMrp)}",
                description = "Entered printed MRP differs from OCR-detected MRP text."
            )
        }

        if (vendorAmounts.isNotEmpty() && incident.amountDemanded != null) {
            val closestVendorAmount = vendorAmounts.minByOrNull { abs(it - incident.amountDemanded) }
            if (closestVendorAmount != null && abs(closestVendorAmount - incident.amountDemanded) > 0.01 &&
                vendorAmounts.none { abs(it - incident.amountDemanded) <= 0.01 }
            ) {
                contradictions += EvidenceContradiction(
                    field = "amountDemanded",
                    sourceA = "Vendor Audio Transcript",
                    valueA = vendorAmounts.joinToString(", ") { "₹${formatMoney(it)}" },
                    sourceB = "Passenger Recorded Amount Demanded",
                    valueB = "₹${formatMoney(incident.amountDemanded)}",
                    description = "Amount mentioned in vendor transcript differs from amount demanded recorded by passenger."
                )
            }
        }

        if (!incident.purchaseCompleted && resolvedPaid != null && resolvedPaid > 0.0) {
            contradictions += EvidenceContradiction(
                field = "purchaseStatus",
                sourceA = "Purchase Status",
                valueA = "Refused / Not Purchased",
                sourceB = "Amount Paid",
                valueB = "₹${formatMoney(resolvedPaid)}",
                description = "Purchase is marked as not completed, but a non-zero amount paid was entered."
            )
        }

        if (!incident.productName.isNullOrBlank() && !ocrProductName.isNullOrBlank() &&
            !incident.productName.equals(ocrProductName, ignoreCase = true) &&
            !ocrProductName.contains(incident.productName, ignoreCase = true) &&
            !incident.productName.contains(ocrProductName, ignoreCase = true)
        ) {
            contradictions += EvidenceContradiction(
                field = "productName",
                sourceA = "Passenger Entry",
                valueA = incident.productName,
                sourceB = "Product OCR",
                valueB = ocrProductName,
                description = "Product name entered manually differs from product name read by OCR."
            )
        }

        // Step 4: Missing information detection
        val missingInfo = mutableListOf<String>()
        if (evidences.none { it.evidenceType == EvidenceType.VENDOR_AUDIO }) {
            missingInfo += "Vendor conversation audio recording is missing."
        }
        if (evidences.none { it.evidenceType == EvidenceType.PASSENGER_AUDIO }) {
            missingInfo += "Independent passenger statement recording is missing."
        }
        if (resolvedProductName.isNullOrBlank()) {
            missingInfo += "Product name is not specified."
        }
        if (resolvedDemanded == null) {
            missingInfo += "Amount demanded by vendor is not specified."
        }
        if (evidences.none { it.evidenceType == EvidenceType.PRODUCT_IMAGE || it.evidenceType == EvidenceType.RECEIPT_IMAGE }) {
            missingInfo += "No product photograph or receipt photograph attached."
        }

        // Step 5: Authoritative price verification
        val priceCheck = priceVerificationService.verifyPrice(
            productName = resolvedProductName,
            packageSize = incident.packageSize,
            printedMrp = resolvedMrp
        )

        // Step 6: Non-judgmental outcome classification
        val expectedTotal = priceCheck.applicableUnitPrice?.times(resolvedQuantity)
        val observedDemand = resolvedDemanded ?: resolvedPaid

        val outcome: AnalysisOutcome
        val summary: String

        when {
            resolvedProductName.isNullOrBlank() || observedDemand == null -> {
                outcome = AnalysisOutcome.INSUFFICIENT_EVIDENCE
                summary = "Insufficient structured evidence to evaluate pricing. Ensure product name and demanded amount are recorded."
            }
            priceCheck.status == PriceVerificationStatus.UNVERIFIED || expectedTotal == null -> {
                outcome = AnalysisOutcome.UNABLE_TO_VERIFY_PRICE
                summary = "Price could not be independently verified for '${resolvedProductName}'. " +
                    "Demanded amount recorded: ₹${formatMoney(observedDemand)} for qty $resolvedQuantity. " +
                    "Attach a clear MRP photo or verify against https://menurates.irctc.co.in/."
            }
            observedDemand > expectedTotal + 0.01 -> {
                outcome = AnalysisOutcome.POTENTIAL_OVERCHARGING
                val difference = observedDemand - expectedTotal
                summary = "Potential overcharging observed: ₹${formatMoney(observedDemand)} demanded for $resolvedQuantity x $resolvedProductName " +
                    "compared to reference price ₹${formatMoney(expectedTotal)} (₹${formatMoney(priceCheck.applicableUnitPrice)} per unit; " +
                    "difference of ₹${formatMoney(difference)}). This is an evidence observation, not a legal determination."
            }
            else -> {
                outcome = AnalysisOutcome.NO_APPARENT_DISCREPANCY
                summary = "No apparent price discrepancy observed: ₹${formatMoney(observedDemand)} does not exceed " +
                    "reference total ₹${formatMoney(expectedTotal)} for $resolvedQuantity x $resolvedProductName."
            }
        }

        return Analysis(
            id = UUID.randomUUID().toString(),
            incidentId = incident.id,
            extractedData = extracted,
            contradictions = contradictions,
            missingInformation = missingInfo,
            findingsSummary = summary,
            outcome = outcome,
            verificationStatus = priceCheck.status,
            applicableUnitPrice = priceCheck.applicableUnitPrice,
            priceSource = priceCheck.source,
            priceEffectiveDate = priceCheck.effectiveDate,
            isAiEnriched = false,
            passengerReviewed = false,
            createdAt = System.currentTimeMillis()
        )
    }

    fun extractCurrencyAmounts(text: String): List<Double> {
        val pattern = Regex("(?:₹|rs\\.?|inr|rupees?)\\s*(\\d+(?:\\.\\d{1,2})?)|(\\d+(?:\\.\\d{1,2})?)\\s*(?:rupees?|rs\\.?|only)", RegexOption.IGNORE_CASE)
        return pattern.findAll(text)
            .mapNotNull { match ->
                val raw = match.groupValues[1].ifBlank { match.groupValues[2] }
                raw.toDoubleOrNull()?.takeIf { it in 1.0..10000.0 }
            }
            .distinct()
            .toList()
    }

    private fun inferProductFromText(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val lower = text.lowercase()
        return when {
            lower.contains("rail neer") -> "Rail Neer Water"
            lower.contains("water") || lower.contains("bottle") -> "Packaged Drinking Water"
            lower.contains("tea") || lower.contains("chai") -> "Standard Tea"
            lower.contains("coffee") -> "Standard Coffee"
            lower.contains("biryani") -> "Veg Biryani"
            lower.contains("janta meal") -> "Janta Meal"
            lower.contains("thali") || lower.contains("meal") -> "Standard Veg Meal"
            lower.contains("breakfast") -> "Standard Veg Breakfast"
            else -> null
        }
    }

    private fun formatMoney(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else String.format("%.2f", value)
}
