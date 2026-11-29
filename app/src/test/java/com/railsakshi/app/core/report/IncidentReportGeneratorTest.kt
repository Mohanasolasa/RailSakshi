package com.railsakshi.app.core.report

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.railsakshi.app.core.storage.EvidenceStorageManager
import com.railsakshi.app.domain.model.Analysis
import com.railsakshi.app.domain.model.AnalysisOutcome
import com.railsakshi.app.domain.model.Evidence
import com.railsakshi.app.domain.model.EvidenceType
import com.railsakshi.app.domain.model.ExtractedEvidenceData
import com.railsakshi.app.domain.model.Incident
import com.railsakshi.app.domain.model.IncidentBundle
import com.railsakshi.app.domain.model.IncidentStatus
import com.railsakshi.app.domain.model.Journey
import com.railsakshi.app.domain.model.JourneyStatus
import com.railsakshi.app.domain.model.JourneyType
import com.railsakshi.app.domain.model.PriceVerificationStatus
import com.railsakshi.app.domain.model.SyncStatus
import com.railsakshi.app.domain.model.Transcript
import com.railsakshi.app.domain.model.TranscriptType
import com.railsakshi.app.domain.model.TranscriptionState
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowStatFs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IncidentReportGeneratorTest {

    @Test
    fun `generates structured summary, 139 helpline script, and valid PDF file`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ShadowStatFs.registerStats(context.filesDir, 100_000, 4096, 100_000)
        val storage = EvidenceStorageManager(context)
        val generator = IncidentReportGenerator(context, storage)

        val bundle = IncidentBundle(
            journey = Journey("j-1", JourneyType.PNR, "1123456789", "12951", "Rajdhani", "MMCT", "NDLS", "27-11-2026", JourneyStatus.ACTIVE, false, SyncStatus.LOCAL_ONLY, 1000L, 1000L),
            incident = Incident("inc-1", "j-1", "Rail Neer", "Rail Neer", "1L", 1, 15.0, 25.0, 25.0, true, IncidentStatus.ANALYZED, SyncStatus.LOCAL_ONLY, null, 1000L, 1000L),
            evidences = listOf(
                Evidence("ev-1", "inc-1", EvidenceType.VENDOR_AUDIO, "/tmp/vendor.m4a", null, "audio/mp4", 4096L, null, null, SyncStatus.LOCAL_ONLY, 1000L)
            ),
            transcripts = listOf(
                Transcript("tr-1", "inc-1", "ev-1", TranscriptType.VENDOR_CONVERSATION, "en", "Pay 25 rupees", null, null, TranscriptionState.COMPLETED, 1000L)
            ),
            analysis = Analysis(
                id = "an-1",
                incidentId = "inc-1",
                extractedData = ExtractedEvidenceData(productName = "Rail Neer", printedMrp = 15.0, amountDemanded = 25.0),
                contradictions = emptyList(),
                missingInformation = emptyList(),
                findingsSummary = "Potential overcharging observed.",
                outcome = AnalysisOutcome.POTENTIAL_OVERCHARGING,
                verificationStatus = PriceVerificationStatus.VERIFIED_MRP,
                applicableUnitPrice = 15.0,
                priceSource = "Printed MRP",
                priceEffectiveDate = "Printed",
                isAiEnriched = false,
                passengerReviewed = true,
                createdAt = 1000L
            ),
            report = null
        )

        val draft = generator.generateDraftReport(bundle, null)
        assertTrue(draft.complaintSummary.contains("1123456789"))
        assertTrue(draft.helplineScript.contains("139 HELPLINE"))

        val pdfResult = generator.exportPdfReport(bundle, draft.copy(passengerApproved = true))
        assertTrue(pdfResult.isSuccess)
        val file = pdfResult.getOrThrow()
        assertTrue(file.exists() && file.length() > 100L)
        val header = file.readBytes().take(5).toByteArray().decodeToString()
        assertTrue(header.startsWith("%PDF-"))
    }
}
