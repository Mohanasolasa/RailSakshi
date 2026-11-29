# Known Issues and External Integration Dependencies

1. **Authorised Railway PNR / UTS Lookup API Unavailable**:
   - Live passenger name record (PNR) and UTS lookup requires authorised Indian Railways / CRIS / IRCTC partner credentials. Without these credentials, journey registration marks all manually entered or OCR-scanned journeys as `isVerified = false` (`UNVERIFIED`).
2. **Live IRCTC Menu Rates (`https://menurates.irctc.co.in/`)**:
   - The IRCTC menu rates portal does not expose a documented public REST API. RailSakshi does not scrape the portal; instead it embeds a dated static reference tariff (`PriceCatalogSeed`) and outputs `"Price could not be independently verified."` for unlisted or dynamic-fare items.
3. **Server-Side Speech-to-Text (`OPENAI_API_KEY`) & LLM (`GEMINI_API_KEY`)**:
   - Remote transcription (`/api/transcribe`) and remote AI enrichment (`/api/analyze`) require configuring server-side API keys in `backend/.env`. When unconfigured, `/api/transcribe` returns HTTP 503 (`STT_UNCONFIGURED`), original audio remains preserved locally, and `/api/analyze` runs deterministic local intelligence without fabricating AI output.
4. **RailMadad Direct Submission**:
   - RailMadad has no public third-party grievance submission API. RailSakshi prepares the structured summary, PDF dossier, and 139 script for passenger-initiated submission.
5. **Physical Device Instrumentation Verification**:
   - Unit, Room integration, PDF generation, failure recovery, and Compose UI tests execute via JVM + Robolectric in this environment; hardware microphone (`MediaRecorder`) and physical camera (`CameraX`) capture require verification on a physical Android device or emulator with audio/camera HAL.
