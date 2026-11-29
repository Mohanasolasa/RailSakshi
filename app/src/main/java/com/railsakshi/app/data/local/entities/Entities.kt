package com.railsakshi.app.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.railsakshi.app.domain.model.AnalysisOutcome
import com.railsakshi.app.domain.model.EvidenceType
import com.railsakshi.app.domain.model.IncidentStatus
import com.railsakshi.app.domain.model.JourneyStatus
import com.railsakshi.app.domain.model.JourneyType
import com.railsakshi.app.domain.model.PriceVerificationStatus
import com.railsakshi.app.domain.model.SyncStatus
import com.railsakshi.app.domain.model.TranscriptType
import com.railsakshi.app.domain.model.TranscriptionState

@Entity(
    tableName = "journeys",
    indices = [
        Index(value = ["identifier"]),
        Index(value = ["status"]),
        Index(value = ["updatedAt"])
    ]
)
data class JourneyEntity(
    @PrimaryKey val id: String,
    val journeyType: JourneyType,
    val identifier: String,
    val trainNumber: String,
    val trainName: String,
    val source: String,
    val destination: String,
    val journeyDate: String,
    val status: JourneyStatus,
    val isVerified: Boolean,
    val syncStatus: SyncStatus,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "incidents",
    foreignKeys = [
        ForeignKey(
            entity = JourneyEntity::class,
            parentColumns = ["id"],
            childColumns = ["journeyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["journeyId"]),
        Index(value = ["status"]),
        Index(value = ["syncStatus"]),
        Index(value = ["createdAt"])
    ]
)
data class IncidentEntity(
    @PrimaryKey val id: String,
    val journeyId: String,
    val productName: String?,
    val brand: String?,
    val packageSize: String?,
    val quantity: Int,
    val printedMrp: Double?,
    val amountDemanded: Double?,
    val amountPaid: Double?,
    val purchaseCompleted: Boolean,
    val status: IncidentStatus,
    val syncStatus: SyncStatus,
    val complaintReference: String?,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "evidences",
    foreignKeys = [
        ForeignKey(
            entity = IncidentEntity::class,
            parentColumns = ["id"],
            childColumns = ["incidentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["incidentId"]),
        Index(value = ["evidenceType"]),
        Index(value = ["syncStatus"])
    ]
)
data class EvidenceEntity(
    @PrimaryKey val id: String,
    val incidentId: String,
    val evidenceType: EvidenceType,
    val localFilePath: String,
    val remoteFilePath: String?,
    val mimeType: String,
    val fileSize: Long,
    val ocrRawText: String?,
    val ocrExtractedJson: String?,
    val syncStatus: SyncStatus,
    val createdAt: Long
)

@Entity(
    tableName = "transcripts",
    foreignKeys = [
        ForeignKey(
            entity = IncidentEntity::class,
            parentColumns = ["id"],
            childColumns = ["incidentId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = EvidenceEntity::class,
            parentColumns = ["id"],
            childColumns = ["evidenceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["incidentId"]),
        Index(value = ["evidenceId"], unique = true)
    ]
)
data class TranscriptEntity(
    @PrimaryKey val id: String,
    val incidentId: String,
    val evidenceId: String,
    val transcriptType: TranscriptType,
    val language: String,
    val originalText: String,
    val correctedText: String?,
    val uncertaintyNote: String?,
    val state: TranscriptionState,
    val createdAt: Long
)

@Entity(
    tableName = "analyses",
    foreignKeys = [
        ForeignKey(
            entity = IncidentEntity::class,
            parentColumns = ["id"],
            childColumns = ["incidentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["incidentId"], unique = true)
    ]
)
data class AnalysisEntity(
    @PrimaryKey val id: String,
    val incidentId: String,
    val extractedData: String,
    val contradictions: String,
    val missingInformation: String,
    val findings: String,
    val outcome: AnalysisOutcome,
    val verificationStatus: PriceVerificationStatus,
    val applicableUnitPrice: Double?,
    val priceSource: String?,
    val priceEffectiveDate: String?,
    val isAiEnriched: Boolean,
    val passengerReviewed: Boolean,
    val createdAt: Long
)

@Entity(
    tableName = "reports",
    foreignKeys = [
        ForeignKey(
            entity = IncidentEntity::class,
            parentColumns = ["id"],
            childColumns = ["incidentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["incidentId"], unique = true)
    ]
)
data class ReportEntity(
    @PrimaryKey val id: String,
    val incidentId: String,
    val localFilePath: String?,
    val remoteFilePath: String?,
    val complaintSummary: String,
    val helplineScript: String,
    val passengerApproved: Boolean,
    val createdAt: Long
)

@Entity(
    tableName = "price_records",
    indices = [
        Index(value = ["normalizedKey"], unique = true)
    ]
)
data class PriceRecordEntity(
    @PrimaryKey val id: String,
    val productName: String,
    val normalizedKey: String,
    val category: String,
    val unitDescription: String,
    val applicablePrice: Double,
    val source: String,
    val sourceUrl: String,
    val effectiveDate: String,
    val applicability: String,
    val verificationStatus: PriceVerificationStatus
)
