import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowRight, FileAudio, ShieldAlert } from 'lucide-react';
import { AudioRecorderPanel } from '../components/AudioRecorderPanel';
import { apiClient } from '../services/apiClient';
import { localMirror } from '../utils/localFallbackStore';

export function VendorRecordingPage() {
  const { incidentId } = useParams();
  const navigate = useNavigate();

  const [bundle, setBundle] = useState(null);
  const [vendorFile, setVendorFile] = useState(null);
  const [vendorTranscript, setVendorTranscript] = useState('');
  const [originalTranscript, setOriginalTranscript] = useState('');
  const [statusMessage, setStatusMessage] = useState('');
  const [transcribeNotice, setTranscribeNotice] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    let cancelled = false;
    async function load() {
      try {
        const data = await apiClient.getIncidentBundle(incidentId);
        if (!cancelled) {
          setBundle(data);
          localMirror.saveBundle(incidentId, data);
          const tr = (data.transcripts || []).find((t) => t.transcriptType === 'VENDOR_CONVERSATION');
          if (tr) {
            setOriginalTranscript(tr.originalText || '');
            setVendorTranscript(tr.correctedText || tr.originalText || '');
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

  const savedVendorEvidence = (bundle?.evidences || []).find((e) => e.evidenceType === 'VENDOR_AUDIO');

  async function handleRecordingComplete(file) {
    setVendorFile(file);
    setStatusMessage('');
    try {
      const uploaded = await apiClient.uploadEvidence({
        incidentId,
        evidenceType: 'VENDOR_AUDIO',
        file,
        mimeType: file.type
      });
      await apiClient.updateIncident(incidentId, { status: 'RECORDING_VENDOR' });
      const refreshed = await apiClient.getIncidentBundle(incidentId);
      setBundle(refreshed);
      localMirror.saveBundle(incidentId, refreshed);
      setStatusMessage(`Vendor audio saved (${(uploaded.fileSize / 1024).toFixed(1)} KB).`);
    } catch {
      setStatusMessage('Audio captured in browser memory. Backend upload failed or offline.');
    }
  }

  async function handleDeleteSaved() {
    setVendorFile(null);
    if (savedVendorEvidence) {
      try {
        await apiClient.deleteEvidence(savedVendorEvidence.id);
        const refreshed = await apiClient.getIncidentBundle(incidentId);
        setBundle(refreshed);
        localMirror.saveBundle(incidentId, refreshed);
      } catch {
        // Ignore if offline
      }
    }
    setStatusMessage('Vendor recording removed.');
  }

  async function handleTranscribe() {
    if (!vendorFile) {
      setTranscribeNotice('Record a new audio clip in this browser session or enter the vendor transcript manually below.');
      return;
    }
    setBusy(true);
    setTranscribeNotice('');
    try {
      const res = await apiClient.transcribeAudio({
        file: vendorFile,
        language: 'en',
        incidentId,
        evidenceId: savedVendorEvidence?.id || '',
        transcriptType: 'VENDOR_CONVERSATION'
      });
      setOriginalTranscript(res.transcript || '');
      setVendorTranscript(res.transcript || '');
      await apiClient.saveTranscript({
        incidentId,
        evidenceId: savedVendorEvidence?.id || null,
        transcriptType: 'VENDOR_CONVERSATION',
        language: res.detectedLanguage || 'en',
        originalText: res.transcript || '',
        uncertaintyNote: res.uncertaintyNote || null
      });
      setTranscribeNotice('Server transcription completed. Review and correct below.');
    } catch (err) {
      setTranscribeNotice(err.message || 'Server transcription unavailable. Original recording is preserved; enter transcript manually.');
    } finally {
      setBusy(false);
    }
  }

  async function handleSaveAndNext() {
    try {
      if (vendorTranscript.trim()) {
        await apiClient.saveTranscript({
          incidentId,
          evidenceId: savedVendorEvidence?.id || null,
          transcriptType: 'VENDOR_CONVERSATION',
          language: 'en',
          originalText: originalTranscript || vendorTranscript.trim(),
          correctedText: vendorTranscript.trim()
        });
      }
      await apiClient.updateIncident(incidentId, { status: 'RECORDING_PASSENGER' });
    } catch {
      // Keep navigating even if offline
    }
    navigate(`/incidents/${incidentId}/passenger-statement`);
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Vendor Conversation Recording</h1>
          <p className="page-subtitle">
            Explicitly start and stop audio recording when documenting the vendor price quote.
          </p>
        </div>
      </div>

      <div className="notice notice-blue">
        <ShieldAlert size={18} />
        <span>
          Recording starts only when you click Start Recording. Never secretly record or confront vendors. Vendor audio is always kept separate from your passenger statement.
        </span>
      </div>

      <AudioRecorderPanel
        title="Vendor Interaction Audio"
        instruction="Click Start Recording to request microphone permission and capture the transaction audio via browser MediaRecorder."
        savedAudioUrl={savedVendorEvidence?.fileUrl || null}
        savedFileSize={savedVendorEvidence?.fileSize || 0}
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
            <FileAudio size={18} />
            Vendor Transcript (Optional / Manual Review)
          </h2>
          <button type="button" className="btn btn-secondary" onClick={handleTranscribe} disabled={busy}>
            {busy ? 'Transcribing...' : 'Request Server Transcription'}
          </button>
        </div>

        {transcribeNotice && (
          <div className="notice notice-amber" role="status">
            <span>{transcribeNotice}</span>
          </div>
        )}

        {originalTranscript && (
          <div style={{ marginBottom: 10, fontSize: '0.88rem', color: 'var(--rs-ink-secondary)' }}>
            Original Automated Transcript (Preserved): {originalTranscript}
          </div>
        )}

        <div className="field-group">
          <label className="field-label" htmlFor="vendorTranscript">
            Vendor Statement / Price Quote Transcript
          </label>
          <textarea
            id="vendorTranscript"
            rows={3}
            className="field-textarea"
            value={vendorTranscript}
            onChange={(e) => setVendorTranscript(e.target.value)}
            placeholder="e.g. Vendor said: Rail Neer bottle is 25 rupees."
          />
        </div>

        <div className="btn-row">
          <button type="button" className="btn btn-primary" onClick={handleSaveAndNext}>
            Continue to Passenger Statement <ArrowRight size={17} />
          </button>
        </div>
      </div>
    </div>
  );
}
