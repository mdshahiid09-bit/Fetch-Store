# Fetch Store

Serverless, open-source Android App Store (`com.fetchstore.shahid.app`) powered by GitHub ("Repo-as-a-Backend") and automated GitHub Actions APK releases.

## Features
- **Play Store + Material 3 Expressive UI:** Featured hero carousel, category filter chips, crisp app cards, natural-aspect screenshots pager, segmented settings groups, and Orion-style 6-tile Quick Toggles.
- **Forced In-App Store Updater:** Automatically checks `mdshahiid09-bit/Fetch-Store` GitHub Releases on launch; when a newer version is released, blocks the UI with a full-screen Forced Update Gate that downloads and installs the new APK inside the app.
- **Foreground Download Service & Notifications:** Real-time download progress notifications with live speed, cancel button, and completion install action.
- **Smart ABI Matching & APK Inspector:** Automatically picks the best APK for the device CPU (`arm64-v8a`, `armeabi-v7a`, `universal`) and inspects downloaded APKs (permissions, min/target SDK, SHA-256 signing certificate) before installing.
- **Offline-First & Rate-Limit Safe:** Room database caching (45-minute release TTL) + optional GitHub Personal Access Token (5,000 req/hr) + multi-repo custom `catalog.json` support.

## GitHub Actions Setup (No Phone Build Required)
1. Push this entire folder to `https://github.com/mdshahiid09-bit/Fetch-Store` (`main` branch).
2. Add your 4 signing secrets in **Settings → Secrets and variables → Actions**:
   - `KEYSTORE_BASE64`
   - `STORE_PASSWORD`
   - `KEY_ALIAS`
   - `KEY_PASSWORD`
3. Trigger your first signed APK release by pushing a version tag:
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```
   GitHub Actions will automatically run tests, build the signed release APK (`Fetch-Store-v1.0.0.apk`), and publish it under **Releases**.

## Contact
Developer: `mdshahiid09@gmail.com`
