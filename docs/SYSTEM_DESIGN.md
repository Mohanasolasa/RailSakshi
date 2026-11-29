# System Design

## Offline Synchronisation Flow

```mermaid
sequenceDiagram
    participant U as Passenger
    participant R as Room DB + Private Files
    participant N as NetworkMonitor
    participant W as EvidenceSyncWorker
    participant B as Express Backend

    U->>R: Record Audio / Capture Photo / Edit Details
    R-->>R: Mark syncStatus = PENDING_SYNC
    N->>W: Connectivity Restored -> Enqueue Unique Work
    W->>R: Fetch PENDING_SYNC / SYNC_FAILED rows
    W->>R: Guard: Skip UPLOADING or SYNCED rows
    W->>R: Set syncStatus = UPLOADING
    W->>B: POST /api/journeys, /api/incidents, /api/reports
    alt HTTP 2xx Success
        B-->>W: { success: true }
        W->>R: Set syncStatus = SYNCED
    else Network / 5xx Failure
        B-->>W: Error / Timeout
        W->>R: Set syncStatus = SYNC_FAILED (preserve local files)
        W-->>W: Exponential Backoff Retry (max 4 attempts)
    end
```

## Evidence Analysis Flow

```mermaid
flowchart LR
    V["Vendor Transcript"] --> E["EvidenceIntelligenceEngine"]
    P["Passenger Transcript + Form"] --> E
    O["Product / Receipt OCR"] --> E
    T["PriceVerificationService (MRP / IRCTC Static Tariff)"] --> E
    E -->|"Contradictions + Missing Info + Deterministic Outcome"| R["RunEvidenceAnalysisUseCase"]
    R -->|"Optional Online Enrichment (Strict JSON Validation)"| L["POST /api/analyze"]
    L -->|"Never Overrides Verified Price"| OUT["Analysis Stored in Room"]
```
