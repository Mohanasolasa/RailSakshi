import { env } from '../config/env.js';
import { llmAnalysisOutputSchema } from '../validators/schemas.js';

const SYSTEM_PROMPT = `You are the RailSakshi Evidence Intelligence Analyzer.
STRICT RULES:
1. Never declare any vendor guilty. Use neutral, factual language ("potential discrepancy", "observation").
2. Never fabricate prices, products, or facts not present in the inputs.
3. Clearly distinguish vendor statements, passenger claims, and OCR text.
4. Detect contradictions between amounts, product names, quantities, and purchase status.
5. Output ONLY valid JSON matching the exact schema:
{
  "extractedData": {
    "productName": string | null,
    "brand": string | null,
    "packageSize": string | null,
    "quantity": number | null,
    "printedMrp": number | null,
    "amountDemanded": number | null,
    "amountPaid": number | null,
    "purchaseCompleted": boolean | null,
    "vendorStatements": string[],
    "passengerClaims": string[]
  },
  "contradictions": [
    { "field": string, "sourceA": string, "valueA": string, "sourceB": string, "valueB": string, "description": string }
  ],
  "missingInformation": string[],
  "findingsSummary": string,
  "outcome": "POTENTIAL_OVERCHARGING" | "NO_APPARENT_DISCREPANCY" | "INSUFFICIENT_EVIDENCE" | "UNABLE_TO_VERIFY_PRICE"
}`;

export async function runServerLlmAnalysis(input) {
  if (!env.geminiApiKey) {
    return { configured: false, parsed: null };
  }

  const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(env.geminiModel)}:generateContent?key=${encodeURIComponent(env.geminiApiKey)}`;
  const body = {
    systemInstruction: { parts: [{ text: SYSTEM_PROMPT }] },
    contents: [
      {
        role: 'user',
        parts: [{ text: JSON.stringify(input) }]
      }
    ],
    generationConfig: {
      temperature: 0.1,
      responseMimeType: 'application/json'
    }
  };

  const response = await fetch(endpoint, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  });

  if (!response.ok) {
    throw new Error(`LLM provider returned HTTP ${response.status}`);
  }

  const payload = await response.json();
  const rawText = payload?.candidates?.[0]?.content?.parts?.[0]?.text;
  if (!rawText) {
    throw new Error('LLM returned empty candidate content');
  }

  const parsedJson = JSON.parse(rawText);
  const validated = llmAnalysisOutputSchema.parse(parsedJson);
  return { configured: true, parsed: validated };
}
