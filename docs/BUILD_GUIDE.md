# Build Guide

## Prerequisites
- JDK 17 or JDK 21 (recommended: Android Studio `jbr-21`).
- Android SDK Platform 35 (`compileSdk 35`, `minSdk 26`).
- Node.js 20+ (for backend).

## Local Configuration
1. Create `local.properties` in the repository root with your local Android SDK path:
   ```properties
   sdk.dir=C\:\\Users\\<user>\\AppData\\Local\\Android\\Sdk
   ```
2. Build and test Android:
   ```bash
   ./gradlew compileDebugKotlin
   ./gradlew testDebugUnitTest
   ./gradlew assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`.

3. Build and test Backend:
   ```bash
   cd backend
   npm install
   npm test
   ```
