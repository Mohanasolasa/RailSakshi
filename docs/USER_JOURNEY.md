# User Journey

## End-to-End Passenger Flow
1. **Splash & Session Restoration**: `SplashScreen` seeds the static IRCTC price catalog, ensures a client device UUID, applies the stored locale, cleans up expired non-submitted drafts, and routes to Language Selection, Consent, Journey Registration, or the active Journey Dashboard.
2. **Language Selection**: Passenger selects Telugu, Hindi, Tamil, Kannada, Malayalam, or English (`DataStore` + `AppCompatDelegate`).
3. **Onboarding & Consent**: Passenger reviews explicit recording safeguards and non-affiliation notice before continuing.
4. **Journey Registration**: Voice prompt asks for PNR or UTS ticket number; passenger speaks naturally, scans a ticket photo (ML Kit OCR), or types manually. `PnrUtsExtractor` validates digits without guessing and requires explicit confirmation.
5. **Journey Dashboard**: Displays journey card (honestly marked `UNVERIFIED` without an authorised railway API), status controls (`ACTIVE`, `ARRIVAL_PENDING`, `COMPLETED`, `ARCHIVED`), draft recovery banner, and a prominent `Report Overcharging Incident` CTA.
6. **Vendor Conversation Recording**: Passenger explicitly starts/stops foreground recording (`AudioRecordingService`). Live timer, waveform, notification indicator, and back-navigation guard prevent accidental loss. Audio plays back via Media3.
7. **Independent Passenger Statement**: Separate prompt asks `"Please explain what happened in your own words."` Saved as a separate `.m4a` file alongside product, quantity, printed MRP, amount demanded, amount paid, and purchase-refusal toggle.
8. **Supporting Evidence (CameraX & OCR)**: Passenger captures or imports product/receipt images. ML Kit extracts probable MRP, brand, and package size for mandatory manual review.
9. **Transcription Review**: Separate cards show vendor and passenger audio playback, original automated transcripts, uncertainty notes, and editable passenger-corrected text.
10. **Evidence Intelligence Analysis**: `EvidenceIntelligenceEngine` reconciles facts, detects contradictions and missing items, checks MRP/tariff prices, and requires passenger review before report creation.
11. **Incident Report & PDF Export**: Passenger reviews/edits the structured summary, approves it explicitly, and generates/shares a local A4 PDF.
12. **Complaint Assistance**: Passenger opens RailMadad with copied summary + PDF or dials `139` using the tailored spoken script, optionally saving their official complaint reference number.
