# RailSakshi Privacy Policy (Draft for Publication Review)

1. **Data Stored Locally**: Journey references (PNR/UTS, train details), explicit passenger-initiated audio recordings, supporting photographs, transcripts, analysis results, and PDF reports stored inside app-private storage (`Context.filesDir/railsakshi/`).
2. **Backup Isolation**: App-private files and the local Room database are excluded from automatic Android OS cloud backups (`allowBackup="false"`).
3. **Cloud Synchronisation**: When configured and connected, structured records and consented evidence files sync over HTTPS to the RailSakshi backend and private Supabase Storage (`public = false`) protected by Row Level Security.
4. **No Secret Recording**: Audio capture occurs solely upon explicit passenger button press with a persistent foreground notification.
5. **Retention & Deletion**: Passengers configure draft retention (30, 90, or 180 days) and can delete any incident and its local media files immediately inside the app.
6. **Public Hosting Requirement**: Before distributing a production APK via Google Play, host this policy at a stable public HTTPS URL matching `BuildConfig.PRIVACY_POLICY_URL`.
