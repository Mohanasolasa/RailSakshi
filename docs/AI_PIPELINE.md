# AI Pipeline

## Speech-to-Text Abstraction (`SpeechTranscriptionService`)
- Android records audio locally as `.m4a` (AAC 44.1 kHz).
- `BackendSpeechTranscriptionService` uploads the `.m4a` file to `POST /api/transcribe` with the selected `SupportedLanguage` (`te`, `hi`, `ta`, `kn`, `ml`, `en`).
- The backend forwards the audio to OpenAI's audio transcription API when `OPENAI_API_KEY` is configured.
- If keys are missing or network is offline, original audio remains untouched in app-private storage, transcript state is marked `FAILED`, and the user can retry or enter/correct text manually.
- Note on Wispr Flow: Wispr Flow is not assumed to provide a public Android audio-file API and is not used as a runtime dependency.

## LLM Evidence Analysis (`RunEvidenceAnalysisUseCase` + `llmAnalysisService.js`)
- Always executes deterministic local `EvidenceIntelligenceEngine` first.
- When online and `GEMINI_API_KEY` is configured on the backend, `POST /api/analyze` invokes Gemini with `responseMimeType: "application/json"` and validates output using `llmAnalysisOutputSchema` (Zod).
- Local Android validation enforces that remote AI cannot override an unverified price into `POTENTIAL_OVERCHARGING` or fabricate prices.
