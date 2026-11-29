package com.railsakshi.app.domain.repository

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
import kotlinx.coroutines.flow.Flow

interface JourneyRepository {
    fun observeJourneys(): Flow<List<Journey>>
    fun observeJourney(journeyId: String): Flow<Journey?>
    suspend fun getJourney(journeyId: String): Journey?
    suspend fun getMostRecentActiveJourney(): Journey?
    suspend fun saveJourney(journey: Journey)
    suspend fun updateJourneyStatus(journeyId: String, status: JourneyStatus)
    suspend fun syncPendingJourneys(): Int
}

interface IncidentRepository {
    fun observeAllIncidents(): Flow<List<Incident>>
    fun observeIncidentsForJourney(journeyId: String): Flow<List<Incident>>
    fun observeIncident(incidentId: String): Flow<Incident?>
    fun observeIncidentBundle(incidentId: String): Flow<IncidentBundle?>
    suspend fun getIncidentBundle(incidentId: String): IncidentBundle?
    suspend fun getLatestDraftIncident(): Incident?
    suspend fun createOrUpdateIncident(incident: Incident)
    suspend fun updateIncidentStatus(incidentId: String, status: IncidentStatus)
    suspend fun saveComplaintReference(incidentId: String, reference: String?)
    suspend fun saveEvidence(evidence: Evidence)
    suspend fun getEvidencesForIncident(incidentId: String): List<Evidence>
    suspend fun deleteEvidence(evidence: Evidence)
    suspend fun saveTranscript(transcript: Transcript)
    suspend fun updateCorrectedTranscript(transcriptId: String, correctedText: String?)
    suspend fun saveAnalysis(analysis: Analysis)
    suspend fun markAnalysisReviewed(incidentId: String)
    suspend fun saveReport(report: Report)
    suspend fun approveReport(incidentId: String, approved: Boolean)
    suspend fun cleanupExpiredDrafts(retentionDays: Int): Int
    suspend fun deleteIncident(incidentId: String)
    suspend fun syncPendingIncidents(): SyncBatchResult
}

data class SyncBatchResult(
    val syncedCount: Int,
    val failedCount: Int,
    val skippedReason: String? = null
)

interface PriceCatalogRepository {
    suspend fun ensureSeeded()
    suspend fun getAllRecords(): List<PriceRecord>
    suspend fun findMatchingTariff(productName: String?, packageSize: String?): PriceRecord?
}
