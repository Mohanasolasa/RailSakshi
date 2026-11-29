# Functional Requirements

1. **FR-01 Multilingual Support**: Support Telugu, Hindi, Tamil, Kannada, Malayalam, and English across UI labels, voice prompts, and speech recognition configuration (`SupportedLanguage`).
2. **FR-02 Voice & Manual Journey Registration**: Extract 10-digit PNR and 8-12 char UTS identifiers from natural speech, ticket OCR, or manual input; reject uncertain numbers without guessing; require confirmation.
3. **FR-03 Multi-Incident Journey Management**: Support `ACTIVE`, `ARRIVAL_PENDING`, `COMPLETED`, and `ARCHIVED` statuses without auto-archiving solely on arrival time; support multiple incidents per journey.
4. **FR-04 Explicit Audio Documentation**: Require explicit user action to start/stop vendor recording; display active indicator and elapsed timer; prevent accidental back navigation; preserve recordings on interruption.
5. **FR-05 Independent Passenger Statement**: Record passenger explanation as a distinct audio file linked to the same incident; allow purchase refusal (`purchaseCompleted = false`) and separate `amountDemanded` vs `amountPaid`.
6. **FR-06 Supporting Image & OCR Evidence**: Support CameraX capture, gallery import, and optional skipping; extract OCR text locally and require manual verification.
7. **FR-07 Non-Destructive Transcription Review**: Preserve original recognition output and corrected text in separate columns; allow retry when transcription fails.
8. **FR-08 Evidence Intelligence Engine**: Extract structured transaction data, detect contradictions and missing evidence, verify prices against MRP or static IRCTC tariffs, and classify outcomes neutrally.
9. **FR-09 Report Approval & PDF Export**: Generate structured A4 PDFs stored in app-private storage; require passenger approval prior to complaint assistance.
10. **FR-10 Complaint Assistance**: Provide RailMadad portal workflow, 139 Helpline script + dialer intent, and optional manual complaint reference storage without fabricating submission.
