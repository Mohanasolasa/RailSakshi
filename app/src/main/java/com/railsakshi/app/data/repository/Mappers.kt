package com.railsakshi.app.data.repository

import com.railsakshi.app.data.local.entities.AnalysisEntity
import com.railsakshi.app.data.local.entities.EvidenceEntity
import com.railsakshi.app.data.local.entities.IncidentEntity
import com.railsakshi.app.data.local.entities.JourneyEntity
import com.railsakshi.app.data.local.entities.PriceRecordEntity
import com.railsakshi.app.data.local.entities.ReportEntity
import com.railsakshi.app.data.local.entities.TranscriptEntity
import com.railsakshi.app.domain.model.Analysis
import com.railsakshi.app.domain.model.Evidence
import com.railsakshi.app.domain.model.EvidenceContradiction
import com.railsakshi.app.domain.model.ExtractedEvidenceData
import com.railsakshi.app.domain.model.Incident
import com.railsakshi.app.domain.model.Journey
import com.railsakshi.app.domain.model.PriceRecord
import com.railsakshi.app.domain.model.Report
import com.railsakshi.app.domain.model.Transcript
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object EntityJson {
    val codec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
}

fun JourneyEntity.toDomain(): Journey = Journey(
    id = id,
    journeyType = journeyType,
    identifier = identifier,
    trainNumber = trainNumber,
    trainName = trainName,
    source = source,
    destination = destination,
    journeyDate = journeyDate,
    status = status,
    isVerified = isVerified,
    syncStatus = syncStatus,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Journey.toEntity(): JourneyEntity = JourneyEntity(
    id = id,
    journeyType = journeyType,
    identifier = identifier,
    trainNumber = trainNumber,
    trainName = trainName,
    source = source,
    destination = destination,
    journeyDate = journeyDate,
    status = status,
    isVerified = isVerified,
    syncStatus = syncStatus,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun IncidentEntity.toDomain(): Incident = Incident(
    id = id,
    journeyId = journeyId,
    productName = productName,
    brand = brand,
    packageSize = packageSize,
    quantity = quantity,
    printedMrp = printedMrp,
    amountDemanded = amountDemanded,
    amountPaid = amountPaid,
    purchaseCompleted = purchaseCompleted,
    status = status,
    syncStatus = syncStatus,
    complaintReference = complaintReference,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Incident.toEntity(): IncidentEntity = IncidentEntity(
    id = id,
    journeyId = journeyId,
    productName = productName,
    brand = brand,
    packageSize = packageSize,
    quantity = quantity,
    printedMrp = printedMrp,
    amountDemanded = amountDemanded,
    amountPaid = amountPaid,
    purchaseCompleted = purchaseCompleted,
    status = status,
    syncStatus = syncStatus,
    complaintReference = complaintReference,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun EvidenceEntity.toDomain(): Evidence = Evidence(
    id = id,
    incidentId = incidentId,
    evidenceType = evidenceType,
    localFilePath = localFilePath,
    remoteFilePath = remoteFilePath,
    mimeType = mimeType,
    fileSize = fileSize,
    ocrRawText = ocrRawText,
    ocrExtractedJson = ocrExtractedJson,
    syncStatus = syncStatus,
    createdAt = createdAt
)

fun Evidence.toEntity(): EvidenceEntity = EvidenceEntity(
    id = id,
    incidentId = incidentId,
    evidenceType = evidenceType,
    localFilePath = localFilePath,
    remoteFilePath = remoteFilePath,
    mimeType = mimeType,
    fileSize = fileSize,
    ocrRawText = ocrRawText,
    ocrExtractedJson = ocrExtractedJson,
    syncStatus = syncStatus,
    createdAt = createdAt
)

fun TranscriptEntity.toDomain(): Transcript = Transcript(
    id = id,
    incidentId = incidentId,
    evidenceId = evidenceId,
    transcriptType = transcriptType,
    language = language,
    originalText = originalText,
    correctedText = correctedText,
    uncertaintyNote = uncertaintyNote,
    state = state,
    createdAt = createdAt
)

fun Transcript.toEntity(): TranscriptEntity = TranscriptEntity(
    id = id,
    incidentId = incidentId,
    evidenceId = evidenceId,
    transcriptType = transcriptType,
    language = language,
    originalText = originalText,
    correctedText = correctedText,
    uncertaintyNote = uncertaintyNote,
    state = state,
    createdAt = createdAt
)

fun AnalysisEntity.toDomain(): Analysis {
    val parsedExtracted = runCatching {
        EntityJson.codec.decodeFromString<ExtractedEvidenceData>(extractedData)
    }.getOrElse { ExtractedEvidenceData() }
    val parsedContradictions = runCatching {
        EntityJson.codec.decodeFromString<List<EvidenceContradiction>>(contradictions)
    }.getOrElse { emptyList() }
    val parsedMissing = runCatching {
        EntityJson.codec.decodeFromString<List<String>>(missingInformation)
    }.getOrElse { emptyList() }

    return Analysis(
        id = id,
        incidentId = incidentId,
        extractedData = parsedExtracted,
        contradictions = parsedContradictions,
        missingInformation = parsedMissing,
        findingsSummary = findings,
        outcome = outcome,
        verificationStatus = verificationStatus,
        applicableUnitPrice = applicableUnitPrice,
        priceSource = priceSource,
        priceEffectiveDate = priceEffectiveDate,
        isAiEnriched = isAiEnriched,
        passengerReviewed = passengerReviewed,
        createdAt = createdAt
    )
}

fun Analysis.toEntity(): AnalysisEntity = AnalysisEntity(
    id = id,
    incidentId = incidentId,
    extractedData = EntityJson.codec.encodeToString(extractedData),
    contradictions = EntityJson.codec.encodeToString(contradictions),
    missingInformation = EntityJson.codec.encodeToString(missingInformation),
    findings = findingsSummary,
    outcome = outcome,
    verificationStatus = verificationStatus,
    applicableUnitPrice = applicableUnitPrice,
    priceSource = priceSource,
    priceEffectiveDate = priceEffectiveDate,
    isAiEnriched = isAiEnriched,
    passengerReviewed = passengerReviewed,
    createdAt = createdAt
)

fun ReportEntity.toDomain(): Report = Report(
    id = id,
    incidentId = incidentId,
    localFilePath = localFilePath,
    remoteFilePath = remoteFilePath,
    complaintSummary = complaintSummary,
    helplineScript = helplineScript,
    passengerApproved = passengerApproved,
    createdAt = createdAt
)

fun Report.toEntity(): ReportEntity = ReportEntity(
    id = id,
    incidentId = incidentId,
    localFilePath = localFilePath,
    remoteFilePath = remoteFilePath,
    complaintSummary = complaintSummary,
    helplineScript = helplineScript,
    passengerApproved = passengerApproved,
    createdAt = createdAt
)

fun PriceRecordEntity.toDomain(): PriceRecord = PriceRecord(
    id = id,
    productName = productName,
    normalizedKey = normalizedKey,
    category = category,
    unitDescription = unitDescription,
    applicablePrice = applicablePrice,
    source = source,
    sourceUrl = sourceUrl,
    effectiveDate = effectiveDate,
    applicability = applicability,
    verificationStatus = verificationStatus
)
