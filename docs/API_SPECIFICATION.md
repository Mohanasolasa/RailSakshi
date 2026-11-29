# API Specification

Base URLs:
- Web Prototype (via Nginx / Vite proxy): `http://localhost:3000/`
- Direct Backend Dev: `http://localhost:4000/`
- Android Emulator Dev: `http://10.0.2.2:4000/`

All JSON responses use a consistent envelope:
```json
{
  "success": true,
  "data": {},
  "error": null,
  "timestamp": "2026-11-29T14:50:00.000Z"
}
```

## Endpoints

| Method | Path | Purpose | Validation / Auth |
| --- | --- | --- | --- |
| `GET` | `/health` | Service status, storage mode (`local_file_store` / `supabase_postgres`), STT/LLM config flags | Public |
| `GET` | `/api/journeys` | List saved journeys sorted by `updatedAt` | Auth middleware |
| `POST` | `/api/journeys` | Create or sync journey record | `journeySyncSchema` (Zod) |
| `GET` | `/api/journeys/:id` | Retrieve journey by UUID | Auth middleware |
| `GET` | `/api/incidents` | List incidents (optional `?journeyId=`) | Auth middleware |
| `POST` | `/api/incidents` | Create or sync incident record | `incidentSyncSchema` (Zod) |
| `GET` | `/api/incidents/:id` | Retrieve incident by UUID | Auth middleware |
| `PATCH` | `/api/incidents/:id` | Update product, MRP, demanded/paid amounts, purchase status, complaint reference | `incidentPatchSchema` (Zod) |
| `GET` | `/api/incidents/:id/bundle` | Retrieve journey, incident, evidences, transcripts, analysis, and report together | Auth middleware |
| `POST` | `/api/evidence` | Upload audio/image evidence (`multipart/form-data`) into local persistent volume or Supabase Storage | `evidenceUploadMiddleware` (25MB max) |
| `GET` | `/api/evidence/:id/file` | Stream stored local evidence media file safely | Auth middleware |
| `DELETE` | `/api/evidence/:id` | Delete evidence item and linked audio file | Auth middleware |
| `POST` | `/api/transcripts` | Save or correct vendor/passenger transcript preserving `originalText` | `transcriptUpsertSchema` (Zod) |
| `POST` | `/api/transcribe` | Multipart audio upload -> STT (`OPENAI_API_KEY`); returns `503 STT_UNCONFIGURED` if unconfigured | Multer audio MIME + 25MB limit |
| `POST` | `/api/ocr` | Base64 image OCR fallback (`GEMINI_API_KEY`); returns `503 OCR_UNCONFIGURED` if unconfigured | `ocrRequestSchema` (Zod) |
| `POST` | `/api/analyze` | Deterministic + optional Gemini LLM analysis, price difference, completeness, contradictions | `analyzeEvidenceRequestSchema` (Zod) |
| `POST` | `/api/reports` | Save passenger-approved report metadata | `reportSyncSchema` (Zod) |
| `GET` | `/api/reports/:id` | Retrieve report metadata by UUID | Auth middleware |
