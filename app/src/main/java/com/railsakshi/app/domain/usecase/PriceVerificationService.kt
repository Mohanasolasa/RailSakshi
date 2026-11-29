package com.railsakshi.app.domain.usecase

import com.railsakshi.app.domain.model.PriceRecord
import com.railsakshi.app.domain.model.PriceVerificationStatus
import com.railsakshi.app.domain.repository.PriceCatalogRepository
import javax.inject.Inject
import javax.inject.Singleton

data class PriceVerificationResult(
    val status: PriceVerificationStatus,
    val applicableUnitPrice: Double?,
    val source: String?,
    val effectiveDate: String?,
    val applicability: String?,
    val displayMessage: String
)

/**
 * Verifies product pricing strictly against either:
 * 1) Printed MRP from packaged product evidence, or
 * 2) Authoritative Indian Railways / IRCTC static tariff records.
 * Never fabricates prices or labels AI estimates as official prices.
 */
@Singleton
class PriceVerificationService @Inject constructor(
    private val priceCatalogRepository: PriceCatalogRepository
) {
    suspend fun verifyPrice(
        productName: String?,
        packageSize: String?,
        printedMrp: Double?
    ): PriceVerificationResult {
        if (printedMrp != null && printedMrp > 0.0) {
            return PriceVerificationResult(
                status = PriceVerificationStatus.VERIFIED_MRP,
                applicableUnitPrice = printedMrp,
                source = "Printed MRP on product package / OCR review",
                effectiveDate = "Printed on item packaging",
                applicability = "Legal Metrology Packaged Commodities Rules (max retail price)",
                displayMessage = "Verified against printed MRP of ₹${formatAmount(printedMrp)} per unit."
            )
        }

        val tariff: PriceRecord? = priceCatalogRepository.findMatchingTariff(productName, packageSize)
        if (tariff != null) {
            return PriceVerificationResult(
                status = tariff.verificationStatus,
                applicableUnitPrice = tariff.applicablePrice,
                source = "${tariff.source} (${tariff.sourceUrl})",
                effectiveDate = tariff.effectiveDate,
                applicability = tariff.applicability,
                displayMessage = "Matched static reference tariff: ₹${formatAmount(tariff.applicablePrice)} (${tariff.unitDescription})."
            )
        }

        return PriceVerificationResult(
            status = PriceVerificationStatus.UNVERIFIED,
            applicableUnitPrice = null,
            source = null,
            effectiveDate = null,
            applicability = null,
            displayMessage = "Price could not be independently verified."
        )
    }

    private fun formatAmount(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else String.format("%.2f", value)
}
