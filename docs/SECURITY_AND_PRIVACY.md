# Security and Privacy

## Android Security Controls
- **App-Private Media**: Audio, images, and PDFs reside inside `Context.filesDir/railsakshi/`, inaccessible to other apps or public media scanners.
- **OS Backup Exclusion**: `data_extraction_rules.xml` and `backup_rules.xml` exclude `railsakshi/` files and Room databases from automatic cloud backup/transfer.
- **Safe Logging**: `SafeLogger` suppresses debug logs in release builds and never logs transcripts, audio payloads, or PNR/UTS identifiers.
- **Network Security**: `network_security_config.xml` enforces HTTPS (`cleartextTrafficPermitted="false"`) globally, permitting cleartext strictly for local development hosts (`10.0.2.2`, `localhost`, `127.0.0.1`).
- **No Embedded AI Secrets**: `BuildConfig` contains zero AI/Supabase secret keys.

## Backend Security Controls
- `helmet()` security headers, strict CORS origin allowlist, and `express-rate-limit`.
- Zod validation on all JSON payloads and Multer MIME/size (`25 MB`) validation on audio uploads.
- Supabase Row Level Security (`auth.uid() = user_id`) across all tables and private storage bucket (`public = false`).
