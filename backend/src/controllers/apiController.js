import { ok, fail } from '../utils/apiResponse.js';
import {
  analyzeEvidenceRequestSchema,
  incidentSyncSchema,
  journeySyncSchema,
  ocrRequestSchema,
  reportSyncSchema
} from '../validators/schemas.js';
import {
  getIncidentById,
  getJourneyById,
  getReportById,
  uploadPrivateAudio,
  upsertIncident,
  upsertJourney,
  upsertReport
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

export async function fetchIncident(req, res, next) {
  try {
    const incident = await getIncidentById(req.params.id);
    if (!incident) return fail(res, 404, 'NOT_FOUND', 'Incident not found.');
    return ok(res, incident);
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
      return fail(res, 503, 'OCR_UNCONFIGURED', 'Server OCR requires GEMINI_API_KEY; use on-device ML Kit OCR.');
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
