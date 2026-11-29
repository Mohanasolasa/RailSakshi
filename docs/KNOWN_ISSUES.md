# Known Issues and External Integration Dependencies

1. **Authorised Railway PNR / UTS Lookup API Unavailable**:
   - Live passenger name record (PNR) and UTS lookup requires authorised Indian Railways / CRIS / IRCTC partner credentials. Without these credentials, journey registration marks all manually entered or OCR-scanned journeys as `isVerified = false` (`UNVERIFIED`).
2. **Live IRCTC Menu Rates (`https://menurates.irctc.co.in/`)**:
   - The IRCTC menu rates portal does not expose a documented public REST API. RailSakshi does not scrape the portal; instead it embeds a dated static reference tariff (`PriceCatalogSeed`) and outputs `"Price could not be independently verified."` for unlisted or dynamic-fare items.
3. **Server-Side Speech-to-Text (`OPENAI_API_KEY`) & LLM (`GEMINI_API_KEY`)**:
   - Remote transcription (`/api/transcribe`) and remote AI enrichment (`/api/analyze`) require configuring server-side API keys in `backend/.env`. When unconfigured, `/api/transcribe` returns HTTP 503 (`STT_UNCONFIGURED`), original audio remains preserved locally, and `/api/analyze` runs deterministic local intelligence without fabricating AI output.
4. **RailMadad Direct Submission**:
   - RailMadad has no public third-party grievance submission API. RailSakshi prepares the structured summary, PDF dossier, and 139 script for passenger-initiated submission.
5. **Physical Device Hardware Verification Pending**:
   - All 28 Android unit, Room integration, restart-recovery, PDF generation, failure recovery, and Compose UI tests pass via JVM + Robolectric, and `assembleDebug` builds `app/build/outputs/apk/debug/app-debug.apk`. However, live hardware `MediaRecorder`, `CameraX`, runtime permission dialogs, and Android 14/15 `FOREGROUND_SERVICE_MICROPHONE` execution require verification on a physical Android device using [DEVICE_TESTING_CHECKLIST.md](DEVICE_TESTING_CHECKLIST.md).
6. **Workspace Drive Capacity Note**:
   - Drive `P:` has `10.74 GB` total capacity and low free space; `P:\RailSakshi\app\build` was linked via an NTFS directory junction to `C:` scratch storage during build/test execution so `assembleDebug` could complete without disk exhaustion. On machines with normal workspace free space (~500 MB+), no junction is required.
7. **Release Signing & Hosted Legal URLs**:
   - Release APKs (`assembleRelease`) require a signing keystore configured outside Git and public HTTPS hosting for `PRIVACY_POLICY.md` and `TERMS_AND_CONDITIONS.md` matching `BuildConfig.PRIVACY_POLICY_URL` / `TERMS_URL`.
