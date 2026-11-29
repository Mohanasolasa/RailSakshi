# Changelog

All notable changes to RailSakshi are documented in this file.

## [1.1.0] - 2026-11-29

### Added
- React + Vite Round 2 Web Prototype (`web/`) exposing all 7 RailSakshi workflow screens on port `3000`: Dashboard, Journey Registration, Vendor Recording, Passenger Statement, Product Evidence, Analysis, and Report with downloadable pure-JS PDF 1.4 generation.
- Persistent file-backed JSON + media store (`DATA_DIR`) in `backend/` plus list, bundle, patch, evidence upload/stream/delete, and transcript endpoints while preserving all existing Android API contracts.
- Containerization deliverables: `web/Dockerfile`, `web/nginx.conf`, `backend/Dockerfile`, `.dockerignore` files, and `docker-compose.yml` running without external API credentials.
- Vitest + React Testing Library test suite (`web/src/test/App.test.jsx`) and extended backend tests (`backend/tests/api.test.js`).

## [1.0.0] - 2026-11-27

### Added
- Complete Android application (`com.railsakshi.app`) using Kotlin, Jetpack Compose, Material 3, Hilt, Room, DataStore, WorkManager, CameraX, ML Kit Text Recognition, Media3 ExoPlayer, and Retrofit/OkHttp.
- Multilingual localisation across Telugu (`te`), Hindi (`hi`), Tamil (`ta`), Kannada (`kn`), Malayalam (`ml`), and English (`en`), including voice guidance prompts via Android `TextToSpeech` and `SpeechRecognizer`.
- Voice-based and manual PNR/UTS journey registration with ticket OCR extraction and explicit unverified status labeling.
- Explicit passenger-initiated foreground `AudioRecordingService` for separate vendor conversation and passenger statement `.m4a` recordings, waveform metering, interruption recovery, and Media3 playback.
- CameraX capture and gallery import with on-device ML Kit OCR extraction and mandatory passenger review.
- Deterministic `EvidenceIntelligenceEngine` with contradiction detection, missing information detection, static IRCTC tariff/MRP price verification, and optional server-side LLM enrichment.
- Multi-page Android `PdfDocument` report generation, passenger approval gate, RailMadad portal workflow, and 139 Helpline script + dialler launch.
- Node.js + Express REST backend (`backend/`) with Zod validation, rate limiting, safe logging, Supabase PostgreSQL schema + RLS (`backend/supabase/schema.sql`), server-side STT, and Gemini LLM integration interfaces.
- Unit, integration, failure, Compose UI, and backend API test suites.
- Complete product, architecture, security, testing, and deployment documentation in `docs/`.
