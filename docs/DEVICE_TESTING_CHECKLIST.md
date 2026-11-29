# Physical Android Device Testing Checklist

This checklist covers all hardware, OS-lifecycle, permission, and end-to-end acceptance workflows that **must be executed on a physical Android device** (Android 8.0 Oreo API 26 through Android 15 API 35) before production release. None of these hardware steps are marked passed until verified on an actual handset.

## 1. Permissions & Android 14/15 Compliance
- [ ] **Microphone Permission (`RECORD_AUDIO`)**: Deny once -> verify graceful inline error and manual/photo continuation without crash. Grant -> verify recording starts immediately.
- [ ] **Notification Permission (`POST_NOTIFICATIONS`, Android 13+)**: Grant -> verify ongoing foreground notification (`RailSakshi Recording Active`) appears whenever vendor or passenger recording is active. Deny -> verify audio recording still functions without crashing.
- [ ] **Foreground Service Type (`FOREGROUND_SERVICE_MICROPHONE`)**: On Android 14/15 device, verify `AudioRecordingService` starts with `ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE` without `SecurityException` or `MissingForegroundServiceTypeException`.
- [ ] **Camera Permission (`CAMERA`)**: Deny -> verify fallback to gallery image picker or skip works cleanly. Grant -> verify CameraX live preview binds cleanly and shutter saves `.jpg` into `Context.filesDir/railsakshi/images/`.

## 2. Audio Engine & Lifecycle Resilience
- [ ] **Vendor Conversation Recording**: Start -> confirm timer increments, live waveform animates, and `Back` press is blocked with warning while active. Stop -> confirm `.m4a` plays cleanly via Media3 `ExoPlayer`.
- [ ] **App Interruption / Backgrounding**: Press Home or lock screen for 10 seconds during active recording -> confirm foreground notification keeps recording alive; swipe app from Recents -> verify `onTaskRemoved` finalizes `.m4a` file safely without corruption.
- [ ] **Discard Confirmation**: Confirm discarding active or saved recording deletes the `.m4a` file and leaves original database state clean.
- [ ] **Independent Passenger Statement**: Record separate passenger audio -> verify both vendor and passenger playback bars play distinct files independently.

## 3. CameraX, On-Device ML Kit OCR & Multilingual Speech
- [ ] **Product MRP Photo & OCR**: Photograph a packaged Rail Neer bottle or snack -> verify ML Kit extracts text offline and `OCR EXTRACTED - REVIEW` fields are editable.
- [ ] **Ticket Photo OCR & Voice PNR**: Speak `"I am travelling with PNR number 1123456789"` in English/Hindi/Telugu/Tamil/Kannada/Malayalam -> verify digit extraction and confirmation step.
- [ ] **TTS Voice Prompts**: Toggle voice guidance in Settings and test prompt playback across supported locales.

## 4. Intelligence Engine, PDF Export & Complaint Assistance
- [ ] **Deterministic Analysis Offline**: Disable Wi-Fi and mobile data -> verify `EvidenceIntelligenceEngine` detects overcharging vs printed MRP or static tariff, flags contradictions, and displays `"Price could not be independently verified."` for unlisted items.
- [ ] **PDF Generation & Share**: Approve report -> tap `Generate and Export PDF` -> verify multi-page PDF opens cleanly in a PDF viewer via `FileProvider`.
- [ ] **RailMadad & 139 Helpline**: Verify `Open RailMadad Portal` launches `https://railmadad.indianrailways.gov.in/...`, `Copy Complaint Summary` copies text, `Dial 139 Railway Helpline` opens Android dialer with `139`, and manual complaint reference saves to history.

## 5. Offline Persistence, Restart Recovery & Sync
- [ ] **Cold Restart Recovery**: Create journey + incident + audio + photo offline -> force close app -> relaunch -> confirm Dashboard and Incident History recover all records and media files intact.
- [ ] **Connectivity Restoration**: Re-enable Wi-Fi/mobile data -> verify `RailSakshiApp` network observer schedules `EvidenceSyncWorker` and transitions `PENDING_SYNC` -> `SYNCED` without duplicate records on backend.
