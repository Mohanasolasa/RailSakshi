# Data Retention Policy

- **Submitted / Approved Incidents**: Retained locally until the passenger explicitly deletes them via `IncidentHistoryScreen`.
- **Unfinished Drafts**: Configurable retention window in `SettingsScreen` (30, 90, or 180 days; default 90 days). `SessionViewModel` and `EvidenceSyncWorker` automatically prune expired non-submitted drafts via `IncidentDao.deleteOldDrafts()`.
- **Cascade Deletion**: Deleting an incident removes all linked `EvidenceEntity`, `TranscriptEntity`, `AnalysisEntity`, and `ReportEntity` database rows and deletes corresponding `.m4a`, `.jpg`, and `.pdf` files via `EvidenceStorageManager.deleteFileSafely()`.
- **Evidence Preservation**: Normal sync retries or transcription failures never trigger deletion.
