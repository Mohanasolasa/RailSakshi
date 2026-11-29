# Build Guide

## Prerequisites
- JDK 17 or JDK 21 (verified with Android Studio `jbr-21.0.11`).
- Android SDK Platform 35 (`compileSdk 35`, `minSdk 26`), Build-Tools `34.0.0` / `36.0.0`.
- Node.js 20+ (verified on Node `v24.19.0`, npm `11.17.0`) for `backend/`.
- At least 500 MB free disk space on the build drive for Gradle intermediates, DEX merging, and APK packaging.

## Local Configuration
1. Create `local.properties` in the repository root with your local Android SDK path (gitignored):
   ```properties
   sdk.dir=C\:\\Users\\<user>\\AppData\\Local\\Android\\Sdk
   ```
2. Optional Gradle property for custom backend base URL (defaults to `http://10.0.2.2:4000/`):
   ```properties
   RAILSAKSHI_API_BASE_URL=https://your-backend.example.com/
   ```
3. Build, test, and package the Android debug APK:
   ```bash
   ./gradlew --no-daemon compileDebugKotlin testDebugUnitTest assembleDebug
   ```
   Verified APK output path:
   `app/build/outputs/apk/debug/app-debug.apk`

   Install onto a connected physical device or emulator with USB debugging enabled:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

4. Build and test Backend:
   ```bash
   cd backend
   npm install
   cp .env.example .env
   npm test
   npm start
   ```
