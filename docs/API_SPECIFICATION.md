# API Specification

Base URL (Emulator Dev): `http://10.0.2.2:4000/`

All responses use a consistent envelope:
```json
{
  "success": true,
  "data": {},
  "error": null,
  "timestamp": "2026-11-27T07:30:00.000Z"
}
```

## Endpoints

| Method | Path | Purpose | Validation / Auth |
| --- | --- | --- | --- |
| `GET` | `/health` | Service status, storage mode, STT/LLM config flags | Public |
| `POST` | `/api/journeys` | Sync local journey record | `journeySyncSchema` (Zod) |
| `GET` | `/api/journeys/:id` | Retrieve journey by UUID | Auth middleware |
| `POST` | `/api/incidents` | Sync local incident record | `incidentSyncSchema` (Zod) |
| `GET` | `/api/incidents/:id` | Retrieve incident by UUID | Auth middleware |
| `POST` | `/api/transcribe` | Multipart audio upload (`.m4a`) -> STT (`OPENAI_API_KEY`) | Multer audio MIME + 25MB limit |
| `POST` | `/api/ocr` | Base64 image OCR fallback (`GEMINI_API_KEY`) | `ocrRequestSchema` (Zod) |
| `POST` | `/api/analyze` | Deterministic + optional Gemini LLM analysis | `analyzeEvidenceRequestSchema` (Zod) |
| `POST` | `/api/reports` | Sync approved report metadata | `reportSyncSchema` (Zod) |
| `GET` | `/api/reports/:id` | Retrieve report metadata by UUID | Auth middleware |
