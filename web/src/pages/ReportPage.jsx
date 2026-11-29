import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { CheckCircle2, Copy, Download, FileText, Phone, ShieldCheck } from 'lucide-react';
import { apiClient } from '../services/apiClient';
import { localMirror } from '../utils/localFallbackStore';
import { downloadIncidentPdf } from '../utils/pdfReport';

function buildDefaultSummary(bundle) {
  const j = bundle?.journey || {};
  const inc = bundle?.incident || {};
  const an = bundle?.analysis || {};
  return [
    `INCIDENT ID: ${inc.id || 'N/A'}`,
    `JOURNEY: ${j.journeyType || 'MANUAL'} ${j.identifier || 'N/A'} | Train ${j.trainNumber || '-'} (${j.source || '-'} to ${j.destination || '-'})`,
    `JOURNEY VERIFICATION: ${j.isVerified ? 'Authorised API' : 'Passenger-entered (Unverified)'}`,
    `PRODUCT: ${inc.productName || 'Unspecified'} | Qty: ${inc.quantity || 1} | Printed MRP: ${inc.printedMrp != null ? `Rs. ${inc.printedMrp}` : 'Not recorded'}`,
    `PRICING: Demanded: ${inc.amountDemanded != null ? `Rs. ${inc.amountDemanded}` : '-'} | Paid: ${inc.amountPaid != null ? `Rs. ${inc.amountPaid}` : '-'} | Purchased: ${inc.purchaseCompleted ? 'Yes' : 'Refused'}`,
    `FINDING: ${an.findingsSummary || 'Pending analysis'}`
  ].join('\n');
}

function build139Script(bundle) {
  const j = bundle?.journey || {};
  const inc = bundle?.incident || {};
  return `139 HELPLINE SPOKEN SCRIPT\n1. "I am reporting possible catering overcharging on ${j.journeyType || 'ticket'} ${j.identifier || ''}, Train ${j.trainNumber || '[train number]'}."\n2. "A vendor demanded Rs. ${inc.amountDemanded ?? '[amount]'} for ${inc.quantity || 1} x ${inc.productName || 'item'} where applicable MRP/tariff is Rs. ${inc.printedMrp ?? '[reference]'}."\n3. "I have preserved audio and photographic evidence under Incident ID ${String(inc.id || '').slice(0, 8)}."`;
}

export function ReportPage() {
  const { incidentId } = useParams();

  const [bundle, setBundle] = useState(null);
  const [summaryText, setSummaryText] = useState('');
  const [passengerApproved, setPassengerApproved] = useState(false);
  const [complaintRef, setComplaintRef] = useState('');
  const [statusMessage, setStatusMessage] = useState('');
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    let cancelled = false;
    async function load() {
      try {
        const data = await apiClient.getIncidentBundle(incidentId);
        if (!cancelled && data) {
          setBundle(data);
          localMirror.saveBundle(incidentId, data);
          setSummaryText(data.report?.complaintSummary || buildDefaultSummary(data));
          setPassengerApproved(Boolean(data.report?.passengerApproved));
          setComplaintRef(data.incident?.complaintReference || '');
        }
      } catch {
        const local = localMirror.getBundle(incidentId);
        if (!cancelled && local) {
          setBundle(local);
          setSummaryText(local.report?.complaintSummary || buildDefaultSummary(local));
          setPassengerApproved(Boolean(local.report?.passengerApproved));
          setComplaintRef(local.incident?.complaintReference || '');
        }
      }
    }
    load();
    return () => {
      cancelled = true;
    };
  }, [incidentId]);

  const helplineScript = build139Script(bundle);

  async function handleApproveAndSave() {
    if (!passengerApproved) return;
    const report = {
      id: bundle?.report?.id || crypto.randomUUID(),
      incidentId,
      complaintSummary: summaryText,
      helplineScript,
      passengerApproved: true,
      createdAt: bundle?.report?.createdAt || Date.now()
    };
    try {
      await apiClient.saveReport(report);
    } catch {
      // Save locally if offline
    }
    const updatedBundle = { ...bundle, report };
    setBundle(updatedBundle);
    localMirror.saveBundle(incidentId, updatedBundle);
    setStatusMessage('Report approved by passenger. You may now download the PDF and prepare your grievance.');
  }

  function handleDownloadPdf() {
    if (!bundle) return;
    downloadIncidentPdf({
      bundle: {
        ...bundle,
        report: {
          ...(bundle.report || {}),
          complaintSummary: summaryText,
          passengerApproved
        }
      }
    });
    setStatusMessage('Downloadable PDF report generated.');
  }

  async function handleCopySummary() {
    try {
      await navigator.clipboard.writeText(summaryText);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      setStatusMessage('Copy failed in this browser context; copy text manually from the summary box.');
    }
  }

  async function handleSaveComplaintRef() {
    try {
      await apiClient.updateIncident(incidentId, {
        complaintReference: complaintRef.trim() || null,
        status: 'COMPLAINT_PREPARED'
      });
    } catch {
      // Offline fallback
    }
    setStatusMessage('Complaint reference saved for your records.');
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Incident Evidence Report</h1>
          <p className="page-subtitle">
            Review evidence details, verify limitations, approve the report, and export your PDF dossier.
          </p>
        </div>
        <span className={`badge ${passengerApproved ? 'badge-green' : 'badge-amber'}`}>
          {passengerApproved ? 'APPROVED BY PASSENGER' : 'PENDING APPROVAL'}
        </span>
      </div>

      <div className="notice notice-amber">
        <span>
          Verification Limitations: RailSakshi does not submit complaints automatically to RailMadad or IRCTC, and manual journey details remain unverified without an authorised railway API.
        </span>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">
            <FileText size={18} />
            Report Summary & Evidence Scope
          </h2>
          <span className="badge badge-neutral">
            {(bundle?.evidences || []).length} evidence file(s)
          </span>
        </div>

        <div className="field-group">
          <label className="field-label" htmlFor="reportSummary">Editable Incident Summary</label>
          <textarea
            id="reportSummary"
            rows={7}
            className="field-textarea tabular"
            value={summaryText}
            onChange={(e) => setSummaryText(e.target.value)}
          />
        </div>

        <div className="field-group">
          <label style={{ display: 'inline-flex', alignItems: 'center', gap: 8, cursor: 'pointer' }}>
            <input
              type="checkbox"
              checked={passengerApproved}
              onChange={(e) => setPassengerApproved(e.target.checked)}
            />
            <span>
              I have reviewed all evidence details and verification limitations, and approve this report.
            </span>
          </label>
        </div>

        <div className="btn-row">
          <button
            type="button"
            className="btn btn-primary"
            disabled={!passengerApproved}
            onClick={handleApproveAndSave}
          >
            <ShieldCheck size={17} />
            Approve & Save Report
          </button>
          <button
            type="button"
            className="btn btn-secondary"
            disabled={!passengerApproved}
            onClick={handleDownloadPdf}
          >
            <Download size={17} />
            Download PDF Report
          </button>
        </div>
      </div>

      {statusMessage && (
        <div className="notice notice-green">
          <CheckCircle2 size={18} />
          <span>{statusMessage}</span>
        </div>
      )}

      <div className="grid-2">
        <div className="card">
          <h3 className="card-title">Option A: RailMadad Official Portal</h3>
          <p style={{ fontSize: '0.88rem', color: 'var(--rs-ink-secondary)' }}>
            RailSakshi does not submit complaints automatically. Copy your summary, download your PDF, and submit directly on the official RailMadad portal.
          </p>
          <div className="btn-row">
            <button type="button" className="btn btn-secondary" onClick={handleCopySummary}>
              <Copy size={16} />
              {copied ? 'Copied' : 'Copy Summary'}
            </button>
            <a
              href="https://railmadad.indianrailways.gov.in/madad/final/home.jsp"
              target="_blank"
              rel="noreferrer"
              className="btn btn-primary"
            >
              Open RailMadad Portal
            </a>
          </div>
        </div>

        <div className="card">
          <h3 className="card-title">
            <Phone size={18} />
            Option B: 139 Helpline Guidance
          </h3>
          <pre
            style={{
              whiteSpace: 'pre-wrap',
              fontFamily: 'inherit',
              fontSize: '0.85rem',
              background: 'var(--rs-surface-subtle)',
              padding: 10,
              borderRadius: 4,
              border: '1px solid var(--rs-border)'
            }}
          >
            {helplineScript}
          </pre>
          <div className="field-group">
            <label className="field-label" htmlFor="complaintRef">Official Complaint Reference (Optional)</label>
            <input
              id="complaintRef"
              className="field-input tabular"
              value={complaintRef}
              onChange={(e) => setComplaintRef(e.target.value)}
              placeholder="Enter reference returned by RailMadad / 139"
            />
          </div>
          <div className="btn-row">
            <button type="button" className="btn btn-secondary" onClick={handleSaveComplaintRef}>
              Save Reference
            </button>
            <Link to="/" className="btn btn-primary">
              Return to Dashboard
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
