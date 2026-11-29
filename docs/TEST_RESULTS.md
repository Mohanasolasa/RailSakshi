# Test Results

All results below were directly executed and observed after the final stabilization and integration edits.

## 1. Android Build & Packaging Verification
Commands:
- `./gradlew --no-daemon compileDebugKotlin testDebugUnitTest assembleDebug --console=plain`

Results:
- `:app:compileDebugKotlin`: **PASSED**
- `:app:assembleDebug`: **PASSED**
- APK Output: `app/build/outputs/apk/debug/app-debug.apk` (`68,407,648` bytes / `65.24 MB`)
- Hilt DI Verification: `RailSakshiApp_HiltComponents.java` includes `RailSakshiApp_GeneratedInjector`, `MainActivity_GeneratedInjector`, `AudioRecordingService_GeneratedInjector`, and all ViewModel/Worker bindings via `kapt`.

## 2. Android Unit, Integration, Restart-Recovery & Compose UI Tests
Command: `./gradlew --no-daemon testDebugUnitTest --console=plain`  
Outcome: **PASSED (28 / 28 tests, 0 failures, 0 errors, 0 skipped)**

| Test Suite | Tests | Failures | Errors | Skipped | Scope Verified |
| --- | --- | --- | --- | --- | --- |
| `PnrUtsExtractorTest` | 5 | 0 | 0 | 0 | Natural speech PNR/UTS extraction, spoken number words, uncertain digit rejection, manual validation |
| `PriceVerificationServiceTest` | 3 | 0 | 0 | 0 | Printed MRP precedence, static IRCTC tariff matching, `"Price could not be independently verified."` fallback |
| `EvidenceIntelligenceEngineTest` | 4 | 0 | 0 | 0 | Overcharging observation, multi-source contradiction detection, unverified price classification, MockWebServer HTTP 500 AI fallback |
| `OcrParserAndSpeechFailureTest` | 2 | 0 | 0 | 0 | Product/brand/size/MRP OCR text parsing; HTTP 503 STT failure preserving original `.m4a` file |
| `IncidentReportGeneratorTest` | 1 | 0 | 0 | 0 | Complaint summary, 139 script, valid `%PDF-1.4` report file generation |
| `RoomAndRepositoryIntegrationTest` | 5 | 0 | 0 | 0 | Room relational persistence, separate original/corrected transcripts, sync retry & duplicate-upload prevention, cascade file deletion, low-storage rejection, Room DB close/reopen restart recovery |
| `RailSakshiUiTest` | 8 | 0 | 0 | 0 | 6-language picker, consent checkbox gate, dashboard journey display & report trigger, active recording stop UI, transcript review preservation, report approval gate, RailMadad/139 reference saving, incident history list |

## 3. Backend API Tests (`backend/`)
Command: `cd backend && npm test` (`node --test tests/*.test.js`)  
Outcome: **PASSED (9 / 9 tests, 0 failures, 0 skipped)**

- `GET /health` service status & configuration flags: **PASS**
- `POST /api/journeys` & `GET /api/journeys/:id`: **PASS**
- `POST /api/journeys` invalid UUID rejection (`400 VALIDATION_ERROR`): **PASS**
- `POST /api/incidents` & `GET /api/incidents/:id`: **PASS**
- `POST /api/analyze` overcharging + contradiction detection: **PASS**
- `POST /api/analyze` unverified price classification (`UNABLE_TO_VERIFY_PRICE`): **PASS**
- `POST /api/transcribe` explicit `503 STT_UNCONFIGURED` when `OPENAI_API_KEY` absent: **PASS**
- `POST /api/reports` & `GET /api/reports/:id`: **PASS**
- `GET /api/journeys`, `PATCH /api/incidents/:id`, `POST /api/transcripts`, `POST /api/evidence`, and `GET /api/incidents/:id/bundle`: **PASS**

## 4. React Web Prototype Tests & Production Build (`web/`)
Commands:
- `cd web && npm test` (`vitest run`)
- `cd web && npm run build` (`vite build`)

Results:
- **Vitest Unit & Component Tests**: **PASSED (6 / 6 tests, 0 failures)** in `src/test/App.test.jsx`:
  - PNR/UTS digit validation without guessing (`validateIdentifier`)
  - Dashboard clean empty-state load without API keys
  - Journey Registration invalid PNR rejection & `UNVERIFIED MANUAL ENTRY` labeling
  - AudioRecorderPanel graceful fallback when browser `MediaRecorder` is unavailable
  - Analysis page deterministic finding display (`POTENTIAL_OVERCHARGING`, price difference, `Deterministic / Manual Analysis` label)
  - Report page approval gate & valid `%PDF-` 1.4 byte generation (`buildPdfDocumentBytes`)
- **Vite Production Build**: **PASSED** (`1601` modules transformed, `dist/index.html`, CSS `6.42 kB`, JS `251.01 kB`).
- **Live Port 3000 Proxy & End-to-End API Verification**: Started `backend/src/server.js` (`PORT=4000`, `DATA_DIR` temp dir, zero API keys) and `vite preview --port 3000`, verified HTTP `200` on `/`, `/health` (`local_file_store`, `sttConfigured: false`, `llmConfigured: false`), `POST /api/journeys` (`201`), invalid input (`400`), `POST /api/incidents` (`201`), `POST /api/analyze` (`200 POTENTIAL_OVERCHARGING`), `POST /api/reports` (`201`), and `GET /api/incidents/:id/bundle` (`200`).

## 5. Docker & Hardware Status
- **Docker Daemon & WSL 2 Verification**: **PASSED** (`Docker Desktop 4.97.0 (244584)`, `Engine 29.9.2`, `Docker Compose v5.6.1`, context `desktop-linux`, WSL 2 `docker-desktop` `Running`, pipe `\\.\pipe\dockerDesktopLinuxEngine` active).
- `docker compose config -q`: **PASSED** (`docker-compose.yml` validated cleanly).
- `docker compose up --build -d`: **PASSED**
  - Built `railsakshi-backend:latest` and `railsakshi-web:latest` (multi-stage Vite build inside container: `1601` modules, `dist/index.html 0.43 kB`, CSS `6.42 kB`, JS `251.01 kB`).
  - Containers healthy: `railsakshi-backend` (`0.0.0.0:4000->4000/tcp`, `(healthy)`) and `railsakshi-web` (`0.0.0.0:3000->80/tcp`, `(healthy)`).
- **Live Container HTTP & End-to-End API Checks (`http://localhost:3000`)**: **PASSED**
  - `GET /` -> `200` (RailSakshi web UI)
  - `GET /health` -> `200` (`status: healthy`, `storageMode: local_file_store`, `sttConfigured: false`, `llmConfigured: false`)
  - `POST /api/journeys` invalid UUID/payload -> `400`, valid journey -> `201`
  - `POST /api/incidents` -> `201`, `POST /api/evidence` (JPEG upload) -> `201`, `POST /api/transcripts` -> `201`
  - `POST /api/analyze` -> `200` (`POTENTIAL_OVERCHARGING`, difference `10`), `POST /api/reports` (`passengerApproved: true`) -> `201`
- **Volume Persistence Across Container Restart (`docker compose restart backend`)**: **PASSED**
  - `GET /api/incidents/:id/bundle` -> `200` (`POTENTIAL_OVERCHARGING`, `1123456789`, `25`, `1` evidence, `1` transcript, `true`) and `GET /api/evidence/:id/file` -> `200` verified against `railsakshi_railsakshi_backend_data`.
  - Logs (`docker compose logs backend web`): Clean Nginx `1.27.5` and structured JSON backend logs with zero runtime errors (non-fatal `@supabase/supabase-js` notice recommending Node.js 22+ on `node:20-alpine`).
- **Physical Device / Browser Hardware Status**: Hardware microphone (`MediaRecorder`), `CameraX` / browser webcam capture, Android 14/15 foreground service behavior, and `connectedDebugAndroidTest` have not yet been executed on physical hardware. See [DEVICE_TESTING_CHECKLIST.md](DEVICE_TESTING_CHECKLIST.md).
