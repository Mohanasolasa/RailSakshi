import dotenv from 'dotenv';

dotenv.config();

export const env = {
  port: Number(process.env.PORT || 4000),
  nodeEnv: process.env.NODE_ENV || 'development',
  dataDir: process.env.DATA_DIR || './data',
  corsAllowedOrigins: (process.env.CORS_ALLOWED_ORIGINS || 'http://localhost:3000,http://localhost:5173,http://10.0.2.2:4000')
    .split(',')
    .map((o) => o.trim())
    .filter(Boolean),
  apiClientKey: process.env.API_CLIENT_KEY || '',
  requireAuth: process.env.REQUIRE_AUTH === 'true',
  rateLimitWindowMs: Number(process.env.RATE_LIMIT_WINDOW_MS || 15 * 60 * 1000),
  rateLimitMaxRequests: Number(process.env.RATE_LIMIT_MAX_REQUESTS || 120),
  supabaseUrl: process.env.SUPABASE_URL || '',
  supabaseServiceRoleKey: process.env.SUPABASE_SERVICE_ROLE_KEY || '',
  supabaseStorageBucket: process.env.SUPABASE_STORAGE_BUCKET || 'railsakshi-evidence',
  sttProvider: process.env.STT_PROVIDER || 'openai_whisper',
  openAiApiKey: process.env.OPENAI_API_KEY || '',
  openAiTranscriptionModel: process.env.OPENAI_TRANSCRIPTION_MODEL || 'gpt-4o-mini-transcribe',
  llmProvider: process.env.LLM_PROVIDER || 'gemini',
  geminiApiKey: process.env.GEMINI_API_KEY || '',
  geminiModel: process.env.GEMINI_MODEL || 'gemini-2.5-flash',
  railwayPnrApiUrl: process.env.RAILWAY_PNR_API_URL || '',
  railwayPnrApiKey: process.env.RAILWAY_PNR_API_KEY || ''
};
