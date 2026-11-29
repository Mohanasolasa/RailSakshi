/**
 * Generates a valid, downloadable A4 PDF 1.4 document directly in JavaScript
 * without external binary dependencies or server availability requirements.
 */
function escapePdfText(line) {
  return String(line || '')
    .replace(/\\/g, '\\\\')
    .replace(/\(/g, '\\(')
    .replace(/\)/g, '\\)')
    .replace(/[^\x20-\x7E]/g, ' ');
}

function wrapLine(text, maxChars = 84) {
  const words = String(text || '').split(/\s+/).filter(Boolean);
  if (words.length === 0) return [''];
  const lines = [];
  let current = '';
  for (const word of words) {
    const next = current ? `${current} ${word}` : word;
    if (next.length > maxChars) {
      if (current) lines.push(current);
      current = word;
    } else {
      current = next;
    }
  }
  if (current) lines.push(current);
  return lines;
}

export function buildPdfDocumentBytes({ title, lines }) {
  const wrapped = [title, '='.repeat(68), ''];
  for (const rawLine of lines) {
    if (!rawLine) {
      wrapped.push('');
    } else {
      wrapped.push(...wrapLine(rawLine, 84));
    }
  }

  const linesPerPage = 48;
  const pages = [];
  for (let i = 0; i < wrapped.length; i += linesPerPage) {
    pages.push(wrapped.slice(i, i + linesPerPage));
  }
  if (pages.length === 0) pages.push([title]);

  // Build PDF objects: 1 Catalog, 2 Pages, 3 Font, then pairs of (Page, ContentStream)
  const pageObjNumbers = [];
  const dynamicObjects = [];
  let nextObj = 4;

  for (const pageLines of pages) {
    const pageObjNum = nextObj++;
    const contentObjNum = nextObj++;
    pageObjNumbers.push(pageObjNum);

    const streamBody = [
      'BT',
      '/F1 10 Tf',
      '40 795 Td',
      '14 TL',
      ...pageLines.map((ln) => `(${escapePdfText(ln)}) Tj T*`),
      'ET'
    ].join('\n');

    dynamicObjects.push({
      num: pageObjNum,
      body: `<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents ${contentObjNum} 0 R /Resources << /Font << /F1 3 0 R >> >> >>`
    });
    dynamicObjects.push({
      num: contentObjNum,
      body: `<< /Length ${streamBody.length} >>\nstream\n${streamBody}\nendstream`
    });
  }

  const allObjects = [
    { num: 1, body: '<< /Type /Catalog /Pages 2 0 R >>' },
    { num: 2, body: `<< /Type /Pages /Kids [${pageObjNumbers.map((n) => `${n} 0 R`).join(' ')}] /Count ${pageObjNumbers.length} >>` },
    { num: 3, body: '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>' },
    ...dynamicObjects
  ].sort((a, b) => a.num - b.num);

  let pdf = '%PDF-1.4\n';
  const offsets = [0];
  for (const obj of allObjects) {
    offsets[obj.num] = pdf.length;
    pdf += `${obj.num} 0 obj\n${obj.body}\nendobj\n`;
  }

  const xrefOffset = pdf.length;
  pdf += `xref\n0 ${allObjects.length + 1}\n`;
  pdf += '0000000000 65535 f \n';
  for (let i = 1; i <= allObjects.length; i++) {
    pdf += `${String(offsets[i]).padStart(10, '0')} 00000 n \n`;
  }
  pdf += `trailer\n<< /Size ${allObjects.length + 1} /Root 1 0 R >>\nstartxref\n${xrefOffset}\n%%EOF\n`;

  const bytes = new Uint8Array(pdf.length);
  for (let i = 0; i < pdf.length; i++) {
    bytes[i] = pdf.charCodeAt(i) & 0xff;
  }
  return bytes;
}

export function downloadIncidentPdf({ bundle }) {
  const j = bundle.journey || {};
  const inc = bundle.incident || {};
  const analysis = bundle.analysis || null;
  const report = bundle.report || {};

  const lines = [
    `Incident ID: ${inc.id || 'N/A'}`,
    `Generated: ${new Date().toISOString()}`,
    `Passenger Approval: ${report.passengerApproved ? 'APPROVED BY PASSENGER' : 'DRAFT - PENDING APPROVAL'}`,
    '',
    '1. JOURNEY DETAILS',
    `Ticket Type: ${j.journeyType || 'MANUAL'} | Identifier: ${j.identifier || 'N/A'}`,
    `Train: ${j.trainNumber || 'Not specified'} ${j.trainName || ''}`.trim(),
    `Route: ${j.source || '-'} to ${j.destination || '-'} | Date: ${j.journeyDate || '-'}`,
    `Verification: ${j.isVerified ? 'Authorised railway source' : 'Passenger-entered (UNVERIFIED - no live railway API)'}`,
    '',
    '2. PRODUCT & PRICING DETAILS',
    `Product: ${inc.productName || 'Not specified'} | Brand: ${inc.brand || '-'} | Size: ${inc.packageSize || '-'}`,
    `Quantity: ${inc.quantity || 1} | Purchase Completed: ${inc.purchaseCompleted ? 'Yes' : 'Refused / No'}`,
    `Printed MRP: ${inc.printedMrp != null ? `Rs. ${inc.printedMrp}` : 'Not recorded'}`,
    `Amount Demanded: ${inc.amountDemanded != null ? `Rs. ${inc.amountDemanded}` : 'Not recorded'}`,
    `Amount Paid: ${inc.amountPaid != null ? `Rs. ${inc.amountPaid}` : 'Not recorded'}`,
    '',
    '3. EVIDENCE & TRANSCRIPTS',
    `Attached Evidence Items: ${(bundle.evidences || []).length}`,
    ...(bundle.evidences || []).map(
      (ev, idx) => `  ${idx + 1}. ${ev.evidenceType} (${ev.mimeType}, ${ev.fileSize} bytes)`
    ),
    ...(bundle.transcripts || []).map(
      (tr) => `  [${tr.transcriptType}] ${tr.correctedText || tr.originalText || '(empty)'}`
    ),
    '',
    '4. EVIDENCE ANALYSIS & VERIFICATION LIMITATIONS',
    `Outcome: ${analysis?.outcome || 'Not analyzed yet'}`,
    `Price Verification: ${analysis?.verificationStatus || 'UNVERIFIED'}`,
    `Price Source: ${analysis?.priceSource || 'Price could not be independently verified.'}`,
    `Observation: ${analysis?.findingsSummary || 'Run analysis to generate observation.'}`,
    ...(analysis?.contradictions || []).map((c) => `  Contradiction: ${c.description}`),
    '',
    '5. COMPLAINT SUMMARY',
    ...(String(report.complaintSummary || '').split('\n')),
    '',
    'DISCLAIMER: RailSakshi is an evidence-assistance tool, not affiliated with Indian Railways or IRCTC. It does not declare guilt or submit complaints automatically.'
  ];

  const bytes = buildPdfDocumentBytes({
    title: 'RAILSAKSHI PASSENGER INCIDENT REPORT',
    lines
  });

  const blob = new Blob([bytes], { type: 'application/pdf' });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = `RailSakshi_Incident_${String(inc.id || 'report').slice(0, 8)}.pdf`;
  document.body.appendChild(anchor);
  anchor.click();
  document.body.removeChild(anchor);
  setTimeout(() => URL.revokeObjectURL(url), 1000);
  return bytes;
}
