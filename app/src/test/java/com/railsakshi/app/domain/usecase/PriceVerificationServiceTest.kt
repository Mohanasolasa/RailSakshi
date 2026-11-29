package com.railsakshi.app.domain.usecase

import com.railsakshi.app.data.local.database.PriceCatalogSeed
import com.railsakshi.app.data.repository.toDomain
import com.railsakshi.app.domain.model.PriceRecord
import com.railsakshi.app.domain.model.PriceVerificationStatus
import com.railsakshi.app.domain.repository.PriceCatalogRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private class FakePriceCatalogRepository : PriceCatalogRepository {
    private val records = PriceCatalogSeed.defaultRecords().map { it.toDomain() }
    override suspend fun ensureSeeded() {}
    override suspend fun getAllRecords(): List<PriceRecord> = records
    override suspend fun findMatchingTariff(productName: String?, packageSize: String?): PriceRecord? {
        if (productName.isNullOrBlank()) return null
        val q = "${productName.lowercase()} ${packageSize.orEmpty().lowercase()}"
        return when {
            q.contains("rail neer") && q.contains("500") -> records.first { it.normalizedKey == "rail_neer_500ml" }
            q.contains("rail neer") -> records.first { it.normalizedKey == "rail_neer_1l" }
            q.contains("tea") -> records.first { it.normalizedKey == "standard_tea" }
            else -> null
        }
    }
}

class PriceVerificationServiceTest {

    private val service = PriceVerificationService(FakePriceCatalogRepository())

    @Test
    fun `uses printed MRP when available`() = runTest {
        val res = service.verifyPrice("Packaged Biscuit", "100g", 20.0)
        assertEquals(PriceVerificationStatus.VERIFIED_MRP, res.status)
        assertEquals(20.0, res.applicableUnitPrice ?: 0.0, 0.001)
    }

    @Test
    fun `matches static IRCTC tariff when MRP absent`() = runTest {
        val res = service.verifyPrice("Standard Tea", "150 ml", null)
        assertEquals(PriceVerificationStatus.VERIFIED_RAILWAY_TARIFF, res.status)
        assertEquals(10.0, res.applicableUnitPrice ?: 0.0, 0.001)
    }

    @Test
    fun `never fabricates price for unknown product`() = runTest {
        val res = service.verifyPrice("Special Masala Puff", null, null)
        assertEquals(PriceVerificationStatus.UNVERIFIED, res.status)
        assertNull(res.applicableUnitPrice)
        assertEquals("Price could not be independently verified.", res.displayMessage)
    }
}
