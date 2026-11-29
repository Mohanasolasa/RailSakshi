# Demonstration Script

## Part A: Round 2 Web Prototype (`http://localhost:3000`)

1. **Launch Stack**: Run `docker compose up --build` (zero API keys required) and open `http://localhost:3000`.
2. **Dashboard (`/`)**: Show RailSakshi branding, `API Connected` badge, `Deterministic / Manual Mode` notice, and empty state. Click **Register Journey**.
3. **Journey Registration (`/journey/new`)**: Select PNR (`1123456789`), enter Train `12951`, `MMCT` to `NDLS`, highlight the `UNVERIFIED MANUAL ENTRY` badge and notice that no live railway API is fabricated, then save.
4. **Vendor Recording (`/incidents/:id/vendor-recording`)**: Request microphone permission, start recording via browser `MediaRecorder`, show active badge + live timer, stop and play back audio, and demonstrate manual transcript fallback when `OPENAI_API_KEY` is unconfigured.
5. **Passenger Statement (`/incidents/:id/passenger-statement`)**: Record a separate passenger explanation and enter written statement text.
6. **Product Evidence (`/incidents/:id/product-evidence`)**: Upload or capture a product photo, enter `Rail Neer` (`1L`), quantity `1`, printed MRP `Rs. 15`, amount demanded `Rs. 25`, amount paid `Rs. 25`.
7. **Analysis (`/incidents/:id/analysis`)**: Show `POTENTIAL_OVERCHARGING`, Rs. `10` difference, `VERIFIED_MRP`, evidence completeness score, contradictions (if any), and explicit `Deterministic / Manual Analysis` label.
8. **Report (`/incidents/:id/report`)**: Review verification limitations, check the explicit passenger approval box, download the generated `.pdf` file, copy the RailMadad summary, review the 139 Helpline script, and optionally store a complaint reference.

## Part B: Native Android App (`com.railsakshi.app`)
1. Launch `RailSakshi` -> select Telugu / Hindi / Tamil / Kannada / Malayalam / English -> accept Recording & Evidence Consent.
2. Register journey via voice prompt (`"Welcome to RailSakshi. Please tell me your PNR or UTS ticket number."`), manual fallback, or ticket OCR.
3. Record vendor interaction (foreground microphone service + waveform + Media3 playback) and separate passenger statement, capture product photo with ML Kit OCR, run deterministic/AI analysis, approve and export A4 PDF, and open RailMadad / 139 Helpline assistance.
