import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { DashboardPage } from '../pages/DashboardPage';
import { JourneyRegistrationPage, validateIdentifier } from '../pages/JourneyRegistrationPage';
import { AudioRecorderPanel } from '../components/AudioRecorderPanel';
import { AnalysisPage } from '../pages/AnalysisPage';
import { ReportPage } from '../pages/ReportPage';
import { buildPdfDocumentBytes } from '../utils/pdfReport';

describe('RailSakshi Web Prototype', () => {
  beforeEach(() => {
    window.localStorage.clear();
    vi.restoreAllMocks();
  });

  it('validates PNR and UTS inputs without guessing missing digits', () => {
    expect(validateIdentifier('PNR', '1123456789')).toBe('');
    expect(validateIdentifier('PNR', '12345')).toContain('10 digits');
    expect(validateIdentifier('UTS', 'UTS12345678')).toBe('');
    expect(validateIdentifier('UTS', '12')).toContain('8 to 12');
  });

  it('renders Dashboard empty state when no journeys exist and loads cleanly without API credentials', async () => {
    globalThis.fetch = vi.fn(async (url) => {
      if (String(url).includes('/api/journeys')) {
        return new Response(JSON.stringify({ success: true, data: [] }), { status: 200 });
      }
      if (String(url).includes('/api/incidents')) {
        return new Response(JSON.stringify({ success: true, data: [] }), { status: 200 });
      }
      return new Response(JSON.stringify({ success: true, data: {} }), { status: 200 });
    });

    render(
      <MemoryRouter>
        <DashboardPage health={{ storageMode: 'local_file_store', sttConfigured: false, llmConfigured: false }} backendReachable />
      </MemoryRouter>
    );

    expect(screen.getByText('Passenger Evidence Dashboard')).toBeInTheDocument();
    await waitFor(() => {
      expect(screen.getByText(/No active journey registered yet/i)).toBeInTheDocument();
    });
  });

  it('rejects invalid PNR in Journey Registration and marks manual entry unverified', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <JourneyRegistrationPage />
      </MemoryRouter>
    );

    expect(screen.getByText('UNVERIFIED MANUAL ENTRY')).toBeInTheDocument();
    await user.type(screen.getByLabelText(/PNR Number/i), '999');
    await user.click(screen.getByRole('button', { name: /Confirm and Save Journey/i }));
    expect(screen.getByRole('alert')).toHaveTextContent('10 digits');
  });

  it('handles unsupported browser MediaRecorder cleanly without crashing', async () => {
    const user = userEvent.setup();
    render(
      <AudioRecorderPanel
        title="Vendor Interaction Audio"
        instruction="Record vendor quote"
        savedAudioUrl={null}
        savedFileSize={0}
      />
    );

    expect(screen.getByText(/unavailable in this environment/i)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Start Recording/i }));
    expect(screen.getByText(/MediaRecorder is unavailable/i)).toBeInTheDocument();
  });

  it('renders deterministic analysis without fabricated AI claims when LLM keys are unconfigured', async () => {
    const incId = '11111111-1111-4111-8111-111111111111';
    globalThis.fetch = vi.fn(async (url) => {
      if (String(url).includes(`/api/incidents/${incId}/bundle`)) {
        return new Response(
          JSON.stringify({
            success: true,
            data: {
              journey: { id: 'j1', journeyType: 'PNR', identifier: '1123456789', isVerified: false },
              incident: {
                id: incId,
                productName: 'Rail Neer',
                quantity: 1,
                printedMrp: 15,
                amountDemanded: 25,
                amountPaid: 25,
                purchaseCompleted: true
              },
              evidences: [],
              transcripts: [{ transcriptType: 'PASSENGER_STATEMENT', originalText: 'Vendor demanded 25 rupees' }]
            }
          }),
          { status: 200 }
        );
      }
      if (String(url).includes('/api/analyze')) {
        return new Response(
          JSON.stringify({
            success: true,
            data: {
              outcome: 'POTENTIAL_OVERCHARGING',
              verificationStatus: 'VERIFIED_MRP',
              priceSource: 'Printed MRP on package',
              priceDifference: 10,
              findingsSummary: 'Potential overcharging observed: Rs. 25 demanded vs reference total Rs. 15.',
              contradictions: [],
              missingInformation: [],
              evidenceCompleteness: { score: 4, maxScore: 5, percentage: 80, checklist: [] },
              isAiEnriched: false
            }
          }),
          { status: 200 }
        );
      }
      return new Response(JSON.stringify({ success: true, data: {} }), { status: 200 });
    });

    render(
      <MemoryRouter initialEntries={[`/incidents/${incId}/analysis`]}>
        <Routes>
          <Route path="/incidents/:incidentId/analysis" element={<AnalysisPage />} />
        </Routes>
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('POTENTIAL_OVERCHARGING')).toBeInTheDocument();
    });
    expect(screen.getByText('Deterministic / Manual Analysis')).toBeInTheDocument();
    expect(screen.getByText('Rs. 10')).toBeInTheDocument();
  });

  it('gates PDF download behind explicit passenger approval and generates valid PDF 1.4 bytes', async () => {
    const user = userEvent.setup();
    const incId = '22222222-2222-4222-8222-222222222222';
    globalThis.fetch = vi.fn(async () =>
      new Response(
        JSON.stringify({
          success: true,
          data: {
            journey: { id: 'j1', journeyType: 'PNR', identifier: '1123456789', isVerified: false },
            incident: { id: incId, productName: 'Standard Tea', quantity: 1, amountDemanded: 20 },
            evidences: [],
            transcripts: []
          }
        }),
        { status: 200 }
      )
    );

    render(
      <MemoryRouter initialEntries={[`/incidents/${incId}/report`]}>
        <Routes>
          <Route path="/incidents/:incidentId/report" element={<ReportPage />} />
        </Routes>
      </MemoryRouter>
    );

    const downloadBtn = await screen.findByRole('button', { name: /Download PDF Report/i });
    expect(downloadBtn).toBeDisabled();

    await user.click(screen.getByRole('checkbox'));
    expect(downloadBtn).toBeEnabled();

    const pdfBytes = buildPdfDocumentBytes({
      title: 'RAILSAKSHI TEST REPORT',
      lines: ['Incident ID: 22222222', 'Product: Standard Tea']
    });
    const header = String.fromCharCode(...pdfBytes.slice(0, 5));
    expect(header).toBe('%PDF-');
  });
});
