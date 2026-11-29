import { runServerLlmAnalysis } from '../integrations/llmAnalysisService.js';

const STATIC_TARIFF_REFERENCE = [
  { key: 'rail_neer_1l', match: ['rail neer', 'water 1l'], price: 15, label: 'Rail Neer 1L' },
  { key: 'rail_neer_500ml', match: ['rail neer 500', 'water 500'], price: 10, label: 'Rail Neer 500ml' },
  { key: 'standard_tea', match: ['tea', 'chai'], price: 10, label: 'Standard Tea (150 ml)' },
  { key: 'standard_coffee', match: ['coffee'], price: 15, label: 'Standard Coffee (150 ml)' },
  { key: 'janta_meal', match: ['janta meal'], price: 20, label: 'Janta Meal' },
  { key: 'veg_meal', match: ['veg meal', 'veg thali'], price: 80, label: 'Standard Veg Meal (Mail/Express)' },
  { key: 'egg_meal', match: ['egg meal'], price: 90, label: 'Standard Egg Meal (Mail/Express)' }
];

export function extractAmounts(text) {
  if (!text) return [];
  const regex = /(?:₹|rs\.?|inr|rupees?)\s*(\d+(?:\.\d{1,2})?)|(\d+(?:\.\d{1,2})?)\s*(?:rupees?|rs\.?|only)/gi;
  const results = new Set();
  for (const m of text.matchAll(regex)) {
    const val = Number(m[1] || m[2]);
    if (Number.isFinite(val) && val >= 1 && val <= 10000) {
      results.add(val);
    }
  }
  return [...results];
}

export function lookupTariffPrice(productName, packageSize, printedMrp) {
  if (typeof printedMrp === 'number' && printedMrp > 0) {
    return {
      unitPrice: printedMrp,
      verificationStatus: 'VERIFIED_MRP',
      priceSource: 'Printed MRP on package'
    };
  }
  const combined = `${productName || ''} ${packageSize || ''}`.toLowerCase();
  const hit = STATIC_TARIFF_REFERENCE.find((item) =>
    item.match.some((token) => combined.includes(token))
  );
  if (hit) {
    return {
      unitPrice: hit.price,
      verificationStatus: 'VERIFIED_RAILWAY_TARIFF',
      priceSource: `IRCTC Static Reference Tariff (${hit.label}, https://menurates.irctc.co.in/)`
    };
  }
  return {
    unitPrice: null,
    verificationStatus: 'UNVERIFIED',
    priceSource: null
  };
}

export async function analyzeEvidenceBundle(input) {
  const details = input.passengerProvidedDetails || {};
  const vendorAmounts = extractAmounts(input.vendorTranscript);
  const contradictions = [];

  if (
    vendorAmounts.length > 0 &&
    typeof details.amountDemanded === 'number' &&
    !vendorAmounts.some((a) => Math.abs(a - details.amountDemanded) < 0.01)
  ) {
    contradictions.push({
      field: 'amountDemanded',
      sourceA: 'Vendor Transcript',
      valueA: vendorAmounts.map((a) => `₹${a}`).join(', '),
      sourceB: 'Passenger Claim',
      valueB: `₹${details.amountDemanded}`,
      description: 'Amount mentioned in vendor transcript differs from passenger-entered demanded amount.'
    });
  }

  if (details.purchaseCompleted === false && typeof details.amountPaid === 'number' && details.amountPaid > 0) {
    contradictions.push({
      field: 'purchaseStatus',
      sourceA: 'Purchase Status',
      valueA: 'Refused / Not Purchased',
      sourceB: 'Amount Paid',
      valueB: `₹${details.amountPaid}`,
      description: 'Purchase marked not completed, but non-zero amount paid was provided.'
    });
  }

  const missingInformation = [];
  if (!input.vendorTranscript) missingInformation.push('Vendor audio transcript missing.');
  if (!input.passengerTranscript) missingInformation.push('Passenger statement transcript missing.');
  if (!details.productName) missingInformation.push('Product name missing.');
  if (typeof details.amountDemanded !== 'number') missingInformation.push('Amount demanded missing.');

  const priceInfo = lookupTariffPrice(details.productName, details.packageSize, details.printedMrp);
  const qty = Math.max(1, details.quantity || 1);
  const expectedTotal = priceInfo.unitPrice ? priceInfo.unitPrice * qty : null;
  const demanded = details.amountDemanded ?? details.amountPaid ?? null;

  let outcome = 'INSUFFICIENT_EVIDENCE';
  let findingsSummary = 'Insufficient structured data to evaluate pricing.';

  if (details.productName && typeof demanded === 'number') {
    if (priceInfo.verificationStatus === 'UNVERIFIED' || expectedTotal === null) {
      outcome = 'UNABLE_TO_VERIFY_PRICE';
      findingsSummary = `Price could not be independently verified for ${details.productName}. Demanded amount recorded: ₹${demanded}.`;
    } else if (demanded > expectedTotal + 0.01) {
      outcome = 'POTENTIAL_OVERCHARGING';
      findingsSummary = `Potential overcharging observed: ₹${demanded} demanded for ${qty} x ${details.productName} vs reference total ₹${expectedTotal}.`;
    } else {
      outcome = 'NO_APPARENT_DISCREPANCY';
      findingsSummary = `No apparent discrepancy: ₹${demanded} does not exceed reference total ₹${expectedTotal}.`;
    }
  }

  let isAiEnriched = false;
  try {
    const llmResult = await runServerLlmAnalysis(input);
    if (llmResult.configured && llmResult.parsed) {
      isAiEnriched = true;
      for (const c of llmResult.parsed.contradictions) {
        if (!contradictions.some((x) => x.field === c.field && x.valueA === c.valueA)) {
          contradictions.push(c);
        }
      }
      for (const m of llmResult.parsed.missingInformation) {
        if (!missingInformation.includes(m)) missingInformation.push(m);
      }
      if (priceInfo.verificationStatus !== 'UNVERIFIED') {
        findingsSummary = llmResult.parsed.findingsSummary;
      }
    }
  } catch {
    // Preserve deterministic analysis if remote LLM fails
  }

  return {
    extractedData: {
      productName: details.productName ?? null,
      brand: details.brand ?? null,
      packageSize: details.packageSize ?? null,
      quantity: qty,
      printedMrp: details.printedMrp ?? null,
      amountDemanded: demanded,
      amountPaid: details.amountPaid ?? null,
      purchaseCompleted: details.purchaseCompleted ?? true,
      vendorStatements: input.vendorTranscript ? [input.vendorTranscript] : [],
      passengerClaims: input.passengerTranscript ? [input.passengerTranscript] : []
    },
    contradictions,
    missingInformation,
    findingsSummary,
    outcome,
    verificationStatus: priceInfo.verificationStatus,
    priceSource: priceInfo.priceSource,
    isAiEnriched
  };
}
