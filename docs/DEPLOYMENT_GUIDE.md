# Deployment Guide

## 1. Local & Judge Evaluation via Docker Compose
1. Clone the repository.
2. Run `docker compose up --build` from the repository root (`RailSakshi/`).
3. Access the React web prototype at `http://localhost:3000`.
4. No `.env` file or external AI/Supabase credentials are required. Persistent data (`store.json` and uploaded media) is retained in the `railsakshi_backend_data` Docker volume mapped to `/app/data`.

## 2. Supabase Cloud Setup (Optional Production Persistence)
1. Create a Supabase project and obtain `SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY`.
2. Execute [`backend/supabase/schema.sql`](../backend/supabase/schema.sql) in the Supabase SQL Editor.
3. Confirm Row Level Security is enabled on `journeys`, `incidents`, `evidences`, `transcripts`, `analyses`, `reports`, and that bucket `railsakshi-evidence` has `public = false`.

## 3. Production Backend Environment
- Configure `PORT`, `CORS_ALLOWED_ORIGINS`, `REQUIRE_AUTH=true`, `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `OPENAI_API_KEY`, and `GEMINI_API_KEY`.
- Verify `GET /health` reports `storageMode: "supabase_postgres"`.

## 4. Android Release Configuration
1. Host `docs/PRIVACY_POLICY.md` and `docs/TERMS_AND_CONDITIONS.md` on stable HTTPS URLs matching `BuildConfig.PRIVACY_POLICY_URL` / `TERMS_URL`.
2. Set `RAILSAKSHI_API_BASE_URL=https://your-backend-domain/` when building release APKs/AABs.
3. Sign with a release keystore outside version control (`./gradlew assembleRelease` / `bundleRelease`).
