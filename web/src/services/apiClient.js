const API_BASE = import.meta.env.VITE_API_BASE_URL || '';

async function requestJson(path, options = {}) {
  const response = await fetch(`${API_BASE}${path}`, options);
  const payload = await response.json().catch(() => null);
  if (!response.ok || (payload && payload.success === false)) {
    const errMsg = payload?.error?.message || `HTTP ${response.status}`;
    const err = new Error(errMsg);
    err.code = payload?.error?.code || `HTTP_${response.status}`;
    err.status = response.status;
    throw err;
  }
  return payload?.data ?? payload;
}

export const apiClient = {
  getHealth: () => requestJson('/health'),
  listJourneys: () => requestJson('/api/journeys'),
  createJourney: (journey) =>
    requestJson('/api/journeys', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(journey)
    }),
  listIncidents: (journeyId) =>
    requestJson(journeyId ? `/api/incidents?journeyId=${encodeURIComponent(journeyId)}` : '/api/incidents'),
  createIncident: (incident) =>
    requestJson('/api/incidents', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(incident)
    }),
  updateIncident: (id, patch) =>
    requestJson(`/api/incidents/${encodeURIComponent(id)}`, {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(patch)
    }),
  getIncidentBundle: (id) => requestJson(`/api/incidents/${encodeURIComponent(id)}/bundle`),
  uploadEvidence: ({ incidentId, evidenceType, file, mimeType, ocrRawText }) => {
    const form = new FormData();
    form.append('incidentId', incidentId);
    form.append('evidenceType', evidenceType);
    if (mimeType) form.append('mimeType', mimeType);
    if (ocrRawText) form.append('ocrRawText', ocrRawText);
    if (file) form.append('file', file);
    return requestJson('/api/evidence', {
      method: 'POST',
      body: form
    });
  },
  deleteEvidence: (evidenceId) =>
    requestJson(`/api/evidence/${encodeURIComponent(evidenceId)}`, {
      method: 'DELETE'
    }),
  saveTranscript: (payload) =>
    requestJson('/api/transcripts', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    }),
  transcribeAudio: ({ file, language, incidentId, evidenceId, transcriptType }) => {
    const form = new FormData();
    form.append('audio', file);
    form.append('language', language || 'en');
    form.append('incidentId', incidentId);
    form.append('evidenceId', evidenceId || '');
    form.append('transcriptType', transcriptType || 'VENDOR_CONVERSATION');
    return requestJson('/api/transcribe', {
      method: 'POST',
      body: form
    });
  },
  runOcr: ({ imageBase64, evidenceType }) =>
    requestJson('/api/ocr', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ imageBase64, evidenceType })
    }),
  analyzeEvidence: (payload) =>
    requestJson('/api/analyze', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    }),
  saveReport: (report) =>
    requestJson('/api/reports', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(report)
    })
};
