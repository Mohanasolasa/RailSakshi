# Three-Minute Demonstration Script

## 0:00 - 0:30 | Context & Multilingual First Launch
- Launch **RailSakshi** (`SplashScreen` -> `LanguageSelectionScreen`).
- Select Telugu / Hindi / English and demonstrate instant resource localisation and `OnboardingConsentScreen` explaining explicit recording safeguards.

## 0:30 - 1:05 | Voice Journey Registration & Dashboard
- On `JourneyRegistrationScreen`, trigger `"Welcome to RailSakshi. Please tell me your PNR or UTS ticket number."`
- Speak `"I am travelling with PNR number 1123456789"` (or use ticket photo OCR / manual fallback).
- Highlight the confirmation prompt and explicit `UNVERIFIED MANUAL ENTRY` transparency badge, then open `JourneyDashboardScreen`.

## 1:05 - 1:50 | Offline Audio Evidence & Supporting Photos
- Tap **Report Overcharging Incident**.
- Press **Start Recording** on `VendorRecordingScreen`: point out the foreground notification, elapsed timer, live waveform, and back-navigation guard. Stop and play back the saved `.m4a` via Media3.
- Move to `PassengerStatementScreen`: record an independent passenger statement (never merged with vendor audio), enter item `Rail Neer 1L`, quantity `1`, printed MRP `₹15`, demanded `₹25`, and demonstrate the purchase-refusal toggle.
- On `SupportingEvidenceScreen`, capture or upload a product photo and inspect on-device ML Kit OCR output with mandatory review.

## 1:50 - 2:30 | Transcription, Evidence Intelligence & PDF Report
- Show `TranscriptionReviewScreen` preserving original transcript separately from passenger edits.
- Open `IncidentAnalysisScreen`: highlight evidence completeness, verified MRP vs AI observation separation, contradiction detection, and `"Price could not be independently verified."` safeguard for unlisted items.
- Preview, approve, and export the local A4 PDF on `IncidentReportScreen`.

## 2:30 - 3:00 | Complaint Assistance & Offline Sync Recovery
- Open `ComplaintAssistanceScreen`: demonstrate Option A (RailMadad portal + copied summary + PDF attachment) and Option B (139 Helpline spoken script + dialer launch + manual reference storage).
- Conclude by toggling connectivity to show `EvidenceSyncWorker` queueing offline changes cleanly without duplicating uploads.
