package com.railsakshi.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.railsakshi.app.core.storage.EvidenceStorageManager
import com.railsakshi.app.data.local.database.RailSakshiDatabase
import com.railsakshi.app.data.remote.api.RailSakshiApiService
import com.railsakshi.app.data.repository.IncidentRepositoryImpl
import com.railsakshi.app.data.repository.JourneyRepositoryImpl
import com.railsakshi.app.domain.model.Evidence
import com.railsakshi.app.domain.model.EvidenceType
import com.railsakshi.app.domain.model.Incident
import com.railsakshi.app.domain.model.IncidentStatus
import com.railsakshi.app.domain.model.Journey
import com.railsakshi.app.domain.model.JourneyStatus
import com.railsakshi.app.domain.model.JourneyType
import com.railsakshi.app.domain.model.SyncStatus
import com.railsakshi.app.domain.model.Transcript
import com.railsakshi.app.domain.model.TranscriptType
import com.railsakshi.app.domain.model.TranscriptionState
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowStatFs
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomAndRepositoryIntegrationTest {

    private lateinit var db: RailSakshiDatabase
    private lateinit var storageManager: EvidenceStorageManager
    private lateinit var server: MockWebServer
    private lateinit var apiService: RailSakshiApiService
    private lateinit var journeyRepo: JourneyRepositoryImpl
    private lateinit var incidentRepo: IncidentRepositoryImpl

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ShadowStatFs.registerStats(context.filesDir, 100_000, 4096, 100_000)
        db = Room.inMemoryDatabaseBuilder(context, RailSakshiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        storageManager = EvidenceStorageManager(context)
        server = MockWebServer()
        server.start()
        apiService = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(RailSakshiApiService::class.java)

        journeyRepo = JourneyRepositoryImpl(db.journeyDao(), apiService)
        incidentRepo = IncidentRepositoryImpl(
            db.journeyDao(),
            db.incidentDao(),
            db.evidenceDao(),
            db.transcriptDao(),
            db.analysisDao(),
            db.reportDao(),
            storageManager,
            apiService
        )
    }

    @After
    fun teardown() {
        db.close()
        server.shutdown()
    }

    @Test
    fun `persists journey, incident, separate audio evidence and preserves original transcript`() = runTest {
        val jId = UUID.randomUUID().toString()
        val iId = UUID.randomUUID().toString()
        val vendorEvId = UUID.randomUUID().toString()
        val passengerEvId = UUID.randomUUID().toString()

        journeyRepo.saveJourney(
            Journey(jId, JourneyType.PNR, "1123456789", "12951", "Rajdhani", "MMCT", "NDLS", "27-11-2026", JourneyStatus.ACTIVE, false, SyncStatus.PENDING_SYNC, 1000L, 1000L)
        )
        incidentRepo.createOrUpdateIncident(
            Incident(iId, jId, "Rail Neer", "Rail Neer", "1L", 1, 15.0, 25.0, 25.0, true, IncidentStatus.DRAFT, SyncStatus.PENDING_SYNC, null, 1000L, 1000L)
        )

        val vendorFile = storageManager.createAudioFile(iId, "vendor").apply { writeText("vendor-audio-bytes") }
        val passengerFile = storageManager.createAudioFile(iId, "passenger").apply { writeText("passenger-audio-bytes") }

        incidentRepo.saveEvidence(Evidence(vendorEvId, iId, EvidenceType.VENDOR_AUDIO, vendorFile.absolutePath, null, "audio/mp4", vendorFile.length(), null, null, SyncStatus.PENDING_SYNC, 1000L))
        incidentRepo.saveEvidence(Evidence(passengerEvId, iId, EvidenceType.PASSENGER_AUDIO, passengerFile.absolutePath, null, "audio/mp4", passengerFile.length(), null, null, SyncStatus.PENDING_SYNC, 1001L))

        val tId = UUID.randomUUID().toString()
        incidentRepo.saveTranscript(
            Transcript(tId, iId, vendorEvId, TranscriptType.VENDOR_CONVERSATION, "hi", "Original raw transcript", null, null, TranscriptionState.COMPLETED, 1002L)
        )
        incidentRepo.updateCorrectedTranscript(tId, "Passenger corrected transcript")

        val bundle = incidentRepo.getIncidentBundle(iId)
        assertNotNull(bundle)
        assertEquals(2, bundle!!.evidences.size)
        assertEquals("Original raw transcript", bundle.transcripts.first().originalText)
        assertEquals("Passenger corrected transcript", bundle.transcripts.first().correctedText)
        assertNotNull(incidentRepo.getLatestDraftIncident())
    }

    @Test
    fun `sync prevents duplicate uploads and preserves evidence across network failures`() = runTest {
        val jId = UUID.randomUUID().toString()
        val iId = UUID.randomUUID().toString()

        journeyRepo.saveJourney(
            Journey(jId, JourneyType.UTS, "123456789", "", "", "", "", "27-11-2026", JourneyStatus.ACTIVE, false, SyncStatus.PENDING_SYNC, 1000L, 1000L)
        )
        incidentRepo.createOrUpdateIncident(
            Incident(iId, jId, "Standard Tea", null, "150ml", 1, null, 20.0, 20.0, true, IncidentStatus.EVIDENCE_COLLECTED, SyncStatus.PENDING_SYNC, null, 1000L, 1000L)
        )

        // Simulate initial network failure (HTTP 500)
        server.enqueue(MockResponse().setResponseCode(500))
        val firstAttempt = incidentRepo.syncPendingIncidents()
        assertEquals(0, firstAttempt.syncedCount)
        assertEquals(1, firstAttempt.failedCount)
        val afterFail = incidentRepo.getIncidentBundle(iId)
        assertEquals(SyncStatus.SYNC_FAILED, afterFail?.incident?.syncStatus)

        // Restore connectivity and succeed
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"success":true,"data":{"id":"$iId","journeyId":"$jId","status":"EVIDENCE_COLLECTED","syncVersion":1}}"""))
        val secondAttempt = incidentRepo.syncPendingIncidents()
        assertEquals(1, secondAttempt.syncedCount)
        assertEquals(0, secondAttempt.failedCount)

        // Re-running sync does NOT send duplicate upload
        val thirdAttempt = incidentRepo.syncPendingIncidents()
        assertEquals(0, thirdAttempt.syncedCount)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `deleting incident removes record and app-private evidence files`() = runTest {
        val jId = UUID.randomUUID().toString()
        val iId = UUID.randomUUID().toString()
        journeyRepo.saveJourney(
            Journey(jId, JourneyType.MANUAL, "REF9999", "", "", "", "", "", JourneyStatus.ACTIVE, false, SyncStatus.LOCAL_ONLY, 1000L, 1000L)
        )
        incidentRepo.createOrUpdateIncident(
            Incident(iId, jId, "Water", null, null, 1, 15.0, 20.0, 20.0, true, IncidentStatus.DRAFT, SyncStatus.LOCAL_ONLY, null, 1000L, 1000L)
        )
        val file = storageManager.createAudioFile(iId, "vendor").apply { writeText("audio") }
        incidentRepo.saveEvidence(Evidence(UUID.randomUUID().toString(), iId, EvidenceType.VENDOR_AUDIO, file.absolutePath, null, "audio/mp4", 5L, null, null, SyncStatus.LOCAL_ONLY, 1000L))

        incidentRepo.deleteIncident(iId)
        assertNull(incidentRepo.getIncidentBundle(iId))
        assertTrue(!file.exists())
    }

    @Test
    fun `rejects new audio file creation when storage is insufficient`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ShadowStatFs.registerStats(context.filesDir, 100, 4096, 1) // ~4 KB free
        var threwIo = false
        try {
            storageManager.createAudioFile("inc-low-space", "vendor")
        } catch (_: java.io.IOException) {
            threwIo = true
        }
        assertTrue(threwIo)
    }

    @Test
    fun `persisted incident recovers intact across database close and reopen`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "rs_restart.db"
        context.getDatabasePath(dbName).parentFile?.mkdirs()
        val jId = UUID.randomUUID().toString()
        val iId = UUID.randomUUID().toString()

        val firstDb = Room.databaseBuilder(context, RailSakshiDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val firstRepo = IncidentRepositoryImpl(
            firstDb.journeyDao(), firstDb.incidentDao(), firstDb.evidenceDao(),
            firstDb.transcriptDao(), firstDb.analysisDao(), firstDb.reportDao(),
            storageManager, apiService
        )
        firstDb.journeyDao().upsert(
            Journey(jId, JourneyType.PNR, "1123456789", "12951", "Rajdhani", "MMCT", "NDLS", "27-11-2026", JourneyStatus.ACTIVE, false, SyncStatus.PENDING_SYNC, 1000L, 1000L).let {
                com.railsakshi.app.data.local.entities.JourneyEntity(
                    it.id, it.journeyType, it.identifier, it.trainNumber, it.trainName,
                    it.source, it.destination, it.journeyDate, it.status, it.isVerified,
                    it.syncStatus, it.createdAt, it.updatedAt
                )
            }
        )
        firstRepo.createOrUpdateIncident(
            Incident(iId, jId, "Standard Tea", null, "150ml", 2, null, 40.0, 40.0, true, IncidentStatus.EVIDENCE_COLLECTED, SyncStatus.PENDING_SYNC, null, 2000L, 2000L)
        )
        firstDb.close()

        val reopenedDb = Room.databaseBuilder(context, RailSakshiDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val reopenedRepo = IncidentRepositoryImpl(
            reopenedDb.journeyDao(), reopenedDb.incidentDao(), reopenedDb.evidenceDao(),
            reopenedDb.transcriptDao(), reopenedDb.analysisDao(), reopenedDb.reportDao(),
            storageManager, apiService
        )
        val recovered = reopenedRepo.getIncidentBundle(iId)
        assertNotNull(recovered)
        assertEquals("Standard Tea", recovered?.incident?.productName)
        assertEquals(40.0, recovered?.incident?.amountDemanded ?: 0.0, 0.01)
        reopenedDb.close()
        context.deleteDatabase(dbName)
    }
}
