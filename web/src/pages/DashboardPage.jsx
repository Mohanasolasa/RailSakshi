import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AlertCircle, ArrowRight, FileText, PlusCircle, Train } from 'lucide-react';
import { apiClient } from '../services/apiClient';
import { localMirror } from '../utils/localFallbackStore';

export function DashboardPage({ health, backendReachable }) {
  const navigate = useNavigate();
  const [journeys, setJourneys] = useState([]);
  const [incidents, setIncidents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let cancelled = false;
    async function load() {
      setLoading(true);
      setError('');
      try {
        const [jList, iList] = await Promise.all([apiClient.listJourneys(), apiClient.listIncidents()]);
        if (!cancelled) {
          setJourneys(jList || []);
          setIncidents(iList || []);
        }
      } catch (err) {
        if (!cancelled) {
          setJourneys(localMirror.getJourneys());
          setIncidents(localMirror.getIncidents());
          setError(`Backend unavailable (${err.message}). Showing locally preserved browser records.`);
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    }
    load();
    return () => {
      cancelled = true;
    };
  }, []);

  const activeJourney = journeys.find((j) => j.status === 'ACTIVE') || journeys[0] || null;

  async function handleStartIncident() {
    if (!activeJourney) {
      navigate('/journey/new');
      return;
    }
    const now = Date.now();
    const incident = {
      id: crypto.randomUUID(),
      journeyId: activeJourney.id,
      productName: null,
      brand: null,
      packageSize: null,
      quantity: 1,
      printedMrp: null,
      amountDemanded: null,
      amountPaid: null,
      purchaseCompleted: true,
      status: 'DRAFT',
      complaintReference: null,
      createdAt: now,
      updatedAt: now
    };
    try {
      await apiClient.createIncident(incident);
    } catch {
      // Preserve locally if backend is unreachable
    }
    localMirror.saveBundle(incident.id, {
      journey: activeJourney,
      incident,
      evidences: [],
      transcripts: [],
      analysis: null,
      report: null
    });
    navigate(`/incidents/${incident.id}/vendor-recording`);
  }

  function incidentRoute(inc) {
    switch (inc.status) {
      case 'REPORT_APPROVED':
      case 'COMPLAINT_PREPARED':
        return `/incidents/${inc.id}/report`;
      case 'ANALYZED':
        return `/incidents/${inc.id}/analysis`;
      case 'EVIDENCE_COLLECTED':
        return `/incidents/${inc.id}/product-evidence`;
      case 'RECORDING_PASSENGER':
        return `/incidents/${inc.id}/passenger-statement`;
      default:
        return `/incidents/${inc.id}/vendor-recording`;
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Passenger Evidence Dashboard</h1>
          <p className="page-subtitle">
            Document railway catering overcharging incidents safely with separated audio, photos, and price checks.
          </p>
        </div>
        <div className="btn-row">
          <Link to="/journey/new" className="btn btn-secondary">
            <Train size={17} />
            Register Journey
          </Link>
          <button
            type="button"
            className="btn btn-primary"
            onClick={handleStartIncident}
            disabled={!activeJourney}
          >
            <PlusCircle size={17} />
            Report Incident
          </button>
        </div>
      </div>

      {error && (
        <div className="notice notice-amber" role="status">
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      {health && !health.sttConfigured && !health.llmConfigured && (
        <div className="notice notice-blue">
          <span>
            Running in offline-ready local mode ({health.storageMode}). External STT and AI keys are not configured, so manual transcription and deterministic price analysis remain fully available.
          </span>
        </div>
      )}

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">
            <Train size={18} />
            Active Journey
          </h2>
          {activeJourney && (
            <span className={`badge ${activeJourney.isVerified ? 'badge-green' : 'badge-amber'}`}>
              {activeJourney.isVerified ? 'VERIFIED' : 'UNVERIFIED MANUAL ENTRY'}
            </span>
          )}
        </div>

        {loading ? (
          <p>Loading journey details...</p>
        ) : activeJourney ? (
          <div className="grid-2">
            <div>
              <div style={{ fontSize: '1.1rem', fontWeight: 700 }} className="tabular">
                {activeJourney.journeyType} {activeJourney.identifier}
              </div>
              <div style={{ color: 'var(--rs-ink-secondary)', marginTop: 4 }}>
                Train {activeJourney.trainNumber || 'Not specified'} {activeJourney.trainName}
              </div>
            </div>
            <div>
              <div>
                Route: <strong>{activeJourney.source || '-'}</strong> to <strong>{activeJourney.destination || '-'}</strong>
              </div>
              <div style={{ color: 'var(--rs-ink-secondary)', marginTop: 4 }} className="tabular">
                Date: {activeJourney.journeyDate || 'Not specified'} | Status: {activeJourney.status}
              </div>
            </div>
          </div>
        ) : (
          <div className="card-subtle" style={{ marginBottom: 0 }}>
            <p style={{ marginTop: 0 }}>
              No active journey registered yet. Register your PNR, UTS, or train reference to start documenting an incident.
            </p>
            <Link to="/journey/new" className="btn btn-primary">
              Register First Journey
            </Link>
          </div>
        )}
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">
            <FileText size={18} />
            Incident History ({incidents.length})
          </h2>
          <span className="badge badge-neutral">{backendReachable ? 'Synced Store' : 'Browser Cache'}</span>
        </div>

        {incidents.length === 0 ? (
          <p style={{ color: 'var(--rs-ink-secondary)', marginBottom: 0 }}>
            No incidents documented yet. Register a journey and select Report Incident when needed.
          </p>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {incidents.map((inc) => (
              <div
                key={inc.id}
                className="card-subtle"
                style={{ marginBottom: 0, display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}
              >
                <div>
                  <div style={{ fontWeight: 600 }}>
                    {inc.productName || `Draft Incident ${inc.id.slice(0, 8)}`}
                  </div>
                  <div style={{ fontSize: '0.85rem', color: 'var(--rs-ink-secondary)' }} className="tabular">
                    Demanded: {inc.amountDemanded != null ? `Rs. ${inc.amountDemanded}` : 'Pending'} | MRP:{' '}
                    {inc.printedMrp != null ? `Rs. ${inc.printedMrp}` : 'Not set'} | Status: {inc.status}
                  </div>
                </div>
                <Link to={incidentRoute(inc)} className="btn btn-secondary">
                  Open <ArrowRight size={15} />
                </Link>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
