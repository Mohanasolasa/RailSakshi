# Audio Recording Design

## Explicit Consent & Non-Covert Safeguards
- Recording never runs automatically in the background or continuously across a journey.
- Recording starts solely via passenger action in `VendorRecordingScreen` or `PassengerStatementScreen`.
- `AudioRecordingService` runs as an Android `LifecycleService` foreground service (`foregroundServiceType="microphone"`), displaying an ongoing notification while active.
- `BackHandler` blocks accidental back navigation during active recording until the user stops or explicitly confirms discard.

## Technical Format & Isolation
- Format: MPEG-4 container (`.m4a`), AAC encoder, 44.1 kHz sample rate, 96 kbps bitrate.
- Storage: `Context.filesDir/railsakshi/audio/<incidentId>/<prefix>_<timestamp>_<uuid>.m4a`.
- Vendor (`vendor_*`) and passenger (`passenger_*`) recordings are never merged.
- `onTaskRemoved` and `onDestroy` gracefully stop and finalize `MediaRecorder` so partial recordings survive unexpected interruption.
- Real-time `maxAmplitude` polling (`120 ms`) powers `AudioWaveformStrip` and elapsed timer display.
- Playback uses AndroidX Media3 `ExoPlayer` via `AudioPlaybackManager`.
