package com.railsakshi.app.di

import android.content.Context
import androidx.room.Room
import com.railsakshi.app.BuildConfig
import com.railsakshi.app.core.speech.BackendSpeechTranscriptionService
import com.railsakshi.app.core.speech.SpeechTranscriptionService
import com.railsakshi.app.data.local.dao.AnalysisDao
import com.railsakshi.app.data.local.dao.EvidenceDao
import com.railsakshi.app.data.local.dao.IncidentDao
import com.railsakshi.app.data.local.dao.JourneyDao
import com.railsakshi.app.data.local.dao.PriceRecordDao
import com.railsakshi.app.data.local.dao.ReportDao
import com.railsakshi.app.data.local.dao.TranscriptDao
import com.railsakshi.app.data.local.database.RailSakshiDatabase
import com.railsakshi.app.data.remote.api.RailSakshiApiService
import com.railsakshi.app.data.repository.IncidentRepositoryImpl
import com.railsakshi.app.data.repository.JourneyRepositoryImpl
import com.railsakshi.app.data.repository.PriceCatalogRepositoryImpl
import com.railsakshi.app.domain.repository.IncidentRepository
import com.railsakshi.app.domain.repository.JourneyRepository
import com.railsakshi.app.domain.repository.PriceCatalogRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): RailSakshiDatabase {
        return Room.databaseBuilder(
            context,
            RailSakshiDatabase::class.java,
            RailSakshiDatabase.DATABASE_NAME
        )
            .addMigrations(RailSakshiDatabase.MIGRATION_1_2)
            .build()
    }

    @Provides fun provideJourneyDao(db: RailSakshiDatabase): JourneyDao = db.journeyDao()
    @Provides fun provideIncidentDao(db: RailSakshiDatabase): IncidentDao = db.incidentDao()
    @Provides fun provideEvidenceDao(db: RailSakshiDatabase): EvidenceDao = db.evidenceDao()
    @Provides fun provideTranscriptDao(db: RailSakshiDatabase): TranscriptDao = db.transcriptDao()
    @Provides fun provideAnalysisDao(db: RailSakshiDatabase): AnalysisDao = db.analysisDao()
    @Provides fun provideReportDao(db: RailSakshiDatabase): ReportDao = db.reportDao()
    @Provides fun providePriceRecordDao(db: RailSakshiDatabase): PriceRecordDao = db.priceRecordDao()
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            // Never log HTTP bodies so audio files and transcripts stay private.
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): RailSakshiApiService =
        retrofit.create(RailSakshiApiService::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryBindingsModule {

    @Binds
    @Singleton
    abstract fun bindJourneyRepository(impl: JourneyRepositoryImpl): JourneyRepository

    @Binds
    @Singleton
    abstract fun bindIncidentRepository(impl: IncidentRepositoryImpl): IncidentRepository

    @Binds
    @Singleton
    abstract fun bindPriceCatalogRepository(impl: PriceCatalogRepositoryImpl): PriceCatalogRepository

    @Binds
    @Singleton
    abstract fun bindSpeechTranscriptionService(
        impl: BackendSpeechTranscriptionService
    ): SpeechTranscriptionService
}
