# Non-Functional Requirements

- **NFR-01 Offline Reliability**: Core capture, storage, playback, OCR, deterministic analysis, and PDF export operate with zero network connectivity.
- **NFR-02 Evidence Preservation**: Network failures, transcription failures, or app interruptions never delete original `.m4a` audio, `.jpg` photos, or Room rows.
- **NFR-03 Security & Secrets Hygiene**: Private AI and database credentials reside solely on the backend server; Android `OkHttpClient` logs `BASIC` headers in debug and `NONE` in release, never logging bodies.
- **NFR-04 Accessibility**: Minimum `48dp` interactive targets (`RailSakshiSpacing.minTouchTarget`), high-contrast slate/paper palette, TalkBack `contentDescription` semantics, tabular numerals (`tnum`), and toggleable voice guidance.
- **NFR-05 Performance**: Local-first Room Flow queries return immediately; heavy OCR, PDF generation, and network sync execute off the main thread via Coroutines and WorkManager.
- **NFR-06 Compatibility**: `minSdk = 26` (Android 8.0 Oreo) through `targetSdk = 35` (Android 15).
