# RailSakshi

**Every Passenger Deserves Fair Service.**

RailSakshi is an offline-first, multilingual Android evidence-assistance application and supporting backend that helps Indian railway passengers document, verify, and report possible railway catering overcharging.

> **Disclaimer**: RailSakshi is an independent passenger evidence-assistance platform. It is not affiliated with Indian Railways, IRCTC, or RailMadad, and does not adjudicate disputes or declare any vendor guilty.

---

## Problem Being Solved

Indian railway passengers frequently face demands above printed MRP or applicable railway catering tariffs, yet incidents go unreported because passengers lack organised evidence, are unsure of applicable rates, receive no bills, or hesitate to confront vendors. RailSakshi simplifies structured evidence collection while preserving original audio, photos, and transcripts separately.

## Key Features

- **Multilingual Voice-First UX**: Supports Telugu, Hindi, Tamil, Kannada, Malayalam, and English using Android resource localisation (`values-*`), `AppCompatDelegate` locale switching, `TextToSpeech` prompts, and `SpeechRecognizer`.
- **Voice & Manual Journey Registration**: Extracts 10-digit PNR or 8-12 character UTS ticket numbers from natural speech, manual entry, or ticket photo OCR, never guessing missing digits and clearly marking manual entries unverified without an authorised railway API.
- **Explicit Audio Evidence Recording**: Foreground `AudioRecordingService` records vendor interaction and independent passenger statements as separate `.m4a` files in app-private storage, with live elapsed timer, amplitude waveform, back-navigation guard, discard confirmation, and Media3 playback.
- **CameraX + On-Device ML Kit OCR**: Captures product and receipt photographs, extracts product name, brand, package size, and printed MRP locally, and requires passenger verification.
- **Evidence Intelligence Engine**: Deterministic reconciliation engine (plus optional server-side LLM enrichment) that extracts structured transaction facts, detects contradictions and missing information, checks printed MRP or static IRCTC menu tariffs, and classifies findings neutrally without fabricating prices.
- **Structured PDF Report & Complaint Assistance**: Generates multi-page local PDF reports, enforces passenger review and approval, prepares RailMadad summaries and 139 Helpline scripts, and stores user-entered official complaint references.
- **Offline-First & Deferred Sync**: Persists all structured records in Room (`railsakshi.db`) and synchronises via WorkManager with duplicate-upload prevention and failure recovery.

## Technology Stack

- **Android**: Kotlin, Jetpack Compose, Material 3, MVVM + Clean Architecture, Hilt, Room, DataStore, WorkManager, Navigation Compose, Retrofit, OkHttp, CameraX, Google ML Kit Text Recognition, Android MediaRecorder (`LifecycleService`), Media3 ExoPlayer, Coil, Gradle Kotlin DSL + Version Catalogs (`minSdk 26`, `targetSdk 35`).
- **Backend**: Node.js, Express.js, Zod validation, Multer, Helmet, Express Rate Limit, Supabase PostgreSQL (with RLS) and private Supabase Storage, server-side STT (OpenAI Whisper interface) and LLM analysis (Gemini API interface).

## Architecture Overview

```
Android App (com.railsakshi.app)
 ├── presentation/   (Compose Screens, Theme Tokens, ViewModels)
 ├── navigation/     (Navigation Compose Graph)
 ├── domain/         (Models, Repositories, PnrUtsExtractor, PriceVerificationService, EvidenceIntelligenceEngine)
 ├── data/           (Room Entities/DAOs, DataStore, Retrofit DTOs, Repository Implementations)
 └── core/           (AudioRecordingService, AudioPlaybackManager, OcrProcessor, Speech, NetworkMonitor, WorkManager, PdfReportGenerator, Storage)
        │ HTTPS REST (/api/*)
        ▼
Node.js Express Backend (backend/)
 ├── routes & controllers -> validators (Zod) -> services & integrations (STT / Gemini LLM)
 └── Supabase PostgreSQL + Private Storage Bucket (RLS enforced)
```

Detailed diagrams and module breakdowns are in [docs/TECHNICAL_ARCHITECTURE.md](docs/TECHNICAL_ARCHITECTURE.md).

## Supported Languages

1. Telugu (`te`)
2. Hindi (`hi`)
3. Tamil (`ta`)
4. Kannada (`kn`)
5. Malayalam (`ml`)
6. English (`en`)

## Offline Capabilities

All core passenger protection flows operate offline: language selection, onboarding consent, journey registration, incident creation, vendor audio recording, passenger statement recording, Media3 playback, CameraX photos, gallery upload, on-device ML Kit OCR, transcript correction, deterministic price/contradiction analysis, PDF generation, and incident history. Remote server transcription, AI-enriched analysis, and cloud backup sync automatically via WorkManager when connectivity returns.

## Setup & Build Instructions

### Docker Quick Start (Round 2 Web Prototype)

No `.env` file or external API keys (OpenAI, Gemini, Supabase) are required to run the web prototype locally:

```bash
git clone <repository-url>
cd RailSakshi
docker compose up --build
```

Open `http://localhost:3000` in your browser. Nginx serves the React web application on port `3000` and proxies `/api/*` and `/health` to the Express backend (`backend:4000`), persisting local records and uploaded media in the `railsakshi_backend_data` volume.

### Prerequisites
- Android Studio Ladybug+ / JDK 17 or 21 (`jbr-21`)
- Android SDK 35 (`minSdk 26`)
- Node.js 20+ (for backend and web dev)
- Docker & Docker Compose v2+ (for containerized web prototype)

### Android App Build
1. Set `sdk.dir` in `local.properties` (excluded from Git).
2. Optional backend URL override in `gradle.properties`: `RAILSAKSHI_API_BASE_URL=http://10.0.2.2:4000/`.
3. Build and run unit/UI tests:
   ```bash
   ./gradlew compileDebugKotlin
   ./gradlew testDebugUnitTest
   ./gradlew assembleDebug
   ```

### Backend & Database Setup
1. Copy `.env.example` to `backend/.env` and configure `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `OPENAI_API_KEY`, and `GEMINI_API_KEY` (never place these keys in the Android app).
2. Run `backend/supabase/schema.sql` in your Supabase SQL Editor to create tables, RLS policies, and the private `railsakshi-evidence` storage bucket.
3. Install dependencies and start:
   ```bash
   cd backend
   npm install
   npm start
   ```

## Environment Variables
See [.env.example](.env.example) and [backend/.env.example](backend/.env.example) for all configuration keys.

## API Configuration
Base URL defaults to `http://10.0.2.2:4000/` for Android emulator development. See [docs/API_SPECIFICATION.md](docs/API_SPECIFICATION.md) for endpoints (`POST/GET /api/journeys`, `POST/GET /api/incidents`, `POST /api/transcribe`, `POST /api/ocr`, `POST /api/analyze`, `POST/GET /api/reports`).

## Testing Instructions
- Android compile, tests, and debug APK build:
  ```bash
  ./gradlew --no-daemon compileDebugKotlin testDebugUnitTest assembleDebug
  ```
- Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
- Web prototype build & tests:
  ```bash
  cd web
  npm install
  npm test
  npm run build
  ```
- Backend API tests: `cd backend && npm test`
- Current test reports: [docs/TEST_RESULTS.md](docs/TEST_RESULTS.md)
- Physical device verification checklist: [docs/DEVICE_TESTING_CHECKLIST.md](docs/DEVICE_TESTING_CHECKLIST.md)

## Known Limitations
- **Live PNR / UTS Verification**: Authorised Indian Railways / IRCTC PNR APIs are not publicly open; manual/voice entries are honestly marked `UNVERIFIED`.
- **Live IRCTC Menu Rates**: `https://menurates.irctc.co.in/` provides no public API; RailSakshi bundles a documented static reference tariff for standard Mail/Express items and displays `"Price could not be independently verified."` for unknown items.
- **RailMadad Auto-Submission**: RailMadad has no public third-party submission API; RailSakshi prepares the summary, PDF, and 139 script for passenger-initiated submission.
- **Server STT / LLM**: Requires configuring `OPENAI_API_KEY` and `GEMINI_API_KEY` on the backend server.
- **Physical Device Testing**: All 28 Android unit/integration/UI tests and 8 backend tests pass; physical handset testing (microphone, camera, Android 14/15 foreground service) remains to be executed using [docs/DEVICE_TESTING_CHECKLIST.md](docs/DEVICE_TESTING_CHECKLIST.md).

## Privacy & Security
- Recording starts only on explicit user button press with an active foreground notification.
- Vendor and passenger audio files are stored separately in app-private storage (`Context.filesDir/railsakshi/`) and excluded from OS backups.
- See [docs/SECURITY_AND_PRIVACY.md](docs/SECURITY_AND_PRIVACY.md), [docs/PRIVACY_POLICY.md](docs/PRIVACY_POLICY.md), and [docs/TERMS_AND_CONDITIONS.md](docs/TERMS_AND_CONDITIONS.md).
