# Deployment Guide

## 1. Supabase Setup
1. Create a Supabase project and obtain `SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY`.
2. Open the Supabase SQL Editor and execute [`backend/supabase/schema.sql`](../backend/supabase/schema.sql).
3. Confirm Row Level Security is enabled on `journeys`, `incidents`, `evidences`, `transcripts`, `analyses`, `reports`, and that bucket `railsakshi-evidence` has `public = false`.

## 2. Backend Deployment
1. Provision a Node.js 20+ host (Render, Fly.io, Cloud Run, or Railway).
2. Set environment variables from `.env.example` (`PORT`, `CORS_ALLOWED_ORIGINS`, `REQUIRE_AUTH=true`, `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `OPENAI_API_KEY`, `GEMINI_API_KEY`).
3. Start with `npm start` inside `backend/`.
4. Verify health check `GET /health` reports `storageMode: "supabase_postgres"`.

## 3. Android Release Configuration
1. Host `docs/PRIVACY_POLICY.md` and `docs/TERMS_AND_CONDITIONS.md` on stable HTTPS URLs and pass them or update `BuildConfig.PRIVACY_POLICY_URL` / `TERMS_URL`.
2. Set `RAILSAKSHI_API_BASE_URL=https://your-backend-domain/` when building release APKs/AABs.
3. Sign with your release keystore outside version control (`./gradlew assembleRelease` / `bundleRelease`).
