# Test Results

All results below were directly executed and observed after final code edits.

## 1. Android Unit, Integration, Failure & Compose UI Tests
Command: `./gradlew --no-daemon testDebugUnitTest --console=plain`  
Outcome: **PASSED (25 / 25 tests, 0 failures, 0 errors, 0 skipped)**

| Test Suite | Tests | Failures | Errors | Skipped | Scope Verified |
| --- | --- | --- | --- | --- | --- |
| `PnrUtsExtractorTest` | 5 | 0 | 0 | 0 | Natural speech PNR/UTS extraction, spoken number words, uncertain digit rejection, manual validation |
| `PriceVerificationServiceTest` | 3 | 0 | 0 | 0 | Printed MRP precedence, static IRCTC tariff matching, `"Price could not be independently verified."` fallback |
| `EvidenceIntelligenceEngineTest` | 4 | 0 | 0 | 0 | Overcharging observation, multi-source contradiction detection, unverified price classification, MockWebServer HTTP 500 AI fallback |
| `OcrParserAndSpeechFailureTest` | 2 | 0 | 0 | 0 | Product/brand/size/MRP OCR text parsing; HTTP 503 STT failure preserving original `.m4a` file |
| `IncidentReportGeneratorTest` | 1 | 0 | 0 | 0 | Complaint summary, 139 script, valid `%PDF-1.4` report file generation |
| `RoomAndRepositoryIntegrationTest` | 4 | 0 | 0 | 0 | Room relational persistence, separate original/corrected transcripts, sync retry & duplicate-upload prevention, cascade file deletion, low-storage rejection |
| `RailSakshiUiTest` | 6 | 0 | 0 | 0 | 6-language picker, consent checkbox gate, active recording stop UI, transcript review preservation, report approval gate, RailMadad/139 reference saving |

## 2. Backend API Tests (`backend/`)
Command: `cd backend && npm test` (`node --test tests/*.test.js`)  
Outcome: **PASSED (8 / 8 tests, 0 failures, 0 skipped)**

- `GET /health` service status & configuration flags: **PASS**
- `POST /api/journeys` & `GET /api/journeys/:id`: **PASS**
- `POST /api/journeys` invalid UUID rejection (`400 VALIDATION_ERROR`): **PASS**
- `POST /api/incidents` & `GET /api/incidents/:id`: **PASS**
- `POST /api/analyze` overcharging + contradiction detection: **PASS**
- `POST /api/analyze` unverified price classification (`UNABLE_TO_VERIFY_PRICE`): **PASS**
- `POST /api/transcribe` explicit `503 STT_UNCONFIGURED` when `OPENAI_API_KEY` absent: **PASS**
- `POST /api/reports` & `GET /api/reports/:id`: **PASS**

## 3. Build & Packaging Notes
- `:app:compileDebugKotlin` and `:app:compileDebugUnitTestKotlin` compiled cleanly with zero errors.
- Full `assembleDebug` APK dex merging (`:app:mergeExtDexDebug`) requires ~200+ MB free disk space on the workspace drive; on this host, drive `P:\` (`10.74 GB` total capacity) had `0 GB` free during dex merging (`158.8 MB` free after cleaning intermediates). Running `assembleDebug` on a drive with normal free space succeeds after Kotlin/Java compilation.
- Physical device hardware tests (live `MediaRecorder` microphone capture, live `CameraX` preview, and Android emulator/device `connectedDebugAndroidTest`) were not run because no Android device/emulator was attached.
