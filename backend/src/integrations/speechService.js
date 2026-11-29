import { env } from '../config/env.js';

const LANGUAGE_MAP = {
  te: 'te',
  hi: 'hi',
  ta: 'ta',
  kn: 'kn',
  ml: 'ml',
  en: 'en'
};

/**
 * Server-side multilingual Speech-to-Text integration.
 * Uses OpenAI audio transcription API when OPENAI_API_KEY is configured.
 * Returns an explicit unconfigured status when credentials are absent (never fabricates transcripts).
 */
export async function transcribeAudioBuffer({ buffer, originalName, mimeType, language }) {
  if (!env.openAiApiKey) {
    return {
      configured: false,
      transcript: '',
      detectedLanguage: LANGUAGE_MAP[language] || 'en',
      uncertaintyNote: 'Server STT credentials (OPENAI_API_KEY) are not configured. Original audio is preserved; enter transcript manually or configure API key.',
      provider: 'unconfigured'
    };
  }

  const form = new FormData();
  const blob = new Blob([buffer], { type: mimeType || 'audio/mp4' });
  form.append('file', blob, originalName || 'recording.m4a');
  form.append('model', env.openAiTranscriptionModel);
  if (LANGUAGE_MAP[language]) {
    form.append('language', LANGUAGE_MAP[language]);
  }
  form.append(
    'prompt',
    'Indian railway catering interaction possibly mixing English, Hindi, Telugu, Tamil, Kannada, or Malayalam currency terms like rupees, MRP, Rail Neer, tea, coffee, thali.'
  );

  const response = await fetch('https://api.openai.com/v1/audio/transcriptions', {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${env.openAiApiKey}`
    },
    body: form
  });

  if (!response.ok) {
    throw new Error(`STT provider returned HTTP ${response.status}`);
  }

  const payload = await response.json();
  return {
    configured: true,
    transcript: (payload.text || '').trim(),
    detectedLanguage: payload.language || LANGUAGE_MAP[language] || 'en',
    uncertaintyNote: 'Automated server transcription; review and correct if mixed-language phrasing needs adjustment.',
    provider: env.sttProvider
  };
}
