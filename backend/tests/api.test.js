import { describe, it, before, after } from 'node:test';
import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import { createApp } from '../src/app.js';

let server;
let baseUrl;

before(async () => {
  const app = createApp();
  await new Promise((resolve) => {
    server = app.listen(0, '127.0.0.1', () => {
      const addr = server.address();
      baseUrl = `http://127.0.0.1:${addr.port}`;
      resolve();
    });
  });
});

after(async () => {
  if (server) {
    await new Promise((resolve) => server.close(resolve));
  }
});

describe('RailSakshi Backend API', () => {
  const journeyId = crypto.randomUUID();
  const incidentId = crypto.randomUUID();
  const reportId = crypto.randomUUID();

  it('GET /health returns service status and config flags', async () => {
    const res = await fetch(`${baseUrl}/health`);
    assert.equal(res.status, 200);
    const body = await res.json();
    assert.equal(body.success, true);
    assert.equal(body.data.service, 'railsakshi-backend');
    assert.equal(body.data.status, 'healthy');
  });

  it('POST /api/journeys and GET /api/journeys/:id persist and retrieve journey', async () => {
    const payload = {
      id: journeyId,
      journeyType: 'PNR',
      identifier: '1123456789',
      trainNumber: '12951',
      trainName: 'Rajdhani Express',
      source: 'MMCT',
      destination: 'NDLS',
      journeyDate: '27-11-2026',
      status: 'ACTIVE',
      isVerified: false,
      createdAt: Date.now(),
      updatedAt: Date.now()
    };

    const postRes = await fetch(`${baseUrl}/api/journeys`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    assert.equal(postRes.status, 201);
    const postBody = await postRes.json();
    assert.equal(postBody.success, true);
    assert.equal(postBody.data.identifier, '1123456789');

    const getRes = await fetch(`${baseUrl}/api/journeys/${journeyId}`);
    assert.equal(getRes.status, 200);
    const getBody = await getRes.json();
    assert.equal(getBody.data.id, journeyId);
  });

  it('POST /api/journeys rejects invalid UUID payload', async () => {
    const res = await fetch(`${baseUrl}/api/journeys`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ id: 'bad-id', journeyType: 'PNR', identifier: '12' })
    });
    assert.equal(res.status, 400);
    const body = await res.json();
    assert.equal(body.success, false);
    assert.equal(body.error.code, 'VALIDATION_ERROR');
  });

  it('POST /api/incidents and GET /api/incidents/:id persist incident', async () => {
    const payload = {
      id: incidentId,
      journeyId,
      productName: 'Rail Neer Water',
      brand: 'Rail Neer',
      packageSize: '1L',
      quantity: 1,
      printedMrp: 15,
      amountDemanded: 25,
      amountPaid: 25,
      purchaseCompleted: true,
      status: 'EVIDENCE_COLLECTED',
      createdAt: Date.now(),
      updatedAt: Date.now()
    };

    const res = await fetch(`${baseUrl}/api/incidents`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    assert.equal(res.status, 201);
    const body = await res.json();
    assert.equal(body.success, true);

    const getRes = await fetch(`${baseUrl}/api/incidents/${incidentId}`);
    assert.equal(getRes.status, 200);
    const getBody = await getRes.json();
    assert.equal(getBody.data.id, incidentId);
  });

  it('POST /api/analyze detects potential overcharging and contradictions without fabricating prices', async () => {
    const res = await fetch(`${baseUrl}/api/analyze`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        incidentId,
        vendorTranscript: 'Give 30 rupees for this Rail Neer bottle.',
        passengerTranscript: 'Vendor asked 25 rupees when printed MRP is 15.',
        passengerProvidedDetails: {
          productName: 'Rail Neer',
          packageSize: '1L',
          quantity: 1,
          printedMrp: 15,
          amountDemanded: 25,
          amountPaid: 25,
          purchaseCompleted: true
        }
      })
    });
    assert.equal(res.status, 200);
    const body = await res.json();
    assert.equal(body.success, true);
    assert.equal(body.data.outcome, 'POTENTIAL_OVERCHARGING');
    assert.equal(body.data.verificationStatus, 'VERIFIED_MRP');
    assert.ok(body.data.contradictions.length >= 1);
  });

  it('POST /api/analyze returns UNABLE_TO_VERIFY_PRICE when price cannot be verified', async () => {
    const res = await fetch(`${baseUrl}/api/analyze`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        incidentId,
        vendorTranscript: 'This special snack box is 140 rupees.',
        passengerTranscript: 'Vendor charged 140 rupees without menu.',
        passengerProvidedDetails: {
          productName: 'Regional Special Snack Box',
          quantity: 1,
          amountDemanded: 140,
          amountPaid: 140,
          purchaseCompleted: true
        }
      })
    });
    assert.equal(res.status, 200);
    const body = await res.json();
    assert.equal(body.data.outcome, 'UNABLE_TO_VERIFY_PRICE');
    assert.equal(body.data.verificationStatus, 'UNVERIFIED');
  });

  it('POST /api/transcribe returns explicit 503 when STT API key is unconfigured', async () => {
    const form = new FormData();
    form.append('audio', new Blob([Buffer.from('fake-m4a-header')], { type: 'audio/mp4' }), 'sample.m4a');
    form.append('language', 'te');
    form.append('incidentId', incidentId);

    const res = await fetch(`${baseUrl}/api/transcribe`, {
      method: 'POST',
      body: form
    });
    assert.equal(res.status, 503);
    const body = await res.json();
    assert.equal(body.success, false);
    assert.equal(body.error.code, 'STT_UNCONFIGURED');
  });

  it('POST /api/reports and GET /api/reports/:id store approved report', async () => {
    const res = await fetch(`${baseUrl}/api/reports`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        id: reportId,
        incidentId,
        complaintSummary: 'Incident summary with verified printed MRP ₹15 vs demanded ₹25.',
        helplineScript: '139 helpline script text for passenger use.',
        passengerApproved: true,
        createdAt: Date.now()
      })
    });
    assert.equal(res.status, 201);
    const getRes = await fetch(`${baseUrl}/api/reports/${reportId}`);
    assert.equal(getRes.status, 200);
    const getBody = await getRes.json();
    assert.equal(getBody.data.passengerApproved, true);
  });

  it('supports listing journeys, updating incidents, saving transcripts, uploading evidence, and fetching incident bundle', async () => {
    const journeysRes = await fetch(`${baseUrl}/api/journeys`);
    assert.equal(journeysRes.status, 200);
    const journeysBody = await journeysRes.json();
    assert.ok(journeysBody.data.some((j) => j.id === journeyId));

    const patchRes = await fetch(`${baseUrl}/api/incidents/${incidentId}`, {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ amountDemanded: 30, complaintReference: 'RM-WEB-101' })
    });
    assert.equal(patchRes.status, 200);

    const trRes = await fetch(`${baseUrl}/api/transcripts`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        incidentId,
        transcriptType: 'PASSENGER_STATEMENT',
        language: 'en',
        originalText: 'Vendor demanded 30 rupees.',
        correctedText: 'Vendor demanded 30 rupees for Rail Neer 1L.'
      })
    });
    assert.equal(trRes.status, 201);

    const form = new FormData();
    form.append('incidentId', incidentId);
    form.append('evidenceType', 'PRODUCT_IMAGE');
    form.append('file', new Blob([Buffer.from('fake-jpeg-data')], { type: 'image/jpeg' }), 'bottle.jpg');
    const evRes = await fetch(`${baseUrl}/api/evidence`, { method: 'POST', body: form });
    assert.equal(evRes.status, 201);
    const evBody = await evRes.json();
    assert.ok(evBody.data.fileUrl);

    const bundleRes = await fetch(`${baseUrl}/api/incidents/${incidentId}/bundle`);
    assert.equal(bundleRes.status, 200);
    const bundleBody = await bundleRes.json();
    assert.equal(bundleBody.data.incident.amountDemanded, 30);
    assert.equal(bundleBody.data.evidences.length, 1);
    assert.equal(bundleBody.data.transcripts.length, 1);
  });
});
