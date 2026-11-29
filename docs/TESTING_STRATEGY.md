# Testing Strategy

## Test Pyramid
1. **JVM Unit Tests (`app/src/test`)**:
   - `PnrUtsExtractorTest`: Natural speech digit extraction, spoken word conversion, UTS detection, uncertain digit rejection.
   - `PriceVerificationServiceTest`: Printed MRP precedence, IRCTC static tariff matching, explicit unverified fallback.
   - `EvidenceIntelligenceEngineTest`: Overcharging observation, contradiction detection across OCR/transcripts/claims, missing information reporting, MockWebServer remote AI failure fallback.
   - `OcrParserAndSpeechFailureTest`: Product/MRP/size extraction from OCR text and audio preservation on STT HTTP 503 failure.
2. **Android Integration & Persistence Tests (Robolectric + In-Memory Room + MockWebServer)**:
   - `RoomAndRepositoryIntegrationTest`: Foreign key cascades, separate vendor vs passenger evidence files, separate original vs corrected transcript persistence, draft recovery, sync retry and duplicate upload prevention, deletion cleanup.
   - `IncidentReportGeneratorTest`: Summary formatting, 139 script generation, A4 `PdfDocument` creation verified by `%PDF-` header.
3. **Jetpack Compose UI Tests (Robolectric + Compose Test Rule)**:
   - `RailSakshiUiTest`: Language selection across 6 languages, onboarding consent gate, active recording indicator/stop button, transcript correction save, report approval gate, RailMadad/139 complaint assistance.
4. **Backend API Tests (`backend/tests/api.test.js`)**:
   - Live HTTP requests against Express app using Node's `node:test` runner covering `/health`, `/api/journeys`, `/api/incidents`, `/api/analyze`, `/api/transcribe`, `/api/reports`, and Zod validation errors.
