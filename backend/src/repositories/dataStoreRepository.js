import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { getSupabaseAdmin, isSupabaseConfigured } from '../config/supabase.js';
import { env } from '../config/env.js';

function resolveDataDir() {
  return path.resolve(env.dataDir || './data');
}

function resolveStoreFile() {
  return path.join(resolveDataDir(), 'store.json');
}

function resolveUploadsDir() {
  return path.join(resolveDataDir(), 'uploads');
}

function loadStoreFromDisk() {
  const storeFile = resolveStoreFile();
  try {
    if (fs.existsSync(storeFile)) {
      const raw = JSON.parse(fs.readFileSync(storeFile, 'utf8'));
      return {
        journeys: new Map(Object.entries(raw.journeys || {})),
        incidents: new Map(Object.entries(raw.incidents || {})),
        evidences: new Map(Object.entries(raw.evidences || {})),
        transcripts: new Map(Object.entries(raw.transcripts || {})),
        analyses: new Map(Object.entries(raw.analyses || {})),
        reports: new Map(Object.entries(raw.reports || {}))
      };
    }
  } catch {
    // Corrupted local store falls back cleanly without crashing server startup.
  }
  return {
    journeys: new Map(),
    incidents: new Map(),
    evidences: new Map(),
    transcripts: new Map(),
    analyses: new Map(),
    reports: new Map()
  };
}

const localStore = loadStoreFromDisk();

function persistStoreToDisk() {
  if (env.nodeEnv === 'test' && !process.env.DATA_DIR) {
    return;
  }
  const dir = resolveDataDir();
  fs.mkdirSync(dir, { recursive: true });
  const payload = {
    journeys: Object.fromEntries(localStore.journeys),
    incidents: Object.fromEntries(localStore.incidents),
    evidences: Object.fromEntries(localStore.evidences),
    transcripts: Object.fromEntries(localStore.transcripts),
    analyses: Object.fromEntries(localStore.analyses),
    reports: Object.fromEntries(localStore.reports)
  };
  const tmpFile = `${resolveStoreFile()}.tmp`;
  fs.writeFileSync(tmpFile, JSON.stringify(payload, null, 2), 'utf8');
  fs.renameSync(tmpFile, resolveStoreFile());
}

export function safePathSegment(raw, fallback = 'unknown') {
  return String(raw || fallback).replace(/[^A-Za-z0-9_-]/g, '_');
}

export async function upsertJourney(journey, userId = null) {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    localStore.journeys.set(journey.id, { ...journey, userId });
    persistStoreToDisk();
    return journey;
  }

  const row = {
    id: journey.id,
    user_id: userId,
    journey_type: journey.journeyType,
    identifier: journey.identifier,
    train_number: journey.trainNumber,
    train_name: journey.trainName,
    source: journey.source,
    destination: journey.destination,
    journey_date: journey.journeyDate,
    status: journey.status,
    is_verified: journey.isVerified,
    created_at: journey.createdAt,
    updated_at: journey.updatedAt
  };
  const { error } = await supabase.from('journeys').upsert(row, { onConflict: 'id' });
  if (error) throw new Error(error.message);
  return journey;
}

export async function listJourneys() {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    return [...localStore.journeys.values()].sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0));
  }
  const { data, error } = await supabase
    .from('journeys')
    .select('*')
    .order('updated_at', { ascending: false })
    .limit(50);
  if (error) throw new Error(error.message);
  return (data || []).map((d) => ({
    id: d.id,
    journeyType: d.journey_type,
    identifier: d.identifier,
    trainNumber: d.train_number,
    trainName: d.train_name,
    source: d.source,
    destination: d.destination,
    journeyDate: d.journey_date,
    status: d.status,
    isVerified: d.is_verified,
    createdAt: d.created_at,
    updatedAt: d.updated_at
  }));
}

export async function getJourneyById(id) {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    return localStore.journeys.get(id) || null;
  }
  const { data, error } = await supabase.from('journeys').select('*').eq('id', id).maybeSingle();
  if (error) throw new Error(error.message);
  if (!data) return null;
  return {
    id: data.id,
    journeyType: data.journey_type,
    identifier: data.identifier,
    trainNumber: data.train_number,
    trainName: data.train_name,
    source: data.source,
    destination: data.destination,
    journeyDate: data.journey_date,
    status: data.status,
    isVerified: data.is_verified,
    createdAt: data.created_at,
    updatedAt: data.updated_at
  };
}

export async function upsertIncident(incident, userId = null) {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    const existing = localStore.incidents.get(incident.id);
    const syncVersion = (existing?.syncVersion || 0) + 1;
    const saved = { ...incident, userId, syncVersion };
    localStore.incidents.set(incident.id, saved);
    persistStoreToDisk();
    return saved;
  }

  const row = {
    id: incident.id,
    journey_id: incident.journeyId,
    user_id: userId,
    product_name: incident.productName ?? null,
    brand: incident.brand ?? null,
    package_size: incident.packageSize ?? null,
    quantity: incident.quantity,
    printed_mrp: incident.printedMrp ?? null,
    amount_demanded: incident.amountDemanded ?? null,
    amount_paid: incident.amountPaid ?? null,
    purchase_completed: incident.purchaseCompleted,
    status: incident.status,
    complaint_reference: incident.complaintReference ?? null,
    created_at: incident.createdAt,
    updated_at: incident.updatedAt
  };
  const { data, error } = await supabase
    .from('incidents')
    .upsert(row, { onConflict: 'id' })
    .select('id, journey_id, status, sync_version')
    .single();
  if (error) throw new Error(error.message);
  return {
    id: data.id,
    journeyId: data.journey_id,
    status: data.status,
    syncVersion: data.sync_version
  };
}

export async function patchIncident(id, updates) {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    const existing = localStore.incidents.get(id);
    if (!existing) return null;
    const merged = {
      ...existing,
      ...updates,
      updatedAt: Date.now()
    };
    localStore.incidents.set(id, merged);
    persistStoreToDisk();
    return merged;
  }
  const existing = await getIncidentById(id);
  if (!existing) return null;
  const row = {
    updated_at: Date.now()
  };
  if ('productName' in updates) row.product_name = updates.productName;
  if ('brand' in updates) row.brand = updates.brand;
  if ('packageSize' in updates) row.package_size = updates.packageSize;
  if ('quantity' in updates) row.quantity = updates.quantity;
  if ('printedMrp' in updates) row.printed_mrp = updates.printedMrp;
  if ('amountDemanded' in updates) row.amount_demanded = updates.amountDemanded;
  if ('amountPaid' in updates) row.amount_paid = updates.amountPaid;
  if ('purchaseCompleted' in updates) row.purchase_completed = updates.purchaseCompleted;
  if ('status' in updates) row.status = updates.status;
  if ('complaintReference' in updates) row.complaint_reference = updates.complaintReference;

  const { error } = await supabase.from('incidents').update(row).eq('id', id);
  if (error) throw new Error(error.message);
  return { ...existing, ...updates, updatedAt: row.updated_at };
}

export async function listIncidents(journeyId = null) {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    let items = [...localStore.incidents.values()];
    if (journeyId) {
      items = items.filter((i) => i.journeyId === journeyId);
    }
    return items.sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
  }
  let query = supabase.from('incidents').select('*').order('created_at', { ascending: false }).limit(100);
  if (journeyId) query = query.eq('journey_id', journeyId);
  const { data, error } = await query;
  if (error) throw new Error(error.message);
  return (data || []).map((d) => ({
    id: d.id,
    journeyId: d.journey_id,
    productName: d.product_name,
    brand: d.brand,
    packageSize: d.package_size,
    quantity: d.quantity,
    printedMrp: d.printed_mrp !== null ? Number(d.printed_mrp) : null,
    amountDemanded: d.amount_demanded !== null ? Number(d.amount_demanded) : null,
    amountPaid: d.amount_paid !== null ? Number(d.amount_paid) : null,
    purchaseCompleted: d.purchase_completed,
    status: d.status,
    complaintReference: d.complaint_reference,
    createdAt: d.created_at,
    updatedAt: d.updated_at
  }));
}

export async function getIncidentById(id) {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    return localStore.incidents.get(id) || null;
  }
  const { data, error } = await supabase.from('incidents').select('*').eq('id', id).maybeSingle();
  if (error) throw new Error(error.message);
  if (!data) return null;
  return {
    id: data.id,
    journeyId: data.journey_id,
    productName: data.product_name,
    brand: data.brand,
    packageSize: data.package_size,
    quantity: data.quantity,
    printedMrp: data.printed_mrp !== null ? Number(data.printed_mrp) : null,
    amountDemanded: data.amount_demanded !== null ? Number(data.amount_demanded) : null,
    amountPaid: data.amount_paid !== null ? Number(data.amount_paid) : null,
    purchaseCompleted: data.purchase_completed,
    status: data.status,
    complaintReference: data.complaint_reference,
    syncVersion: data.sync_version,
    createdAt: data.created_at,
    updatedAt: data.updated_at
  };
}

export async function uploadPrivateAudio(userId, incidentId, evidenceId, fileBuffer, mimeType) {
  const supabase = getSupabaseAdmin();
  if (!supabase) return null;
  const ownerFolder = safePathSegment(userId, 'anonymous-device');
  const safeIncident = safePathSegment(incidentId, 'unknown');
  const safeEvidence = safePathSegment(evidenceId, 'unknown');
  const objectPath = `${ownerFolder}/${safeIncident}/${safeEvidence}.m4a`;
  const { error } = await supabase.storage
    .from(env.supabaseStorageBucket)
    .upload(objectPath, fileBuffer, { contentType: mimeType, upsert: true });
  if (error) {
    return null;
  }
  return objectPath;
}

export async function saveEvidenceWithMedia({
  id = crypto.randomUUID(),
  incidentId,
  evidenceType,
  mimeType,
  fileBuffer,
  originalName,
  ocrRawText = null,
  userId = null
}) {
  const safeIncident = safePathSegment(incidentId, 'unknown');
  const safeId = safePathSegment(id, crypto.randomUUID());
  const ext = (originalName && path.extname(originalName)) || (mimeType?.startsWith('image/') ? '.jpg' : '.webm');
  let localFileName = null;

  if (fileBuffer && fileBuffer.length > 0) {
    const supabase = getSupabaseAdmin();
    if (supabase) {
      const ownerFolder = safePathSegment(userId, 'anonymous-device');
      const objectPath = `${ownerFolder}/${safeIncident}/${safeId}${ext}`;
      await supabase.storage
        .from(env.supabaseStorageBucket)
        .upload(objectPath, fileBuffer, { contentType: mimeType, upsert: true });
      localFileName = objectPath;
    } else {
      const incidentUploadDir = path.join(resolveUploadsDir(), safeIncident);
      fs.mkdirSync(incidentUploadDir, { recursive: true });
      const fileName = `${safeId}${ext}`;
      fs.writeFileSync(path.join(incidentUploadDir, fileName), fileBuffer);
      localFileName = `${safeIncident}/${fileName}`;
    }
  }

  const record = {
    id,
    incidentId,
    evidenceType,
    mimeType: mimeType || 'application/octet-stream',
    fileSize: fileBuffer ? fileBuffer.length : 0,
    fileUrl: localFileName ? `/api/evidence/${id}/file` : null,
    localFilePath: localFileName,
    ocrRawText,
    createdAt: Date.now()
  };

  localStore.evidences.set(id, record);
  persistStoreToDisk();
  return record;
}

export function getEvidenceFileInfo(evidenceId) {
  const record = localStore.evidences.get(evidenceId);
  if (!record || !record.localFilePath) return null;
  const fullPath = path.resolve(resolveUploadsDir(), record.localFilePath);
  const uploadsRoot = resolveUploadsDir();
  if (!fullPath.startsWith(uploadsRoot) || !fs.existsSync(fullPath)) {
    return null;
  }
  return {
    fullPath,
    mimeType: record.mimeType
  };
}

export async function deleteEvidenceRecord(evidenceId) {
  const existing = localStore.evidences.get(evidenceId);
  if (!existing) return false;
  if (existing.localFilePath) {
    const fullPath = path.resolve(resolveUploadsDir(), existing.localFilePath);
    if (fullPath.startsWith(resolveUploadsDir()) && fs.existsSync(fullPath)) {
      fs.unlinkSync(fullPath);
    }
  }
  localStore.evidences.delete(evidenceId);
  for (const [tId, tr] of localStore.transcripts.entries()) {
    if (tr.evidenceId === evidenceId) {
      localStore.transcripts.delete(tId);
    }
  }
  persistStoreToDisk();
  return true;
}

export async function upsertTranscript(transcript) {
  const id = transcript.id || crypto.randomUUID();
  const existing = localStore.transcripts.get(id);
  const saved = {
    id,
    incidentId: transcript.incidentId,
    evidenceId: transcript.evidenceId ?? existing?.evidenceId ?? null,
    transcriptType: transcript.transcriptType,
    language: transcript.language || 'en',
    originalText: existing?.originalText || transcript.originalText || '',
    correctedText: transcript.correctedText ?? existing?.correctedText ?? null,
    uncertaintyNote: transcript.uncertaintyNote ?? existing?.uncertaintyNote ?? null,
    createdAt: existing?.createdAt || Date.now()
  };
  localStore.transcripts.set(id, saved);
  persistStoreToDisk();
  return saved;
}

export async function saveAnalysisResult(incidentId, analysis) {
  const record = {
    id: crypto.randomUUID(),
    incidentId,
    ...analysis,
    createdAt: Date.now()
  };
  localStore.analyses.set(incidentId, record);
  const inc = localStore.incidents.get(incidentId);
  if (inc && inc.status !== 'REPORT_APPROVED' && inc.status !== 'COMPLAINT_PREPARED') {
    localStore.incidents.set(incidentId, { ...inc, status: 'ANALYZED', updatedAt: Date.now() });
  }
  persistStoreToDisk();
  return record;
}

export async function upsertReport(report, userId = null) {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    localStore.reports.set(report.id, { ...report, userId });
    const inc = localStore.incidents.get(report.incidentId);
    if (inc && report.passengerApproved) {
      localStore.incidents.set(report.incidentId, {
        ...inc,
        status: 'REPORT_APPROVED',
        updatedAt: Date.now()
      });
    }
    persistStoreToDisk();
    return report;
  }
  const row = {
    id: report.id,
    incident_id: report.incidentId,
    user_id: userId,
    complaint_summary: report.complaintSummary,
    helpline_script: report.helplineScript,
    passenger_approved: report.passengerApproved,
    created_at: report.createdAt
  };
  const { data, error } = await supabase
    .from('reports')
    .upsert(row, { onConflict: 'id' })
    .select('id, incident_id, passenger_approved')
    .single();
  if (error) throw new Error(error.message);
  return {
    id: data.id,
    incidentId: data.incident_id,
    passengerApproved: data.passenger_approved
  };
}

export async function getReportById(id) {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    return localStore.reports.get(id) || null;
  }
  const { data, error } = await supabase.from('reports').select('*').eq('id', id).maybeSingle();
  if (error) throw new Error(error.message);
  if (!data) return null;
  return {
    id: data.id,
    incidentId: data.incident_id,
    passengerApproved: data.passenger_approved
  };
}

export async function getIncidentBundle(incidentId) {
  const incident = await getIncidentById(incidentId);
  if (!incident) return null;
  const journey = await getJourneyById(incident.journeyId);
  const evidences = [...localStore.evidences.values()].filter((e) => e.incidentId === incidentId);
  const transcripts = [...localStore.transcripts.values()].filter((t) => t.incidentId === incidentId);
  const analysis = localStore.analyses.get(incidentId) || null;
  const report = [...localStore.reports.values()]
    .filter((r) => r.incidentId === incidentId)
    .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0))[0] || null;

  return {
    journey,
    incident,
    evidences,
    transcripts,
    analysis,
    report
  };
}

export function storageMode() {
  return isSupabaseConfigured() ? 'supabase_postgres' : 'local_file_store';
}
