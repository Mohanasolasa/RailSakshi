# Android Architecture

RailSakshi follows **MVVM + Clean Architecture** organised into four primary packages under `com.railsakshi.app`:

## Module Diagram

```mermaid
flowchart TD
    P["presentation/ (Compose Screens, Theme Tokens, ViewModels)"]
    N["navigation/ (RailSakshiNavHost, Screen routes)"]
    D["domain/ (Models, Repository Interfaces, PnrUtsExtractor, PriceVerificationService, EvidenceIntelligenceEngine, RunEvidenceAnalysisUseCase)"]
    DA["data/ (Room DB/DAOs/Entities, DataStore Preferences, Retrofit DTOs, RepositoryImpls)"]
    C["core/ (AudioRecordingService, AudioPlaybackManager, OcrProcessor, SpeechRecognitionManager, NetworkMonitor, EvidenceSyncWorker, IncidentReportGenerator, EvidenceStorageManager, SafeLogger)"]
    DI["di/ (DatabaseModule, NetworkModule, RepositoryBindingsModule)"]

    N --> P
    P --> D
    P --> C
    DA --> D
    C --> D
    DI --> DA
    DI --> C
```

## Key Architectural Rules Enforced
- Composables contain zero business logic or database queries.
- Platform services (`MediaRecorder`, `ExoPlayer`, `CameraX`, `ML Kit`, `PdfDocument`, `WorkManager`) live in `core/` and communicate via reactive `StateFlow` or `Result`.
- `domain/usecase/` contains pure Kotlin logic (`PnrUtsExtractor`, `EvidenceIntelligenceEngine`, `PriceVerificationService`) testable on the JVM without Android framework dependencies.
