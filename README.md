# StockPulse AI (India Edition)

Open-source Android multi-warehouse inventory command center built with Kotlin, Jetpack Compose, Material 3, CameraX + ML Kit barcode scanning, and Cloud Firestore—optimized for India (`₹` INR Lakhs/Crores, HSN codes, GST slabs `0/5/12/18/28%`, and `₹50,000` GST e-Way Bill alerts).

---

## Key Architecture & Token Ownership

* **Zero Developer AI Token Burn (Optional BYOK):**
  AI demand forecasts and the AI chat box **do not** use any hardcoded developer key or shared quota. Each user optionally pastes their own free [Google AI Studio Gemini API key](https://aistudio.google.com/apikey) inside the app.
  * The key is encrypted locally on-device using Android Keystore (`AES-256-GCM`), excluded from cloud backups, and never uploaded to Firestore or GitHub.
  * Users can **skip AI completely**—all inventory tracking, multi-warehouse transfers, GST/HSN math, barcode scanning, CSV/JSON exports, and on-device deterministic runway math work without an API key.
* **User-Scoped Cloud Storage:**
  Inventory, warehouse hubs, purchase orders, fleet schedules, and movement logs sync to each user's authenticated Firebase Firestore workspace (`users/{uid}`) with offline persistence.

---

## Disclaimer & Terms

This is an experimental, vibe-coded open-source project provided strictly **"AS IS"** under the [MIT License](LICENSE), without warranty of any kind. The original author takes **no responsibility or liability** if the app fails, breaks, crashes, or loses data, and no legal claims may be brought against the author. Anyone downloading this app or repository has full permission to inspect, modify, and rebuild it.

---

## Rebuilding & Self-Hosting from Source

1. **Firebase Project Setup (Required for Google Sign-In & Firestore):**
   * Create a Firebase project at [console.firebase.google.com](https://console.firebase.google.com).
   * Enable **Authentication -> Google** and **Cloud Firestore**.
   * Register Android app package `com.example.stockpulse` with your debug/release keystore **SHA-1** and **SHA-256** fingerprints.
   * Replace `app/google-services.json` and update `app/src/main/res/values/firebase_applet_config.xml` + `strings.xml` (`default_web_client_id`, `firestore_database_id`).
   * Deploy `firestore.rules` to your Firebase project (`firebase deploy --only firestore:rules`).
2. **Build Debug APK Locally:**
   ```bash
   gradle :app:assembleDebug
   ```

---

## Releasing a New Update on GitHub Releases

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts` (currently `versionCode = 6`, `versionName = "3.2"`).
2. Run unit tests and build a signed release APK:
   ```bash
   gradle :app:testDebugUnitTest
   KEYSTORE_PATH=/path/to/my-upload-key.jks \
   STORE_PASSWORD=your_store_password \
   KEY_PASSWORD=your_key_password \
   gradle :app:assembleRelease
   ```
   *(Never commit `.jks` / `.keystore` files or passwords to GitHub.)*
3. Create a Git tag and publish the generated APK (`app/build/outputs/apk/release/app-release.apk`) as a GitHub Release asset:
   ```bash
   git add .
   git commit -m "Release v3.2: India localization, BYOK Gemini AI & Open-Source T&C"
   git tag v3.2
   git push origin main --tags
   ```
   Then upload `app-release.apk` under **GitHub -> Releases -> Draft a new release**.
