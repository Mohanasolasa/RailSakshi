package com.railsakshi.app.data.local.database

import androidx.room.TypeConverter
import com.railsakshi.app.domain.model.AnalysisOutcome
import com.railsakshi.app.domain.model.EvidenceType
import com.railsakshi.app.domain.model.IncidentStatus
import com.railsakshi.app.domain.model.JourneyStatus
import com.railsakshi.app.domain.model.JourneyType
import com.railsakshi.app.domain.model.PriceVerificationStatus
import com.railsakshi.app.domain.model.SyncStatus
import com.railsakshi.app.domain.model.TranscriptType
import com.railsakshi.app.domain.model.TranscriptionState

class Converters {
    @TypeConverter fun fromJourneyType(value: JourneyType): String = value.name
    @TypeConverter fun toJourneyType(value: String): JourneyType = JourneyType.valueOf(value)

    @TypeConverter fun fromJourneyStatus(value: JourneyStatus): String = value.name
    @TypeConverter fun toJourneyStatus(value: String): JourneyStatus = JourneyStatus.valueOf(value)

    @TypeConverter fun fromIncidentStatus(value: IncidentStatus): String = value.name
    @TypeConverter fun toIncidentStatus(value: String): IncidentStatus = IncidentStatus.valueOf(value)

    @TypeConverter fun fromSyncStatus(value: SyncStatus): String = value.name
    @TypeConverter fun toSyncStatus(value: String): SyncStatus = SyncStatus.valueOf(value)

    @TypeConverter fun fromEvidenceType(value: EvidenceType): String = value.name
    @TypeConverter fun toEvidenceType(value: String): EvidenceType = EvidenceType.valueOf(value)

    @TypeConverter fun fromTranscriptType(value: TranscriptType): String = value.name
    @TypeConverter fun toTranscriptType(value: String): TranscriptType = TranscriptType.valueOf(value)

    @TypeConverter fun fromTranscriptionState(value: TranscriptionState): String = value.name
    @TypeConverter fun toTranscriptionState(value: String): TranscriptionState = TranscriptionState.valueOf(value)

    @TypeConverter fun fromAnalysisOutcome(value: AnalysisOutcome): String = value.name
    @TypeConverter fun toAnalysisOutcome(value: String): AnalysisOutcome = AnalysisOutcome.valueOf(value)

    @TypeConverter fun fromPriceVerificationStatus(value: PriceVerificationStatus): String = value.name
    @TypeConverter fun toPriceVerificationStatus(value: String): PriceVerificationStatus = PriceVerificationStatus.valueOf(value)
}
