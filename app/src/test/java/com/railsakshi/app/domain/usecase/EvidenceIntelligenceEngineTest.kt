package com.railsakshi.app.domain.usecase

import com.railsakshi.app.data.local.database.PriceCatalogSeed
import com.railsakshi.app.data.remote.api.RailSakshiApiService
import com.railsakshi.app.data.repository.toDomain
import com.railsakshi.app.domain.model.AnalysisOutcome
import com.railsakshi.app.domain.model.Evidence
import com.railsakshi.app.domain.model.EvidenceType
import com.railsakshi.app.domain.model.Incident
import com.railsakshi.app.domain.model.IncidentStatus
import com.railsakshi.app.domain.model.PriceRecord
import com.railsakshi.app.domain.model.PriceVerificationStatus
import com.railsakshi.app.domain.model.SyncStatus
import com.railsakshi.app.domain.model.Transcript
import com.railsakshi.app.domain.model.TranscriptType
import com.railsakshi.app.domain.model.TranscriptionState
import com.railsakshi.app.domain.repository.PriceCatalogRepository
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

private class StaticCatalogRepo : PriceCatalogRepository {
    private val items = PriceCatalogSeed.defaultRecords().map { it.toDomain() }
    override suspend fun ensureSeeded() {}
    override suspend fun getAllRecords(): List<PriceRecord> = items
    override suspend fun findMatchingTariff(productName: String?, packageSize: String?): PriceRecord? {
        val q = productName?.lowercase() ?: return null
        return when {
            q.contains("rail neer") -> items.first { it.normalizedKey == "rail_neer_1l" }
            q.contains("tea") -> items.first { it.normalizedKey == "standard_tea" }
            else -> null
        }
    }
}

class EvidenceIntelligenceEngineTest {

    private val priceService = PriceVerificationService(StaticCatalogRepo())
    private val engine = EvidenceIntelligenceEngine(priceService)

    private fun baseIncident(
        productName: String? = "Rail Neer",
        qty: Int = 1,
        mrp: Double? = 15.0,
        demanded: Double? = 25.0,
        paid: Double? = 25.0,
        completed: Boolean = true
    ) = Incident(
        id = "inc-1",
        journeyId = "j-1",
        productName = productName,
        brand = "Rail Neer",
        packageSize = "1L",
        quantity = qty,
        printedMrp = mrp,
        amountDemanded = demanded,
        amountPaid = paid,
        purchaseCompleted = completed,
        status = IncidentStatus.EVIDENCE_COLLECTED,
        syncStatus = SyncStatus.LOCAL_ONLY,
        complaintReference = null,
        createdAt = 1000L,
        updatedAt = 1000L
    )

    @Test
    fun `detects potential overcharging when demanded exceeds printed MRP`() = runTest {
        val analysis = engine.analyze(
            incident = baseIncident(mrp = 15.0, demanded = 25.0, paid = 25.0),
            evidences = listOf(
                Evidence("e1", "inc-1", EvidenceType.VENDOR_AUDIO, "/tmp/v.m4a", null, "audio/mp4", 100, null, null, SyncStatus.LOCAL_ONLY, 1000L),
                Evidence("e2", "inc-1", EvidenceType.PASSENGER_AUDIO, "/tmp/p.m4a", null, "audio/mp4", 100, null, null, SyncStatus.LOCAL_ONLY, 1000L)
            ),
            transcripts = listOf(
                Transcript("t1", "inc-1", "e1", TranscriptType.VENDOR_CONVERSATION, "en", "That bottle is ₹25.", null, null, TranscriptionState.COMPLETED, 1000L)
            )
        )
        assertEquals(AnalysisOutcome.POTENTIAL_OVERCHARGING, analysis.outcome)
        assertEquals(PriceVerificationStatus.VERIFIED_MRP, analysis.verificationStatus)
        assertTrue(analysis.contradictions.isEmpty())
    }

    @Test
    fun `detects contradictions between vendor transcript, OCR MRP, and refusal status`() = runTest {
        val analysis = engine.analyze(
            incident = baseIncident(mrp = 15.0, demanded = 25.0, paid = 20.0, completed = false),
            evidences = emptyList(),
            transcripts = listOf(
                Transcript("t1", "inc-1", "e1", TranscriptType.VENDOR_CONVERSATION, "en", "Pay 35 rupees for water.", null, null, TranscriptionState.COMPLETED, 1000L)
            ),
            ocrExtractedMrp = 20.0,
            ocrProductName = "Different Drink"
        )
        assertTrue(analysis.contradictions.any { it.field == "printedMrp" })
        assertTrue(analysis.contradictions.any { it.field == "amountDemanded" })
        assertTrue(analysis.contradictions.any { it.field == "purchaseStatus" })
        assertTrue(analysis.contradictions.any { it.field == "productName" })
    }

    @Test
    fun `returns unable to verify price when unverified product lacks MRP`() = runTest {
        val analysis = engine.analyze(
            incident = baseIncident(productName = "Custom Paneer Wrap", mrp = null, demanded = 120.0, paid = 120.0),
            evidences = emptyList(),
            transcripts = emptyList()
        )
        assertEquals(AnalysisOutcome.UNABLE_TO_VERIFY_PRICE, analysis.outcome)
        assertEquals(PriceVerificationStatus.UNVERIFIED, analysis.verificationStatus)
    }

    @Test
    fun `remote AI failure or invalid response safely falls back to local deterministic analysis`() = runTest {
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(500).setBody("invalid-json"))
        server.start()
        try {
            val api = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(RailSakshiApiService::class.java)

            val useCase = RunEvidenceAnalysisUseCase(engine, api)
            val analysis = useCase(
                incident = baseIncident(mrp = 15.0, demanded = 30.0, paid = 30.0),
                evidences = emptyList(),
                transcripts = emptyList(),
                allowRemoteAi = true
            )
            assertEquals(AnalysisOutcome.POTENTIAL_OVERCHARGING, analysis.outcome)
            assertEquals(false, analysis.isAiEnriched)
        } finally {
            server.shutdown()
        }
    }
}
