# Product Specification

## 1. Core Principles
RailSakshi strictly separates seven evidence provenance tiers:
1. Original recorded audio evidence (`VENDOR_AUDIO`, `PASSENGER_AUDIO`).
2. Passenger claims and manual corrections.
3. Vendor statements extracted from vendor audio.
4. Automated OCR-extracted text (explicitly flagged for review).
5. Authoritatively verified information (printed MRP or documented IRCTC tariff records).
6. AI-generated observations (clearly labeled as observations, never findings of guilt).
7. Unverified information (e.g., manual PNR/UTS details without authorised railway API verification).

## 2. Supported Capabilities
- Six-language localisation (`te`, `hi`, `ta`, `kn`, `ml`, `en`).
- Voice and manual PNR/UTS registration plus ticket OCR.
- Multi-incident journey dashboard (`ACTIVE`, `ARRIVAL_PENDING`, `COMPLETED`, `ARCHIVED`).
- Explicit foreground audio recording for vendor interaction and separate passenger statement.
- CameraX and gallery photo capture with ML Kit OCR.
- Separate transcript review preserving original automated output alongside passenger corrections.
- Deterministic + optional server-side LLM Evidence Intelligence Engine.
- Local PDF generation, passenger approval gate, RailMadad portal workflow, and 139 Helpline script.
- Offline-first Room persistence and WorkManager cloud sync.
