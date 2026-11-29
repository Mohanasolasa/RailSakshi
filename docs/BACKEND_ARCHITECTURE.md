# Backend Architecture

The backend resides in `backend/` and runs on Node.js (`>=20`) with Express.js.

```mermaid
flowchart TD
    REQ["Incoming HTTP Request"] --> SEC["Helmet + CORS + Express Rate Limit"]
    SEC --> LOG["Safe Request Logger (No PII/Audio Bodies)"]
    LOG --> AUTH["Auth Middleware (Supabase JWT / API Key / Dev Mode)"]
    AUTH --> VAL["Zod Schema Validation / Multer Audio Filter"]
    VAL --> CTRL["Controllers (apiController.js)"]
    CTRL --> REPO["dataStoreRepository.js (Supabase Admin or Dev Memory Fallback)"]
    CTRL --> INT["Integrations (speechService.js, ocrService.js, llmAnalysisService.js)"]
    CTRL --> INTEL["evidenceIntelligenceService.js"]
```

## Design Highlights
- **Zero Client Secrets**: `OPENAI_API_KEY`, `GEMINI_API_KEY`, and `SUPABASE_SERVICE_ROLE_KEY` remain strictly in `backend/.env`.
- **Safe Logging**: `safeLogger.js` records HTTP method, path, status code, and duration only.
- **Honest Degradation**: When external keys are missing, `/api/transcribe` returns `503 STT_UNCONFIGURED`, `/api/ocr` returns `503 OCR_UNCONFIGURED`, and `/api/analyze` returns deterministic local intelligence without fabricating AI output.
