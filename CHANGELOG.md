# Changelog

All notable changes to RailSakshi are documented in this file.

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
