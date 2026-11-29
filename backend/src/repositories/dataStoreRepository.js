import { getSupabaseAdmin, isSupabaseConfigured } from '../config/supabase.js';
import { env } from '../config/env.js';

// In-memory store used only when Supabase credentials are not configured in local dev/testing.
const memoryStore = {
  journeys: new Map(),
  incidents: new Map(),
  reports: new Map()
};

export async function upsertJourney(journey, userId = null) {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    memoryStore.journeys.set(journey.id, { ...journey, userId });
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

export async function getJourneyById(id) {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    return memoryStore.journeys.get(id) || null;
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
    isVerified: data.is_verified
  };
}

export async function upsertIncident(incident, userId = null) {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    const existing = memoryStore.incidents.get(incident.id);
    const syncVersion = (existing?.syncVersion || 0) + 1;
    const saved = { ...incident, userId, syncVersion };
    memoryStore.incidents.set(incident.id, saved);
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

export async function getIncidentById(id) {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    return memoryStore.incidents.get(id) || null;
  }
  const { data, error } = await supabase.from('incidents').select('*').eq('id', id).maybeSingle();
  if (error) throw new Error(error.message);
  if (!data) return null;
  return {
    id: data.id,
    journeyId: data.journey_id,
    status: data.status,
    syncVersion: data.sync_version
  };
}

function safePathSegment(raw, fallback = 'unknown') {
  return String(raw || fallback).replace(/[^A-Za-z0-9_-]/g, '_');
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

export async function upsertReport(report, userId = null) {
  const supabase = getSupabaseAdmin();
  if (!supabase) {
    memoryStore.reports.set(report.id, { ...report, userId });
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
    return memoryStore.reports.get(id) || null;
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

export function storageMode() {
  return isSupabaseConfigured() ? 'supabase_postgres' : 'memory_dev_fallback';
}
