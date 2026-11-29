# Offline-First Design

## Local-First Capabilities
All critical passenger documentation steps work offline:
- Language preference (`DataStore`)
- Journey creation & PNR/UTS validation (`Room`)
- Vendor & passenger audio recording and playback (`MediaRecorder` + `Media3`)
- Product & receipt photography (`CameraX` + app-private storage)
- On-device text recognition (`ML Kit Text Recognition`)
- Transcript manual entry/correction (`Room`)
- Deterministic price check, contradiction detection, and PDF export (`PdfDocument`)

## Synchronisation State Machine
Every syncable entity tracks `SyncStatus`:
`LOCAL_ONLY` -> `PENDING_SYNC` -> `UPLOADING` -> `SYNCED` (or `SYNC_FAILED` -> exponential backoff retry).

## Duplicate Upload & Loss Prevention
- `EvidenceSyncWorker` runs as `ExistingWorkPolicy.KEEP` unique work (`railsakshi_evidence_sync`).
- Before uploading, `IncidentRepositoryImpl.syncPendingIncidents()` skips items in `UPLOADING` or `SYNCED` states.
- Backend endpoints perform idempotent `upsert` keyed by client-generated UUIDs.
- Network timeouts or server errors mark `SYNC_FAILED` without deleting local rows or media files.
