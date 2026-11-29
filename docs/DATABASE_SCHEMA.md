# Database Schema

## Local Room Database (`railsakshi.db`, Schema v1)

```mermaid
erDiagram
    JOURNEYS ||--o{ INCIDENTS : "has many"
    INCIDENTS ||--o{ EVIDENCES : "has many"
    INCIDENTS ||--o{ TRANSCRIPTS : "has many"
    EVIDENCES ||--o| TRANSCRIPTS : "transcribed by"
    INCIDENTS ||--o| ANALYSES : "analyzed in"
    INCIDENTS ||--o| REPORTS : "documented by"
    PRICE_RECORDS {
        string id PK
        string normalizedKey UK
        double applicablePrice
        string source
        string effectiveDate
        string verificationStatus
    }
```

## Tables & Foreign Keys
- `journeys`: `id` (UUID PK), `journeyType`, `identifier`, `trainNumber`, `trainName`, `source`, `destination`, `journeyDate`, `status`, `isVerified`, `syncStatus`, `createdAt`, `updatedAt`.
- `incidents`: `id` (UUID PK), `journeyId` (FK -> `journeys.id` ON DELETE CASCADE), `productName`, `brand`, `packageSize`, `quantity`, `printedMrp`, `amountDemanded`, `amountPaid`, `purchaseCompleted`, `status`, `syncStatus`, `complaintReference`, `createdAt`, `updatedAt`.
- `evidences`: `id` (UUID PK), `incidentId` (FK -> `incidents.id` ON DELETE CASCADE), `evidenceType`, `localFilePath`, `remoteFilePath`, `mimeType`, `fileSize`, `ocrRawText`, `ocrExtractedJson`, `syncStatus`, `createdAt`.
- `transcripts`: `id` (UUID PK), `incidentId` (FK), `evidenceId` (FK unique), `transcriptType`, `language`, `originalText`, `correctedText`, `uncertaintyNote`, `state`, `createdAt`.
- `analyses`: `id` (UUID PK), `incidentId` (FK unique), `extractedData` (JSON), `contradictions` (JSON), `missingInformation` (JSON), `findings`, `outcome`, `verificationStatus`, `applicableUnitPrice`, `priceSource`, `priceEffectiveDate`, `isAiEnriched`, `passengerReviewed`, `createdAt`.
- `reports`: `id` (UUID PK), `incidentId` (FK unique), `localFilePath`, `remoteFilePath`, `complaintSummary`, `helplineScript`, `passengerApproved`, `createdAt`.
- `price_records`: Authoritative static IRCTC menu tariff reference table seeded on startup (`PriceCatalogSeed`).

## Cloud Supabase Schema (`backend/supabase/schema.sql`)
Mirrors the relational model in PostgreSQL with `user_id` ownership columns, Row Level Security (`auth.uid() = user_id`), and a non-public `railsakshi-evidence` storage bucket.
