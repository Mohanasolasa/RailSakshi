# Contributing to RailSakshi

Thank you for contributing to RailSakshi.

## Core Product Principles
1. **Evidence Integrity**: Never silently overwrite original audio files, photographs, or automated recognition transcripts.
2. **No Fabrication**: Never fabricate railway PNR lookups, official IRCTC menu rates, complaint reference numbers, or confidence percentages.
3. **Neutrality**: RailSakshi is an evidence-assistance tool, not an adjudicator. Never label any party guilty.
4. **Offline-First**: Every core documentation workflow (journey entry, audio recording, playback, photos, local OCR, transcript correction, draft report) must work without internet access.
5. **Security**: Never commit API keys, `.env` files, or passenger audio/image samples.

## Development Workflow
1. Fork and create a branch from `main`.
2. Ensure Android changes compile (`./gradlew compileDebugKotlin`) and pass unit/UI tests (`./gradlew testDebugUnitTest`).
3. Ensure backend changes pass API tests (`cd backend && npm test`).
4. Update relevant documentation in `docs/` including `docs/IMPLEMENTATION_STATUS.md` and `CHANGELOG.md`.
5. Submit a pull request describing the verified test output.
