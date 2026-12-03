# StockPulse AI (India Edition)

[![Build Android APK](https://github.com/teerthakoduri/ai-chat-box-assisted-inventory-management-for-multipple-whare-house/actions/workflows/android-ci.yml/badge.svg)](https://github.com/teerthakoduri/ai-chat-box-assisted-inventory-management-for-multipple-whare-house/actions/workflows/android-ci.yml)
![Platform](https://img.shields.io/badge/Platform-Android%20(API%2024--36)-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20M3-7F52FF?logo=kotlin&logoColor=white)
![Web](https://img.shields.io/badge/Companion%20Web-GitHub%20Pages-0F766E?logo=firebase&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue)
![Region](https://img.shields.io/badge/India-INR%20%7C%20GST%20%7C%20HSN-FF9933)

Open-source multi-warehouse inventory command center for Android & Web built by **[Teertha Koduri](https://github.com/teerthakoduri)** — crafted with **Kotlin**, **Jetpack Compose (Material 3)**, **CameraX + ML Kit barcode scanning**, and **Firebase Auth & Cloud Firestore**, tailored for Indian operations (`₹` INR Lakhs/Crores formatting, HSN codes, `0/5/12/18/28%` GST slabs, and `₹50,000` GST e-Way Bill alerts).

[Live Web Console](https://teerthakoduri.github.io/ai-chat-box-assisted-inventory-management-for-multipple-whare-house/) • [Download Latest APK](https://github.com/teerthakoduri/ai-chat-box-assisted-inventory-management-for-multipple-whare-house/actions/workflows/android-ci.yml) • [Privacy Policy](PRIVACY.md) • [Contributing](CONTRIBUTING.md) • [MIT License](LICENSE)

---

## Core Capabilities

| Module | What It Does |
|---|---|
| **Multi-Warehouse & Bins** | Track SKU quantities per hub (Mumbai, Delhi NCR, Bengaluru, Chennai, Pune presets), rack bins, and inter-warehouse transfers |
| **Editable Companion Website** | Sign in with Google on [`docs/index.html`](docs/index.html) to add, edit, adjust (`+1`/`-1`), or delete SKUs, create hubs, and approve/receive POs in real time |
| **Live Barcode / QR Scanner** | Zero-storage-permission CameraX + ML Kit scanner to look up SKUs, record sales/intakes, or add new items |
| **India GST & e-Way Alerts** | HSN code tracking, `0/5/12/18/28%` GST input credit math, and automatic `₹50,000` e-Way Bill compliance badges on POs |
| **Automated Reordering & Fleet** | Auto-PO creation at reorder thresholds, backup supplier switching, FIFO batch expiry tracking, and inbound dock scheduling |
| **3-Choice AI & Runway Math** | Pick **Built-in Math** (0 tokens), **Own Gemini Key** (encrypted on device), or **Both (Flexible)** inside the AI tab |
| **Dark & Light Theme Toggle** | One-tap switch between Charcoal + Mint Dark Mode and clean Daylight Mode across both Android and Web |
| **Exports & Account Control** | Zero-permission SAF CSV/JSON export & restore, plus full in-app **Delete Account & Cloud Data** |

---

## Automatic APK Builds (No Android Studio Needed)

Every push to `main` runs [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml), executes unit tests, builds the debug APK, and uploads it automatically:

1. Open the [**Actions**](https://github.com/teerthakoduri/ai-chat-box-assisted-inventory-management-for-multipple-whare-house/actions) tab in GitHub.
2. Click the latest green **Build Android APK** run.
3. Scroll to **Artifacts** and download **`StockPulse-AI-debug-apk`**.

> _(Optional for Google Sign-In in CI APKs):_ Add repository secrets `DEBUG_KEYSTORE_BASE64` and `GOOGLE_SERVICES_JSON` under **Settings → Secrets and variables → Actions** so CI builds use your exact Firebase SHA-1 fingerprint.

---

## Companion Website Setup (GitHub Pages)

The single-file web console lives at [`docs/index.html`](docs/index.html):

1. In GitHub, open **Settings → Pages → Build and deployment**:
   * **Source:** `Deploy from a branch`
   * **Branch:** `main` / `/docs` -> **Save**
2. In **Firebase Console → Authentication → Settings → Authorized domains**, add `teerthakoduri.github.io` so Google Sign-In works live on your site.
3. Visitors without signing in can also test everything safely in **Demo Mode**.

---

## Repository Structure

```text
├── app/src/main/java/com/example/
│   ├── auth/                  # Google Sign-In (Credential Manager + Firebase Auth)
│   ├── data/
│   │   ├── ai/                # Built-in runway math + optional BYOK Gemini client
│   │   ├── local/             # Models, India presets, encrypted key & theme prefs
│   │   └── repository/        # Real-time Cloud Firestore workspace sync
│   ├── ui/
│   │   ├── components/        # Reusable charts, cards, barcode scanner, splash
│   │   ├── screens/           # Home, Hubs, Stock, AI Command Center, Orders, Auth
│   │   └── theme/             # Material 3 Dark & Light ColorSchemes + Typography
│   └── MainActivity.kt        # Adaptive scaffold (NavBar / NavRail) + dialogs
├── app/src/test/              # Local JVM unit tests (ExampleUnitTest)
├── docs/index.html            # Companion editable web console + GST calculator
├── .github/workflows/         # GitHub Actions CI workflow (android-ci.yml)
├── firestore.rules            # Zero-trust owner-only Cloud Firestore rules
├── PRIVACY.md                 # Data safety & permissions disclosure
└── CONTRIBUTING.md            # Local build & PR guidelines
```

---

## Zero Developer Token Burn & Safety Architecture

* **3 User-Controlled AI Modes:**
  Users choose **Built-in Math** (`0 tokens`, instant deterministic runway/ABC/expiry analysis), **Own Gemini Key** (uses the user's own free [Google AI Studio key](https://aistudio.google.com/apikey)), or **Both** inside the AI tab.
  * Keys are encrypted locally using `AndroidKeyStore` (`AES-256-GCM`), excluded from backups/transfers, and never uploaded to Firestore or GitHub.
* **GenAI Moderation & Data Controls:**
  * Client-side prompt length/safety filtering (`AiSafetyGuard`) + Gemini API `safetySettings` (`BLOCK_LOW_AND_ABOVE`), plus one-tap **Flag / Remove** on AI messages.
  * Owner-scoped Cloud Firestore (`users/{uid}`) rules (`firestore.rules`) and one-tap **Delete Account & Cloud Data** inside **Account & Settings**.
  * Full disclosure in [PRIVACY.md](PRIVACY.md).

---

## Disclaimer & Open-Source License

This is an experimental, open-source student project created by **Teertha Koduri** ([GitHub Repository](https://github.com/teerthakoduri/ai-chat-box-assisted-inventory-management-for-multipple-whare-house)) and provided strictly **"AS IS"** under the [MIT License](LICENSE), without warranty of any kind. The author (**Teertha Koduri**) takes **no responsibility or liability** if the app fails, breaks, crashes, or loses data, and no legal claims may be brought against the author. Anyone downloading this app or repository has full authority to inspect, modify, and rebuild it.

---

## Local Development & Release Builds

1. **Firebase Setup (if forking):**
   * Create a project at [console.firebase.google.com](https://console.firebase.google.com) with **Authentication (Google)** and **Cloud Firestore**.
   * Update `applicationId` in `app/build.gradle.kts` (keep `namespace = "com.example"`), register your keystore SHA-1/SHA-256, replace `app/google-services.json`, update `app/src/main/res/values/firebase_applet_config.xml` and `strings.xml` (`default_web_client_id`), and deploy `firestore.rules`.
2. **Build & Test:**
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"
   gradle :app:assembleDebug
   ```
3. **Signed Release APK:**
   ```bash
   KEYSTORE_PATH=/path/to/my-upload-key.jks \
   STORE_PASSWORD=your_store_password \
   KEY_PASSWORD=your_key_password \
   gradle :app:assembleRelease
   ```
