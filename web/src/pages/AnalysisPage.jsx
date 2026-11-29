import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { AlertTriangle, ArrowRight, CheckCircle2, RefreshCw, Scale } from 'lucide-react';
import { apiClient } from '../services/apiClient';
import { localMirror } from '../utils/localFallbackStore';

function computeDeterministicFallback(bundle) {
  const inc = bundle?.incident || {};
  const qty = Math.max(1, inc.quantity || 1);
  const mrp = inc.printedMrp ?? null;
  const demanded = inc.amountDemanded ?? inc.amountPaid ?? null;
  const expectedTotal = mrp != null && mrp > 0 ? mrp * qty : null;
  const diff = demanded != null && expectedTotal != null ? Number((demanded - expectedTotal).toFixed(2)) : null;

  let outcome = 'INSUFFICIENT_EVIDENCE';
  let summary = 'Insufficient structured data to evaluate pricing.';
  if (inc.productName && demanded != null) {
    if (expectedTotal == null) {
      outcome = 'UNABLE_TO_VERIFY_PRICE';
      summary = `Price could not be independently verified for ${inc.productName}. Demanded amount: Rs. ${demanded}.`;
    } else if (demanded > expectedTotal + 0.01) {
      outcome = 'POTENTIAL_OVERCHARGING';
      summary = `Potential overcharging observed: Rs. ${demanded} demanded vs reference total Rs. ${expectedTotal} (difference: Rs. ${diff}).`;
    } else {
      outcome = 'NO_APPARENT_DISCREPANCY';
      summary = `No apparent discrepancy: Rs. ${demanded} does not exceed reference total Rs. ${expectedTotal}.`;
    }
  }

  return {
    extractedData: inc,
    contradictions: [],
    missingInformation: [],
    findingsSummary: summary,
    outcome,
    verificationStatus: mrp != null ? 'VERIFIED_MRP' : 'UNVERIFIED',
    priceSource: mrp != null ? 'Printed MRP entered by passenger' : null,
    applicableUnitPrice: mrp,
    expectedTotal,
    priceDifference: diff,
    evidenceCompleteness: { score: 2, maxScore: 5, percentage: 40, checklist: [] },
    analysisMode: 'deterministic_manual',
    isAiEnriched: false
  };
}

export function AnalysisPage() {
  const { incidentId } = useParams();
  const navigate = useNavigate();

  const [bundle, setBundle] = useState(null);
  const [analysis, setAnalysis] = useState(null);
  const [manualNote, setManualNote] = useState('');
  const [loading, setLoading] = useState(true);
  const [notice, setNotice] = useState('');

  async function loadAndAnalyze() {
    setLoading(true);
    setNotice('');
    try {
      const data = await apiClient.getIncidentBundle(incidentId);
      setBundle(data);
      const vendorTr = (data.transcripts || []).find((t) => t.transcriptType === 'VENDOR_CONVERSATION');
      const passengerTr = (data.transcripts || []).find((t) => t.transcriptType === 'PASSENGER_STATEMENT');
      const imgEv = (data.evidences || []).find((e) => e.evidenceType === 'PRODUCT_IMAGE');

      const result = await apiClient.analyzeEvidence({
        incidentId,
        vendorTranscript: vendorTr ? (vendorTr.correctedText || vendorTr.originalText) : null,
        passengerTranscript: passengerTr ? (passengerTr.correctedText || passengerTr.originalText) : null,
        productOcrText: imgEv?.ocrRawText || null,
        receiptOcrText: null,
        passengerProvidedDetails: {
          productName: data.incident?.productName || null,
          brand: data.incident?.brand || null,
          packageSize: data.incident?.packageSize || null,
          quantity: data.incident?.quantity || 1,
          printedMrp: data.incident?.printedMrp ?? null,
          amountDemanded: data.incident?.amountDemanded ?? null,
          amountPaid: data.incident?.amountPaid ?? null,
          purchaseCompleted: data.incident?.purchaseCompleted ?? true
        }
      });

      setAnalysis(result);
      localMirror.saveBundle(incidentId, { ...data, analysis: result });
    } catch (err) {
      const local = localMirror.getBundle(incidentId);
      if (local) {
        setBundle(local);
        setAnalysis(local.analysis || computeDeterministicFallback(local));
      }
      setNotice(`Running local deterministic analysis (${err.message}).`);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadAndAnalyze();
  }, [incidentId]);

  const inc = bundle?.incident || {};
  const vendorTr = (bundle?.transcripts || []).find((t) => t.transcriptType === 'VENDOR_CONVERSATION');
  const passengerTr = (bundle?.transcripts || []).find((t) => t.transcriptType === 'PASSENGER_STATEMENT');
  const completenessPct = analysis?.evidenceCompleteness?.percentage ?? 0;

  const outcomeBadgeClass =
    analysis?.outcome === 'POTENTIAL_OVERCHARGING'
      ? 'badge-amber'
      : analysis?.outcome === 'NO_APPARENT_DISCREPANCY'
        ? 'badge-green'
        : 'badge-blue';

  function handleContinueToReport() {
    if (manualNote.trim() && bundle) {
      localMirror.saveBundle(incidentId, {
        ...bundle,
        analysis: { ...analysis, passengerManualNote: manualNote.trim() }
      });
    }
    navigate(`/incidents/${incidentId}/report`);
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Evidence Intelligence Analysis</h1>
          <p className="page-subtitle">
            Reconciles vendor evidence, passenger claims, OCR fields, and verified price references without declaring guilt.
          </p>
        </div>
        <button type="button" className="btn btn-secondary" onClick={loadAndAnalyze} disabled={loading}>
          <RefreshCw size={16} />
          Re-run Analysis
        </button>
      </div>

      {notice && (
        <div className="notice notice-amber">
          <span>{notice}</span>
        </div>
      )}

      {loading ? (
        <div className="card">Running evidence reconciliation...</div>
      ) : (
        <>
          <div className="card">
            <div className="card-header">
              <h2 className="card-title">
                <Scale size={18} />
                Finding Observation
              </h2>
              <div className="btn-row">
                <span className={`badge ${outcomeBadgeClass}`}>{analysis?.outcome || 'INSUFFICIENT_EVIDENCE'}</span>
                <span className="badge badge-neutral">
                  {analysis?.isAiEnriched ? 'AI-Assisted Observation' : 'Deterministic / Manual Analysis'}
                </span>
              </div>
            </div>

            <p style={{ fontSize: '1rem', fontWeight: 500, marginTop: 0 }}>{analysis?.findingsSummary}</p>

            {!analysis?.isAiEnriched && (
              <div className="notice notice-blue" style={{ marginBottom: 0 }}>
                <span>
                  External LLM credentials are not configured on the server. Findings above use deterministic rule comparison only; no AI observations were fabricated.
                </span>
              </div>
            )}
          </div>

          <div className="grid-2">
            <div className="card">
              <h3 className="card-title">Product & Price Comparison</h3>
              <table className="data-table">
                <tbody>
                  <tr>
                    <th>Product</th>
                    <td>{inc.productName || 'Unspecified'} {inc.packageSize ? `(${inc.packageSize})` : ''}</td>
                  </tr>
                  <tr>
                    <th>Quantity</th>
                    <td className="tabular">{inc.quantity || 1}</td>
                  </tr>
                  <tr>
                    <th>Printed MRP</th>
                    <td className="tabular">{inc.printedMrp != null ? `Rs. ${inc.printedMrp}` : 'Not recorded'}</td>
                  </tr>
                  <tr>
                    <th>Amount Demanded</th>
                    <td className="tabular">{inc.amountDemanded != null ? `Rs. ${inc.amountDemanded}` : 'Not recorded'}</td>
                  </tr>
                  <tr>
                    <th>Amount Paid</th>
                    <td className="tabular">{inc.amountPaid != null ? `Rs. ${inc.amountPaid}` : 'Not paid'}</td>
                  </tr>
                  <tr>
                    <th>Difference</th>
                    <td className="tabular">
                      {analysis?.priceDifference != null ? `Rs. ${analysis.priceDifference}` : 'Not verifiable'}
                    </td>
                  </tr>
                  <tr>
                    <th>Price Verification</th>
                    <td>
                      <span className={`badge ${analysis?.verificationStatus === 'UNVERIFIED' ? 'badge-amber' : 'badge-green'}`}>
                        {analysis?.verificationStatus || 'UNVERIFIED'}
                      </span>
                      <div style={{ fontSize: '0.82rem', color: 'var(--rs-ink-secondary)', marginTop: 4 }}>
                        {analysis?.priceSource || 'Price could not be independently verified.'}
                      </div>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>

            <div className="card">
              <div className="card-header">
                <h3 className="card-title">Evidence Completeness</h3>
                <span className="tabular" style={{ fontWeight: 700 }}>{completenessPct}%</span>
              </div>
              <div className="progress-track" style={{ marginBottom: 12 }}>
                <div className="progress-fill" style={{ width: `${completenessPct}%` }} />
              </div>
              {(analysis?.evidenceCompleteness?.checklist || []).map((item) => (
                <div key={item.label} style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 6, fontSize: '0.9rem' }}>
                  <CheckCircle2
                    size={16}
                    color={item.present ? 'var(--rs-green)' : 'var(--rs-ink-muted)'}
                  />
                  <span>{item.label}</span>
                </div>
              ))}

              <h4 style={{ marginTop: 14, marginBottom: 6 }}>Recorded Statements</h4>
              <p style={{ fontSize: '0.88rem', margin: '4px 0' }}>
                <strong>Vendor Transcript:</strong>{' '}
                {vendorTr ? (vendorTr.correctedText || vendorTr.originalText) : 'Not recorded / awaiting manual entry'}
              </p>
              <p style={{ fontSize: '0.88rem', margin: '4px 0' }}>
                <strong>Passenger Statement:</strong>{' '}
                {passengerTr ? (passengerTr.correctedText || passengerTr.originalText) : 'Not recorded'}
              </p>
            </div>
          </div>

          {(analysis?.contradictions || []).length > 0 && (
            <div className="card" style={{ borderColor: '#f59e0b' }}>
              <h3 className="card-title" style={{ color: '#92400e' }}>
                <AlertTriangle size={18} />
                Detected Contradictions ({analysis.contradictions.length})
              </h3>
              {analysis.contradictions.map((c, idx) => (
                <div key={idx} className="notice notice-amber" style={{ marginTop: 10 }}>
                  <div>
                    <div><strong>{c.description}</strong></div>
                    <div style={{ fontSize: '0.85rem' }}>
                      {c.sourceA}: {c.valueA} vs {c.sourceB}: {c.valueB}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}

          <div className="card">
            <h3 className="card-title">Manual Passenger Analysis Notes (Optional)</h3>
            <p style={{ fontSize: '0.86rem', color: 'var(--rs-ink-secondary)', marginTop: 4 }}>
              Add any manual verification notes (for example, rate checked directly on menurates.irctc.co.in or coach pantry menu).
            </p>
            <textarea
              rows={3}
              className="field-textarea"
              value={manualNote}
              onChange={(e) => setManualNote(e.target.value)}
              placeholder="Optional manual verification note..."
            />
            <div className="btn-row" style={{ marginTop: 14 }}>
              <button type="button" className="btn btn-primary" onClick={handleContinueToReport}>
                Proceed to Incident Report <ArrowRight size={17} />
              </button>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
