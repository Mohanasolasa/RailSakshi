import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowRight, MessageSquareText } from 'lucide-react';
import { AudioRecorderPanel } from '../components/AudioRecorderPanel';
import { apiClient } from '../services/apiClient';
import { localMirror } from '../utils/localFallbackStore';

export function PassengerStatementPage() {
  const { incidentId } = useParams();
  const navigate = useNavigate();

  const [bundle, setBundle] = useState(null);
  const [statementText, setStatementText] = useState('');
  const [statusMessage, setStatusMessage] = useState('');

  useEffect(() => {
    let cancelled = false;
    async function load() {
      try {
        const data = await apiClient.getIncidentBundle(incidentId);
        if (!cancelled) {
          setBundle(data);
          localMirror.saveBundle(incidentId, data);
          const tr = (data.transcripts || []).find((t) => t.transcriptType === 'PASSENGER_STATEMENT');
          if (tr) {
            setStatementText(tr.correctedText || tr.originalText || '');
          }
        }
      } catch {
        const local = localMirror.getBundle(incidentId);
        if (!cancelled && local) setBundle(local);
      }
    }
    load();
    return () => {
      cancelled = true;
    };
  }, [incidentId]);

  const savedPassengerEvidence = (bundle?.evidences || []).find((e) => e.evidenceType === 'PASSENGER_AUDIO');

  async function handleRecordingComplete(file) {
    try {
      const uploaded = await apiClient.uploadEvidence({
        incidentId,
        evidenceType: 'PASSENGER_AUDIO',
        file,
        mimeType: file.type
      });
      const refreshed = await apiClient.getIncidentBundle(incidentId);
      setBundle(refreshed);
      localMirror.saveBundle(incidentId, refreshed);
      setStatusMessage(`Independent passenger audio saved separately (${(uploaded.fileSize / 1024).toFixed(1)} KB).`);
    } catch {
      setStatusMessage('Passenger recording captured locally.');
    }
  }

  async function handleDeleteSaved() {
    if (savedPassengerEvidence) {
      try {
        await apiClient.deleteEvidence(savedPassengerEvidence.id);
        const refreshed = await apiClient.getIncidentBundle(incidentId);
        setBundle(refreshed);
        localMirror.saveBundle(incidentId, refreshed);
      } catch {
        // Ignore offline error
      }
    }
    setStatusMessage('Passenger statement audio removed.');
  }

  async function handleSaveAndContinue() {
    try {
      if (statementText.trim()) {
        await apiClient.saveTranscript({
          incidentId,
          evidenceId: savedPassengerEvidence?.id || null,
          transcriptType: 'PASSENGER_STATEMENT',
          language: 'en',
          originalText: statementText.trim(),
          correctedText: statementText.trim()
        });
      }
      await apiClient.updateIncident(incidentId, { status: 'EVIDENCE_COLLECTED' });
    } catch {
      const existing = localMirror.getBundle(incidentId) || { incident: { id: incidentId }, evidences: [], transcripts: [] };
      const nextTranscripts = [
        ...(existing.transcripts || []).filter((t) => t.transcriptType !== 'PASSENGER_STATEMENT'),
        {
          id: crypto.randomUUID(),
          incidentId,
          transcriptType: 'PASSENGER_STATEMENT',
          language: 'en',
          originalText: statementText.trim(),
          correctedText: statementText.trim()
        }
      ];
      localMirror.saveBundle(incidentId, { ...existing, transcripts: nextTranscripts });
    }
    navigate(`/incidents/${incidentId}/product-evidence`);
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Independent Passenger Statement</h1>
          <p className="page-subtitle">Please explain what happened in your own words.</p>
        </div>
        <span className="badge badge-blue">SEPARATE PASSENGER EVIDENCE</span>
      </div>

      <AudioRecorderPanel
        title="Passenger Spoken Explanation"
        instruction="This recording is stored independently from the vendor recording and never merged into one file."
        savedAudioUrl={savedPassengerEvidence?.fileUrl || null}
        savedFileSize={savedPassengerEvidence?.fileSize || 0}
        onRecordingComplete={handleRecordingComplete}
        onDeleteSaved={handleDeleteSaved}
      />

      {statusMessage && (
        <div className="notice notice-green" style={{ marginTop: 14 }}>
          <span>{statusMessage}</span>
        </div>
      )}

      <div className="card" style={{ marginTop: 16 }}>
        <div className="card-header">
          <h2 className="card-title">
            <MessageSquareText size={18} />
            Written Passenger Statement
          </h2>
        </div>

        <div className="field-group">
          <label className="field-label" htmlFor="passengerStatement">
            Explain what was requested, price quoted, and whether you paid or refused
          </label>
          <textarea
            id="passengerStatement"
            rows={4}
            className="field-textarea"
            value={statementText}
            onChange={(e) => setStatementText(e.target.value)}
            placeholder="e.g. I asked for one 1L Rail Neer bottle with printed MRP Rs. 15, and the vendor demanded Rs. 25."
          />
        </div>

        <div className="btn-row">
          <button type="button" className="btn btn-primary" onClick={handleSaveAndContinue}>
            Save & Continue to Product Evidence <ArrowRight size={17} />
          </button>
        </div>
      </div>
    </div>
  );
}
