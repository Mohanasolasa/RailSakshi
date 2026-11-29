# Build Guide

## 1. Docker Quick Start (Web Prototype + Backend)

Launch the React web prototype on `http://localhost:3000` and Express backend without any `.env` file or API keys:

```bash
docker compose up --build
```

To run in detached mode or stop cleanly:

```bash
docker compose up --build -d
docker compose down
```

## 2. Local Web Development (Without Docker)

1. Start the backend (`http://localhost:4000`):
   ```bash
   cd backend
   npm install
   npm test
   npm start
   ```
2. Start the React + Vite frontend (`http://localhost:3000`, proxies `/api` and `/health` to `localhost:4000`):
   ```bash
   cd web
   npm install
   npm test
   npm run dev
   ```
3. Build production web bundle (`web/dist/`):
   ```bash
   cd web
   npm run build
   ```

## 3. Android Application Build

### Prerequisites
- JDK 17 or JDK 21 (verified with Android Studio `jbr-21.0.11`).
- Android SDK Platform 35 (`compileSdk 35`, `minSdk 26`), Build-Tools `34.0.0` / `36.0.0`.
- At least 500 MB free disk space on the build drive for Gradle intermediates, DEX merging, and APK packaging.

### Local Configuration & Commands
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
   Verified APK output path: `app/build/outputs/apk/debug/app-debug.apk`
