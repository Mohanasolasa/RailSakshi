import { ok, fail } from '../utils/apiResponse.js';
import {
  analyzeEvidenceRequestSchema,
  incidentPatchSchema,
  incidentSyncSchema,
  journeySyncSchema,
  ocrRequestSchema,
  reportSyncSchema,
  transcriptUpsertSchema
} from '../validators/schemas.js';
import {
  deleteEvidenceRecord,
  getEvidenceFileInfo,
  getIncidentBundle,
  getIncidentById,
  getJourneyById,
  getReportById,
  listIncidents,
  listJourneys,
  patchIncident,
  saveAnalysisResult,
  saveEvidenceWithMedia,
  uploadPrivateAudio,
  upsertIncident,
  upsertJourney,
  upsertReport,
  upsertTranscript
} from '../repositories/dataStoreRepository.js';
import { transcribeAudioBuffer } from '../integrations/speechService.js';
import { extractOcrFromBase64 } from '../integrations/ocrService.js';
import { analyzeEvidenceBundle } from '../services/evidenceIntelligenceService.js';

export async function createOrSyncJourney(req, res, next) {
  try {
    const parsed = journeySyncSchema.safeParse(req.body);
    if (!parsed.success) {
      return fail(res, 400, 'VALIDATION_ERROR', parsed.error.issues[0]?.message || 'Invalid journey payload.');
    }
    const saved = await upsertJourney(parsed.data, req.user?.id || null);
    return ok(res, saved, 201);
  } catch (err) {
    return next(err);
  }
}

export async function fetchJourneys(_req, res, next) {
  try {
    const items = await listJourneys();
    return ok(res, items);
  } catch (err) {
    return next(err);
  }
}

export async function fetchJourney(req, res, next) {
  try {
    const journey = await getJourneyById(req.params.id);
    if (!journey) return fail(res, 404, 'NOT_FOUND', 'Journey not found.');
    return ok(res, journey);
  } catch (err) {
    return next(err);
  }
}

export async function createOrSyncIncident(req, res, next) {
  try {
    const parsed = incidentSyncSchema.safeParse(req.body);
    if (!parsed.success) {
      return fail(res, 400, 'VALIDATION_ERROR', parsed.error.issues[0]?.message || 'Invalid incident payload.');
    }
    const saved = await upsertIncident(parsed.data, req.user?.id || null);
    return ok(res, saved, 201);
  } catch (err) {
    return next(err);
  }
}

export async function updateIncident(req, res, next) {
  try {
    const parsed = incidentPatchSchema.safeParse(req.body);
    if (!parsed.success) {
      return fail(res, 400, 'VALIDATION_ERROR', parsed.error.issues[0]?.message || 'Invalid update payload.');
    }
    const updated = await patchIncident(req.params.id, parsed.data);
    if (!updated) return fail(res, 404, 'NOT_FOUND', 'Incident not found.');
    return ok(res, updated);
  } catch (err) {
    return next(err);
  }
}

export async function fetchIncidents(req, res, next) {
  try {
    const journeyId = req.query.journeyId ? String(req.query.journeyId) : null;
    const items = await listIncidents(journeyId);
    return ok(res, items);
  } catch (err) {
    return next(err);
  }
}

export async function fetchIncident(req, res, next) {
  try {
    const incident = await getIncidentById(req.params.id);
    if (!incident) return fail(res, 404, 'NOT_FOUND', 'Incident not found.');
    return ok(res, incident);
  } catch (err) {
    return next(err);
  }
}

export async function fetchIncidentBundle(req, res, next) {
  try {
    const bundle = await getIncidentBundle(req.params.id);
    if (!bundle) return fail(res, 404, 'NOT_FOUND', 'Incident not found.');
    return ok(res, bundle);
  } catch (err) {
    return next(err);
  }
}

export async function uploadEvidence(req, res, next) {
  try {
    const incidentId = String(req.body.incidentId || '');
    const evidenceType = String(req.body.evidenceType || '');
    const allowedTypes = new Set([
      'VENDOR_AUDIO',
      'PASSENGER_AUDIO',
      'PRODUCT_IMAGE',
      'RECEIPT_IMAGE',
      'TICKET_IMAGE'
    ]);

    if (!incidentId || !allowedTypes.has(evidenceType)) {
      return fail(res, 400, 'VALIDATION_ERROR', 'Valid incidentId and evidenceType are required.');
    }

    const saved = await saveEvidenceWithMedia({
      id: req.body.id ? String(req.body.id) : undefined,
      incidentId,
      evidenceType,
      mimeType: req.file?.mimetype || String(req.body.mimeType || 'application/octet-stream'),
      fileBuffer: req.file?.buffer || null,
      originalName: req.file?.originalname || null,
      ocrRawText: req.body.ocrRawText ? String(req.body.ocrRawText) : null,
      userId: req.user?.id || null
    });

    return ok(res, saved, 201);
  } catch (err) {
    return next(err);
  }
}

export async function streamEvidenceFile(req, res, next) {
  try {
    const info = getEvidenceFileInfo(req.params.id);
    if (!info) return fail(res, 404, 'NOT_FOUND', 'Evidence file not found.');
    res.setHeader('Content-Type', info.mimeType);
    return res.sendFile(info.fullPath);
  } catch (err) {
    return next(err);
  }
}

export async function removeEvidence(req, res, next) {
  try {
    const deleted = await deleteEvidenceRecord(req.params.id);
    if (!deleted) return fail(res, 404, 'NOT_FOUND', 'Evidence not found.');
    return ok(res, { deleted: true });
  } catch (err) {
    return next(err);
  }
}

export async function saveTranscript(req, res, next) {
  try {
    const parsed = transcriptUpsertSchema.safeParse(req.body);
    if (!parsed.success) {
      return fail(res, 400, 'VALIDATION_ERROR', parsed.error.issues[0]?.message || 'Invalid transcript payload.');
    }
    const saved = await upsertTranscript(parsed.data);
    return ok(res, saved, 201);
  } catch (err) {
    return next(err);
  }
}

export async function transcribeAudio(req, res, next) {
  try {
    if (!req.file || !req.file.buffer?.length) {
      return fail(res, 400, 'MISSING_AUDIO', 'Audio file upload is required.');
    }
    const language = (req.body.language || 'en').toString();
    const incidentId = (req.body.incidentId || 'unknown').toString();
    const evidenceId = (req.body.evidenceId || 'unknown').toString();

    await uploadPrivateAudio(
      req.user?.id || null,
      incidentId,
      evidenceId,
      req.file.buffer,
      req.file.mimetype
    );

    const result = await transcribeAudioBuffer({
      buffer: req.file.buffer,
      originalName: req.file.originalname,
      mimeType: req.file.mimetype,
      language
    });

    if (!result.configured) {
      return fail(res, 503, 'STT_UNCONFIGURED', result.uncertaintyNote);
    }

    return ok(res, {
      transcript: result.transcript,
      detectedLanguage: result.detectedLanguage,
      uncertaintyNote: result.uncertaintyNote,
      provider: result.provider
    });
  } catch (err) {
    return next(err);
  }
}

export async function runOcr(req, res, next) {
  try {
    const parsed = ocrRequestSchema.safeParse(req.body);
    if (!parsed.success) {
      return fail(res, 400, 'VALIDATION_ERROR', parsed.error.issues[0]?.message || 'Invalid OCR request.');
    }
    const ocrResult = await extractOcrFromBase64(parsed.data);
    if (!ocrResult.configured) {
      return fail(res, 503, 'OCR_UNCONFIGURED', 'Server OCR requires GEMINI_API_KEY; use on-device ML Kit OCR or manual entry.');
    }
    return ok(res, ocrResult);
  } catch (err) {
    return next(err);
  }
}

export async function analyzeEvidence(req, res, next) {
  try {
    const parsed = analyzeEvidenceRequestSchema.safeParse(req.body);
    if (!parsed.success) {
      return fail(res, 400, 'VALIDATION_ERROR', parsed.error.issues[0]?.message || 'Invalid analysis payload.');
    }
    const analysis = await analyzeEvidenceBundle(parsed.data);
    await saveAnalysisResult(parsed.data.incidentId, analysis);
    return ok(res, analysis);
  } catch (err) {
    return next(err);
  }
}

export async function createOrSyncReport(req, res, next) {
  try {
    const parsed = reportSyncSchema.safeParse(req.body);
    if (!parsed.success) {
      return fail(res, 400, 'VALIDATION_ERROR', parsed.error.issues[0]?.message || 'Invalid report payload.');
    }
    const saved = await upsertReport(parsed.data, req.user?.id || null);
    return ok(res, saved, 201);
  } catch (err) {
    return next(err);
  }
}

export async function fetchReport(req, res, next) {
  try {
    const report = await getReportById(req.params.id);
    if (!report) return fail(res, 404, 'NOT_FOUND', 'Report not found.');
    return ok(res, report);
  } catch (err) {
    return next(err);
  }
}
