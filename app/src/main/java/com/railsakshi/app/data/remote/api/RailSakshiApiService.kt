package com.railsakshi.app.data.remote.api

import com.railsakshi.app.data.remote.dto.AnalyzeEvidenceRequestDto
import com.railsakshi.app.data.remote.dto.AnalyzeEvidenceResponseDto
import com.railsakshi.app.data.remote.dto.ApiResponse
import com.railsakshi.app.data.remote.dto.IncidentResponseDto
import com.railsakshi.app.data.remote.dto.IncidentSyncRequest
import com.railsakshi.app.data.remote.dto.JourneyResponseDto
import com.railsakshi.app.data.remote.dto.JourneySyncRequest
import com.railsakshi.app.data.remote.dto.OcrRequestDto
import com.railsakshi.app.data.remote.dto.OcrResponseDto
import com.railsakshi.app.data.remote.dto.ReportResponseDto
import com.railsakshi.app.data.remote.dto.ReportSyncRequestDto
import com.railsakshi.app.data.remote.dto.TranscriptionResponseDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface RailSakshiApiService {

    @POST("api/journeys")
    suspend fun syncJourney(@Body request: JourneySyncRequest): ApiResponse<JourneyResponseDto>

    @GET("api/journeys/{id}")
    suspend fun getJourney(@Path("id") id: String): ApiResponse<JourneyResponseDto>

    @POST("api/incidents")
    suspend fun syncIncident(@Body request: IncidentSyncRequest): ApiResponse<IncidentResponseDto>

    @GET("api/incidents/{id}")
    suspend fun getIncident(@Path("id") id: String): ApiResponse<IncidentResponseDto>

    @Multipart
    @POST("api/transcribe")
    suspend fun transcribeAudio(
        @Part audio: MultipartBody.Part,
        @Part("language") language: RequestBody,
        @Part("incidentId") incidentId: RequestBody,
        @Part("evidenceId") evidenceId: RequestBody,
        @Part("transcriptType") transcriptType: RequestBody
    ): ApiResponse<TranscriptionResponseDto>

    @POST("api/ocr")
    suspend fun extractOcr(@Body request: OcrRequestDto): ApiResponse<OcrResponseDto>

    @POST("api/analyze")
    suspend fun analyzeEvidence(@Body request: AnalyzeEvidenceRequestDto): ApiResponse<AnalyzeEvidenceResponseDto>

    @POST("api/reports")
    suspend fun syncReport(@Body request: ReportSyncRequestDto): ApiResponse<ReportResponseDto>

    @GET("api/reports/{id}")
    suspend fun getReport(@Path("id") id: String): ApiResponse<ReportResponseDto>
}
