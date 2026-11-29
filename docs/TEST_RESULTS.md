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
Outcome: **PASSED (8 / 8 tests, 0 failures, 0 skipped)**

- `GET /health` service status & configuration flags: **PASS**
- `POST /api/journeys` & `GET /api/journeys/:id`: **PASS**
- `POST /api/journeys` invalid UUID rejection (`400 VALIDATION_ERROR`): **PASS**
- `POST /api/incidents` & `GET /api/incidents/:id`: **PASS**
- `POST /api/analyze` overcharging + contradiction detection: **PASS**
- `POST /api/analyze` unverified price classification (`UNABLE_TO_VERIFY_PRICE`): **PASS**
- `POST /api/transcribe` explicit `503 STT_UNCONFIGURED` when `OPENAI_API_KEY` absent: **PASS**
- `POST /api/reports` & `GET /api/reports/:id`: **PASS**

## 4. Physical Device / Hardware Status
- **Not Yet Executed**: Hardware microphone (`MediaRecorder`), `CameraX` camera capture, Android 14/15 runtime foreground service behavior, and `connectedDebugAndroidTest` have not yet been executed on a physical device. See [DEVICE_TESTING_CHECKLIST.md](DEVICE_TESTING_CHECKLIST.md).
