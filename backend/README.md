# RailSakshi Backend API

Node.js + Express REST backend for RailSakshi, providing Supabase PostgreSQL synchronization, private Supabase Storage audio archiving, server-side multilingual speech-to-text, OCR fallback, and server-side LLM evidence analysis.

## Setup

1. Install dependencies:
   ```bash
   cd backend
   npm install
   ```
2. Configure environment variables:
   ```bash
   cp .env.example .env
   ```
   Fill in `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `OPENAI_API_KEY` (for Whisper STT), and `GEMINI_API_KEY` (for server-side LLM evidence analysis).
3. Apply `backend/supabase/schema.sql` in the Supabase SQL Editor to create tables, indexes, Row Level Security policies, and the private `railsakshi-evidence` storage bucket.
4. Start the server:
   ```bash
   npm run dev
   ```
5. Run API tests:
   ```bash
   npm test
   ```

## Security Design

- All AI and speech API keys reside exclusively on the server (`backend/.env`).
- Request logging never records audio payloads, transcripts, OCR text, or PNR/UTS numbers.
- Supabase Storage bucket `railsakshi-evidence` is configured `public = false` with owner-scoped RLS policies.
- If external STT or LLM keys are omitted, endpoints return explicit status/error codes (`503 STT_UNCONFIGURED`) or deterministic non-fabricated rule analysis rather than fake transcripts or fabricated prices.
