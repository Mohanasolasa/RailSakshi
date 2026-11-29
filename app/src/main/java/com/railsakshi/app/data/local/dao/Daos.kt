package com.railsakshi.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.railsakshi.app.data.local.entities.AnalysisEntity
import com.railsakshi.app.data.local.entities.EvidenceEntity
import com.railsakshi.app.data.local.entities.IncidentEntity
import com.railsakshi.app.data.local.entities.JourneyEntity
import com.railsakshi.app.data.local.entities.PriceRecordEntity
import com.railsakshi.app.data.local.entities.ReportEntity
import com.railsakshi.app.data.local.entities.TranscriptEntity
import com.railsakshi.app.domain.model.IncidentStatus
import com.railsakshi.app.domain.model.JourneyStatus
import com.railsakshi.app.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface JourneyDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(journey: JourneyEntity)

    @Query("SELECT * FROM journeys ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<JourneyEntity>>

    @Query("SELECT * FROM journeys WHERE id = :id")
    fun observeById(id: String): Flow<JourneyEntity?>

    @Query("SELECT * FROM journeys WHERE id = :id")
    suspend fun getById(id: String): JourneyEntity?

    @Query("SELECT * FROM journeys WHERE status IN ('ACTIVE', 'ARRIVAL_PENDING') ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getMostRecentActive(): JourneyEntity?

    @Query("UPDATE journeys SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: JourneyStatus, updatedAt: Long)

    @Query("UPDATE journeys SET syncStatus = :syncStatus, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, syncStatus: SyncStatus, updatedAt: Long)

    @Query("SELECT * FROM journeys WHERE syncStatus IN ('LOCAL_ONLY', 'PENDING_SYNC', 'SYNC_FAILED')")
    suspend fun getPendingSync(): List<JourneyEntity>

    @Query("DELETE FROM journeys WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface IncidentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(incident: IncidentEntity)

    @Update
    suspend fun update(incident: IncidentEntity)

    @Query("SELECT * FROM incidents ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<IncidentEntity>>

    @Query("SELECT * FROM incidents WHERE journeyId = :journeyId ORDER BY createdAt DESC")
    fun observeByJourney(journeyId: String): Flow<List<IncidentEntity>>

    @Query("SELECT * FROM incidents WHERE id = :id")
    fun observeById(id: String): Flow<IncidentEntity?>

    @Query("SELECT * FROM incidents WHERE id = :id")
    suspend fun getById(id: String): IncidentEntity?

    @Query("SELECT * FROM incidents WHERE status IN ('DRAFT', 'RECORDING_VENDOR', 'RECORDING_PASSENGER') ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestDraft(): IncidentEntity?

    @Query("UPDATE incidents SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: IncidentStatus, updatedAt: Long)

    @Query("UPDATE incidents SET syncStatus = :syncStatus, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, syncStatus: SyncStatus, updatedAt: Long)

    @Query("UPDATE incidents SET complaintReference = :reference, status = 'COMPLAINT_PREPARED', updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateComplaintReference(id: String, reference: String?, updatedAt: Long)

    @Query("SELECT * FROM incidents WHERE syncStatus IN ('LOCAL_ONLY', 'PENDING_SYNC', 'SYNC_FAILED')")
    suspend fun getPendingSync(): List<IncidentEntity>

    @Query("DELETE FROM incidents WHERE updatedAt < :olderThanMillis AND status != 'COMPLAINT_PREPARED'")
    suspend fun deleteOldDrafts(olderThanMillis: Long): Int

    @Query("DELETE FROM incidents WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface EvidenceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(evidence: EvidenceEntity)

    @Query("SELECT * FROM evidences WHERE incidentId = :incidentId ORDER BY createdAt ASC")
    fun observeByIncident(incidentId: String): Flow<List<EvidenceEntity>>

    @Query("SELECT * FROM evidences WHERE incidentId = :incidentId ORDER BY createdAt ASC")
    suspend fun getByIncident(incidentId: String): List<EvidenceEntity>

    @Query("SELECT * FROM evidences WHERE id = :id")
    suspend fun getById(id: String): EvidenceEntity?

    @Query("UPDATE evidences SET syncStatus = :syncStatus, remoteFilePath = COALESCE(:remotePath, remoteFilePath) WHERE id = :id")
    suspend fun updateSyncState(id: String, syncStatus: SyncStatus, remotePath: String?)

    @Query("SELECT * FROM evidences WHERE syncStatus IN ('LOCAL_ONLY', 'PENDING_SYNC', 'SYNC_FAILED')")
    suspend fun getPendingSync(): List<EvidenceEntity>

    @Query("DELETE FROM evidences WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface TranscriptDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transcript: TranscriptEntity)

    @Query("SELECT * FROM transcripts WHERE incidentId = :incidentId ORDER BY createdAt ASC")
    fun observeByIncident(incidentId: String): Flow<List<TranscriptEntity>>

    @Query("SELECT * FROM transcripts WHERE incidentId = :incidentId ORDER BY createdAt ASC")
    suspend fun getByIncident(incidentId: String): List<TranscriptEntity>

    @Query("SELECT * FROM transcripts WHERE evidenceId = :evidenceId LIMIT 1")
    suspend fun getByEvidenceId(evidenceId: String): TranscriptEntity?

    @Query("UPDATE transcripts SET correctedText = :correctedText WHERE id = :id")
    suspend fun updateCorrectedText(id: String, correctedText: String?)
}

@Dao
interface AnalysisDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(analysis: AnalysisEntity)

    @Query("SELECT * FROM analyses WHERE incidentId = :incidentId LIMIT 1")
    fun observeByIncident(incidentId: String): Flow<AnalysisEntity?>

    @Query("SELECT * FROM analyses WHERE incidentId = :incidentId LIMIT 1")
    suspend fun getByIncident(incidentId: String): AnalysisEntity?

    @Query("UPDATE analyses SET passengerReviewed = :reviewed WHERE incidentId = :incidentId")
    suspend fun markPassengerReviewed(incidentId: String, reviewed: Boolean)
}

@Dao
interface ReportDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(report: ReportEntity)

    @Query("SELECT * FROM reports WHERE incidentId = :incidentId LIMIT 1")
    fun observeByIncident(incidentId: String): Flow<ReportEntity?>

    @Query("SELECT * FROM reports WHERE incidentId = :incidentId LIMIT 1")
    suspend fun getByIncident(incidentId: String): ReportEntity?

    @Query("UPDATE reports SET passengerApproved = :approved WHERE incidentId = :incidentId")
    suspend fun updateApproval(incidentId: String, approved: Boolean)
}

@Dao
interface PriceRecordDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<PriceRecordEntity>)

    @Query("SELECT * FROM price_records ORDER BY productName ASC")
    suspend fun getAll(): List<PriceRecordEntity>

    @Query("SELECT * FROM price_records WHERE normalizedKey = :key LIMIT 1")
    suspend fun findByKey(key: String): PriceRecordEntity?

    @Query("SELECT COUNT(*) FROM price_records")
    suspend fun count(): Int
}
