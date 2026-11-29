import { env } from '../config/env.js';

/**
 * Server-side OCR extraction helper. When GEMINI_API_KEY is configured, extracts
 * structured product/MRP fields from a base64 product or receipt photo without guessing.
 */
export async function extractOcrFromBase64({ imageBase64, evidenceType }) {
  if (!env.geminiApiKey) {
    return {
      configured: false,
      rawText: '',
      productName: null,
      brand: null,
      packageSize: null,
      printedMrp: null,
      pnrOrUtsCandidate: null
    };
  }

  const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(env.geminiModel)}:generateContent?key=${encodeURIComponent(env.geminiApiKey)}`;
  const cleanBase64 = imageBase64.replace(/^data:image\/\w+;base64,/, '');

  const prompt = `Extract visible text from this ${evidenceType} image. Return ONLY JSON:
{
  "rawText": string,
  "productName": string | null,
  "brand": string | null,
  "packageSize": string | null,
  "printedMrp": number | null,
  "pnrOrUtsCandidate": string | null
}
Never guess illegible digits or prices; return null if unclear.`;

  const response = await fetch(endpoint, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      contents: [
        {
          role: 'user',
          parts: [
            { text: prompt },
            { inlineData: { mimeType: 'image/jpeg', data: cleanBase64 } }
          ]
        }
      ],
      generationConfig: {
        temperature: 0.0,
        responseMimeType: 'application/json'
      }
    })
  });

  if (!response.ok) {
    throw new Error(`OCR vision API returned HTTP ${response.status}`);
  }
  const payload = await response.json();
  const text = payload?.candidates?.[0]?.content?.parts?.[0]?.text || '{}';
  const parsed = JSON.parse(text);
  return {
    configured: true,
    rawText: parsed.rawText || '',
    productName: parsed.productName || null,
    brand: parsed.brand || null,
    packageSize: parsed.packageSize || null,
    printedMrp: typeof parsed.printedMrp === 'number' ? parsed.printedMrp : null,
    pnrOrUtsCandidate: parsed.pnrOrUtsCandidate || null
  };
}
