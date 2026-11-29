package com.railsakshi.app.data.repository

import com.railsakshi.app.core.storage.EvidenceStorageManager
import com.railsakshi.app.data.local.dao.AnalysisDao
import com.railsakshi.app.data.local.dao.EvidenceDao
import com.railsakshi.app.data.local.dao.IncidentDao
import com.railsakshi.app.data.local.dao.JourneyDao
import com.railsakshi.app.data.local.dao.PriceRecordDao
import com.railsakshi.app.data.local.dao.ReportDao
import com.railsakshi.app.data.local.dao.TranscriptDao
import com.railsakshi.app.data.local.database.PriceCatalogSeed
import com.railsakshi.app.data.remote.api.RailSakshiApiService
import com.railsakshi.app.data.remote.dto.IncidentSyncRequest
import com.railsakshi.app.data.remote.dto.JourneySyncRequest
import com.railsakshi.app.data.remote.dto.ReportSyncRequestDto
import com.railsakshi.app.domain.model.Analysis
import com.railsakshi.app.domain.model.Evidence
import com.railsakshi.app.domain.model.Incident
import com.railsakshi.app.domain.model.IncidentBundle
import com.railsakshi.app.domain.model.IncidentStatus
import com.railsakshi.app.domain.model.Journey
import com.railsakshi.app.domain.model.JourneyStatus
import com.railsakshi.app.domain.model.PriceRecord
import com.railsakshi.app.domain.model.Report
import com.railsakshi.app.domain.model.SyncStatus
import com.railsakshi.app.domain.model.Transcript
import com.railsakshi.app.domain.repository.IncidentRepository
import com.railsakshi.app.domain.repository.JourneyRepository
import com.railsakshi.app.domain.repository.PriceCatalogRepository
import com.railsakshi.app.domain.repository.SyncBatchResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JourneyRepositoryImpl @Inject constructor(
    private val journeyDao: JourneyDao,
    private val apiService: RailSakshiApiService
) : JourneyRepository {

    override fun observeJourneys(): Flow<List<Journey>> =
        journeyDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeJourney(journeyId: String): Flow<Journey?> =
        journeyDao.observeById(journeyId).map { it?.toDomain() }

    override suspend fun getJourney(journeyId: String): Journey? =
        journeyDao.getById(journeyId)?.toDomain()

    override suspend fun getMostRecentActiveJourney(): Journey? =
        journeyDao.getMostRecentActive()?.toDomain()

    override suspend fun saveJourney(journey: Journey) {
        journeyDao.upsert(journey.toEntity())
    }

    override suspend fun updateJourneyStatus(journeyId: String, status: JourneyStatus) {
        journeyDao.updateStatus(journeyId, status, System.currentTimeMillis())
    }

    override suspend fun syncPendingJourneys(): Int {
        val pending = journeyDao.getPendingSync()
        var synced = 0
        for (entity in pending) {
            journeyDao.updateSyncStatus(entity.id, SyncStatus.UPLOADING, System.currentTimeMillis())
            val result = runCatching {
                apiService.syncJourney(
                    JourneySyncRequest(
                        id = entity.id,
                        journeyType = entity.journeyType.name,
                        identifier = entity.identifier,
                        trainNumber = entity.trainNumber,
                        trainName = entity.trainName,
                        source = entity.source,
                        destination = entity.destination,
                        journeyDate = entity.journeyDate,
                        status = entity.status.name,
                        isVerified = entity.isVerified,
                        createdAt = entity.createdAt,
                        updatedAt = entity.updatedAt
                    )
                )
            }
            if (result.isSuccess && result.getOrNull()?.success == true) {
                journeyDao.updateSyncStatus(entity.id, SyncStatus.SYNCED, System.currentTimeMillis())
                synced++
            } else {
                journeyDao.updateSyncStatus(entity.id, SyncStatus.SYNC_FAILED, System.currentTimeMillis())
            }
        }
        return synced
    }
}

@Singleton
class IncidentRepositoryImpl @Inject constructor(
    private val journeyDao: JourneyDao,
    private val incidentDao: IncidentDao,
    private val evidenceDao: EvidenceDao,
    private val transcriptDao: TranscriptDao,
    private val analysisDao: AnalysisDao,
    private val reportDao: ReportDao,
    private val storageManager: EvidenceStorageManager,
    private val apiService: RailSakshiApiService
) : IncidentRepository {

    override fun observeAllIncidents(): Flow<List<Incident>> =
        incidentDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeIncidentsForJourney(journeyId: String): Flow<List<Incident>> =
        incidentDao.observeByJourney(journeyId).map { list -> list.map { it.toDomain() } }

    override fun observeIncident(incidentId: String): Flow<Incident?> =
        incidentDao.observeById(incidentId).map { it?.toDomain() }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observeIncidentBundle(incidentId: String): Flow<IncidentBundle?> {
        return incidentDao.observeById(incidentId).flatMapLatest { incidentEntity ->
            if (incidentEntity == null) {
                flowOf(null)
            } else {
                combine(
                    journeyDao.observeById(incidentEntity.journeyId),
                    evidenceDao.observeByIncident(incidentId),
                    transcriptDao.observeByIncident(incidentId),
                    analysisDao.observeByIncident(incidentId),
                    reportDao.observeByIncident(incidentId)
                ) { journeyEntity, evidenceList, transcriptList, analysisEntity, reportEntity ->
                    journeyEntity?.let { journey ->
                        IncidentBundle(
                            journey = journey.toDomain(),
                            incident = incidentEntity.toDomain(),
                            evidences = evidenceList.map { it.toDomain() },
                            transcripts = transcriptList.map { it.toDomain() },
                            analysis = analysisEntity?.toDomain(),
                            report = reportEntity?.toDomain()
                        )
                    }
                }
            }
        }
    }

    override suspend fun getIncidentBundle(incidentId: String): IncidentBundle? {
        val incident = incidentDao.getById(incidentId)?.toDomain() ?: return null
        val journey = journeyDao.getById(incident.journeyId)?.toDomain() ?: return null
        val evidences = evidenceDao.getByIncident(incidentId).map { it.toDomain() }
        val transcripts = transcriptDao.getByIncident(incidentId).map { it.toDomain() }
        val analysis = analysisDao.getByIncident(incidentId)?.toDomain()
        val report = reportDao.getByIncident(incidentId)?.toDomain()
        return IncidentBundle(journey, incident, evidences, transcripts, analysis, report)
    }

    override suspend fun getLatestDraftIncident(): Incident? =
        incidentDao.getLatestDraft()?.toDomain()

    override suspend fun createOrUpdateIncident(incident: Incident) {
        incidentDao.upsert(incident.toEntity())
    }

    override suspend fun updateIncidentStatus(incidentId: String, status: IncidentStatus) {
        incidentDao.updateStatus(incidentId, status, System.currentTimeMillis())
    }

    override suspend fun saveComplaintReference(incidentId: String, reference: String?) {
        incidentDao.updateComplaintReference(incidentId, reference, System.currentTimeMillis())
    }

    override suspend fun saveEvidence(evidence: Evidence) {
        evidenceDao.upsert(evidence.toEntity())
    }

    override suspend fun getEvidencesForIncident(incidentId: String): List<Evidence> =
        evidenceDao.getByIncident(incidentId).map { it.toDomain() }

    override suspend fun deleteEvidence(evidence: Evidence) {
        evidenceDao.deleteById(evidence.id)
        storageManager.deleteFileSafely(evidence.localFilePath)
    }

    override suspend fun saveTranscript(transcript: Transcript) {
        transcriptDao.upsert(transcript.toEntity())
    }

    override suspend fun updateCorrectedTranscript(transcriptId: String, correctedText: String?) {
        transcriptDao.updateCorrectedText(transcriptId, correctedText)
    }

    override suspend fun saveAnalysis(analysis: Analysis) {
        analysisDao.upsert(analysis.toEntity())
    }

    override suspend fun markAnalysisReviewed(incidentId: String) {
        analysisDao.markPassengerReviewed(incidentId, true)
    }

    override suspend fun saveReport(report: Report) {
        reportDao.upsert(report.toEntity())
    }

    override suspend fun approveReport(incidentId: String, approved: Boolean) {
        reportDao.updateApproval(incidentId, approved)
        if (approved) {
            incidentDao.updateStatus(incidentId, IncidentStatus.REPORT_APPROVED, System.currentTimeMillis())
        }
    }

    override suspend fun cleanupExpiredDrafts(retentionDays: Int): Int {
        val cutoff = System.currentTimeMillis() - (retentionDays.toLong() * 24L * 60L * 60L * 1000L)
        return incidentDao.deleteOldDrafts(cutoff)
    }

    override suspend fun deleteIncident(incidentId: String) {
        val evidences = evidenceDao.getByIncident(incidentId)
        val report = reportDao.getByIncident(incidentId)
        incidentDao.deleteById(incidentId)
        evidences.forEach { storageManager.deleteFileSafely(it.localFilePath) }
        storageManager.deleteFileSafely(report?.localFilePath)
    }

    override suspend fun syncPendingIncidents(): SyncBatchResult {
        val pendingIncidents = incidentDao.getPendingSync()
        var synced = 0
        var failed = 0

        for (incident in pendingIncidents) {
            // Prevent duplicate upload if already uploading or synced
            if (incident.syncStatus == SyncStatus.UPLOADING || incident.syncStatus == SyncStatus.SYNCED) {
                continue
            }
            incidentDao.updateSyncStatus(incident.id, SyncStatus.UPLOADING, System.currentTimeMillis())

            val result = runCatching {
                val response = apiService.syncIncident(
                    IncidentSyncRequest(
                        id = incident.id,
                        journeyId = incident.journeyId,
                        productName = incident.productName,
                        brand = incident.brand,
                        packageSize = incident.packageSize,
                        quantity = incident.quantity,
                        printedMrp = incident.printedMrp,
                        amountDemanded = incident.amountDemanded,
                        amountPaid = incident.amountPaid,
                        purchaseCompleted = incident.purchaseCompleted,
                        status = incident.status.name,
                        complaintReference = incident.complaintReference,
                        createdAt = incident.createdAt,
                        updatedAt = incident.updatedAt
                    )
                )
                if (response.success) {
                    val report = reportDao.getByIncident(incident.id)
                    if (report != null) {
                        apiService.syncReport(
                            ReportSyncRequestDto(
                                id = report.id,
                                incidentId = report.incidentId,
                                complaintSummary = report.complaintSummary,
                                helplineScript = report.helplineScript,
                                passengerApproved = report.passengerApproved,
                                createdAt = report.createdAt
                            )
                        )
                    }
                    true
                } else {
                    false
                }
            }

            if (result.getOrDefault(false)) {
                incidentDao.updateSyncStatus(incident.id, SyncStatus.SYNCED, System.currentTimeMillis())
                synced++
            } else {
                incidentDao.updateSyncStatus(incident.id, SyncStatus.SYNC_FAILED, System.currentTimeMillis())
                failed++
            }
        }
        return SyncBatchResult(syncedCount = synced, failedCount = failed)
    }
}

@Singleton
class PriceCatalogRepositoryImpl @Inject constructor(
    private val priceRecordDao: PriceRecordDao
) : PriceCatalogRepository {

    override suspend fun ensureSeeded() {
        if (priceRecordDao.count() == 0) {
            priceRecordDao.upsertAll(PriceCatalogSeed.defaultRecords())
        }
    }

    override suspend fun getAllRecords(): List<PriceRecord> {
        ensureSeeded()
        return priceRecordDao.getAll().map { it.toDomain() }
    }

    override suspend fun findMatchingTariff(productName: String?, packageSize: String?): PriceRecord? {
        if (productName.isNullOrBlank()) return null
        ensureSeeded()
        val query = "${productName.lowercase()} ${packageSize.orEmpty().lowercase()}".trim()

        val keyMatch = when {
            query.contains("rail neer") && (query.contains("500") || query.contains("half")) -> "rail_neer_500ml"
            query.contains("rail neer") || (query.contains("water") && query.contains("1")) -> "rail_neer_1l"
            query.contains("tea") || query.contains("chai") -> "standard_tea"
            query.contains("coffee") -> "standard_coffee"
            query.contains("janta") -> "janta_meal"
            query.contains("biryani") -> "veg_biryani"
            query.contains("breakfast") -> "veg_breakfast"
            query.contains("chicken") && query.contains("meal") -> "chicken_meal_train"
            query.contains("egg") && query.contains("meal") -> "egg_meal_train"
            query.contains("veg") && (query.contains("meal") || query.contains("thali")) -> "veg_meal_train"
            else -> null
        } ?: return null

        return priceRecordDao.findByKey(keyMatch)?.toDomain()
    }
}
