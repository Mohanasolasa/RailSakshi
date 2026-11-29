/**
 * Browser-side local fallback mirror (localStorage) preserving journeys, incidents,
 * transcripts, and draft edits when the backend API is temporarily unreachable.
 */
const STORAGE_KEY = 'railsakshi_web_store_v1';

function readStore() {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return { journeys: [], incidents: {}, bundles: {} };
    return JSON.parse(raw);
  } catch {
    return { journeys: [], incidents: {}, bundles: {} };
  }
}

function writeStore(next) {
  try {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
  } catch {
    // Ignore storage quota errors gracefully
  }
}

export const localMirror = {
  saveJourney(journey) {
    const store = readStore();
    store.journeys = [journey, ...store.journeys.filter((j) => j.id !== journey.id)];
    writeStore(store);
  },
  getJourneys() {
    return readStore().journeys || [];
  },
  saveBundle(incidentId, bundle) {
    const store = readStore();
    store.bundles[incidentId] = bundle;
    if (bundle.incident) {
      store.incidents[incidentId] = bundle.incident;
    }
    writeStore(store);
  },
  getBundle(incidentId) {
    return readStore().bundles[incidentId] || null;
  },
  getIncidents() {
    return Object.values(readStore().incidents || {}).sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
  }
};
