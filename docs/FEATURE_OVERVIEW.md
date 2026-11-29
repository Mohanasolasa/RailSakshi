# Feature Overview

| Module | Capability | Implementation |
| --- | --- | --- |
| Localisation | 6 Indian languages + English | `res/values-*`, `LocaleHelper`, `UserPreferencesRepository` |
| Journey Registration | Voice, Manual, Ticket OCR, Confirmation | `JourneyRegistrationScreen`, `PnrUtsExtractor`, `OcrProcessor` |
| Journey Dashboard | Multi-incident tracking & draft recovery | `JourneyDashboardScreen`, `JourneyViewModel` |
| Audio Engine | Foreground service, waveform, Media3 playback | `AudioRecordingService`, `AudioRecorderController`, `AudioPlaybackManager` |
| Visual Evidence | CameraX capture, gallery import, ML Kit OCR | `SupportingEvidenceScreen`, `OcrProcessor` |
| Speech Recognition | Separate transcripts, original + corrected text | `TranscriptionReviewScreen`, `BackendSpeechTranscriptionService` |
| Intelligence Engine | Extraction, contradictions, price check | `EvidenceIntelligenceEngine`, `PriceVerificationService`, `RunEvidenceAnalysisUseCase` |
| Reporting | Preview, approval gate, Android `PdfDocument` | `IncidentReportScreen`, `IncidentReportGenerator` |
| Complaint Assistance | RailMadad workflow, 139 script & dialer | `ComplaintAssistanceScreen` |
| Offline Sync | Room + WorkManager + duplicate prevention | `RailSakshiDatabase`, `EvidenceSyncWorker`, `NetworkMonitor` |
