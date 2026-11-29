# Technical Architecture

## System Architecture Diagram

```mermaid
flowchart LR
    subgraph Android["Android App (com.railsakshi.app)"]
        UI["Jetpack Compose UI + Material 3"]
        VM["ViewModels (Session, Journey, IncidentFlow)"]
        ENG["EvidenceIntelligenceEngine + PriceVerificationService"]
        CORE["Core Services (AudioRecordingService, Media3, CameraX, ML Kit OCR, PdfDocument)"]
        ROOM["Room DB (railsakshi.db) + App-Private Storage"]
        WM["WorkManager (EvidenceSyncWorker)"]
        UI --> VM
        VM --> ENG
        VM --> CORE
        VM --> ROOM
        ENG --> ROOM
        CORE --> ROOM
        WM --> ROOM
    end

    subgraph Backend["Node.js + Express Backend (backend/)"]
        API["REST Routes + Zod Validators + Auth/RateLimit"]
        SVC["EvidenceIntelligenceService + STT + OCR + LLM"]
        API --> SVC
    end

    subgraph Cloud["Supabase Cloud"]
        PG["Supabase PostgreSQL (RLS Enabled)"]
        ST["Private Storage Bucket (railsakshi-evidence)"]
    end

    subgraph External["Authorised / External APIs (Server-Side Keys)"]
        WHISPER["OpenAI Audio Transcription API"]
        GEMINI["Google Gemini API"]
    end

    WM -->|"HTTPS Sync"| API
    CORE -->|"Multipart Audio / Analyze"| API
    SVC --> PG
    SVC --> ST
    SVC --> WHISPER
    SVC --> GEMINI
```
