package com.railsakshi.app.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.railsakshi.app.data.local.dao.AnalysisDao
import com.railsakshi.app.data.local.dao.EvidenceDao
import com.railsakshi.app.data.local.dao.IncidentDao
import com.railsakshi.app.data.local.dao.JourneyDao
import com.railsakshi.app.data.local.dao.PriceRecordDao
import com.railsakshi.app.data.local.dao.ReportDao
import com.railsakshi.app.data.local.dao.TranscriptDao
import com.railsakshi.app.data.local.entities.AnalysisEntity
import com.railsakshi.app.data.local.entities.EvidenceEntity
import com.railsakshi.app.data.local.entities.IncidentEntity
import com.railsakshi.app.data.local.entities.JourneyEntity
import com.railsakshi.app.data.local.entities.PriceRecordEntity
import com.railsakshi.app.data.local.entities.ReportEntity
import com.railsakshi.app.data.local.entities.TranscriptEntity

@Database(
    entities = [
        JourneyEntity::class,
        IncidentEntity::class,
        EvidenceEntity::class,
        TranscriptEntity::class,
        AnalysisEntity::class,
        ReportEntity::class,
        PriceRecordEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class RailSakshiDatabase : RoomDatabase() {
    abstract fun journeyDao(): JourneyDao
    abstract fun incidentDao(): IncidentDao
    abstract fun evidenceDao(): EvidenceDao
    abstract fun transcriptDao(): TranscriptDao
    abstract fun analysisDao(): AnalysisDao
    abstract fun reportDao(): ReportDao
    abstract fun priceRecordDao(): PriceRecordDao

    companion object {
        const val DATABASE_NAME = "railsakshi.db"

        // Placeholder migration template demonstrating explicit migration discipline.
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Schema version 1 baseline; future schema changes must preserve local evidence.
            }
        }
    }
}
