# StockChest (India Edition)

[![Build Android APK](https://github.com/teerthakoduri/StockChest/actions/workflows/android-ci.yml/badge.svg)](https://github.com/teerthakoduri/StockChest/actions/workflows/android-ci.yml)
![Platform](https://img.shields.io/badge/Platform-Android%20(API%2024--36)-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20M3-7F52FF?logo=kotlin&logoColor=white)
![Web](https://img.shields.io/badge/Companion%20Web-GitHub%20Pages-0F766E?logo=firebase&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue)
![Region](https://img.shields.io/badge/India-INR%20%7C%20GST%20%7C%20HSN-FF9933)

Open-source institutional multi-warehouse inventory workspace for Android & Web built by **[Teertha Koduri](https://github.com/teerthakoduri)** ([LinkedIn](https://www.linkedin.com/in/teertha-koduri-922333425)) — crafted with **Kotlin**, **Jetpack Compose (Material 3)**, **CameraX + ML Kit barcode scanning**, and **Firebase Auth & Cloud Firestore**, tailored for Indian operations (`₹` INR Lakhs/Crores formatting, HSN codes, `0/5/12/18/28%` GST slabs, and `₹50,000` GST e-Way Bill alerts).

[Live Web Console](https://teerthakoduri.github.io/StockChest/) • [Download Latest APK](https://github.com/teerthakoduri/StockChest/actions/workflows/android-ci.yml) • [Creator LinkedIn](https://www.linkedin.com/in/teertha-koduri-922333425) • [Privacy Policy](PRIVACY.md) • [Contributing](CONTRIBUTING.md) • [MIT License](LICENSE)

---

## Core Capabilities

| Module | What It Does |
|---|---|
| **Institutional RBAC & Workspaces** | Full **Owner / Manager / Employee** role hierarchy across Android and Web, workspace switcher (`My Organization` + shared workspaces), Owner UI role preview, and server-enforced Firestore isolation |
| **Multi-Warehouse & Bins** | Track SKU quantities per hub (Mumbai, Delhi NCR, Bengaluru, Chennai, Pune presets), rack bins, and inter-warehouse transfers |
| **Synchronized Companion Website** | Sign in with Google on [`docs/index.html`](docs/index.html) to switch organizations, manage team roles (Owner), edit SKUs/hubs, adjust (`+1`/`-1`) floor stock, and approve/receive POs in real time |
| **Live Barcode / QR Scanner** | Zero-storage-permission CameraX + ML Kit scanner to look up SKUs, record sales/intakes, or add new items (role-gated) |
| **India GST & e-Way Alerts** | HSN code tracking, `0/5/12/18/28%` GST input credit math, and automatic `₹50,000` e-Way Bill compliance badges on POs |
| **Automated Reordering & Fleet** | Auto-PO creation at reorder thresholds, backup supplier switching, FIFO batch expiry tracking, and inbound dock scheduling |
| **3-Choice AI & Runway Math** | Pick **Built-in Math** (0 tokens), **Own Gemini Key** (encrypted on device), or **Both (Flexible)** inside the AI tab |
| **Light & Dark Theme Toggle** | Opens in clean Daylight Mode (White + Royal Blue) with one-tap switch to Slate Dark Mode across Android and Web |
| **Exports & Account Control** | Zero-permission SAF CSV/JSON export, Owner-only JSON restore, plus full in-app **Delete Account & Cloud Data** |

---

## Institutional Role Matrix (`OWNER` / `MANAGER` / `EMPLOYEE`)

Every workspace lives at `/users/{workspaceId}` and uses normalized email pointers at `/directory/{emailLower}/workspaces/{workspaceId}` plus role grants at `/users/{workspaceId}/members/{emailLower}`. Permissions are enforced both in the Android/Web UI **and** server-side in [`firestore.rules`](firestore.rules) (requiring verified Google emails):

| Action | Owner | Manager | Employee |
|---|:---:|:---:|:---:|
| Rename organization & manage team roles (grant, change role, revoke, remove) | Yes | No *(view roster only)* | No *(roster hidden)* |
| Owner UI Preview Mode (simulate Manager / Employee UI) | Yes | No | No |
| Create / edit full SKU catalog, prices, reorder rules & clearance discounts | Yes | Yes | No |
| Floor stock adjustments (`+1`/`-1`, intake, sale, return, damage, stocktake count) & movement logs | Yes | Yes | Yes |
| Request / queue new `PENDING` purchase orders | Yes | Yes | Yes |
| Approve, mark sent, receive, or cancel purchase orders | Yes | Yes | No |
| Create/update warehouses, bins, stock transfers, FIFO batches, vehicles & backup suppliers | Yes | Yes | No |
| Delete SKUs / POs / hubs / records & JSON backup restore | Yes | No | No |
| Switch between own & shared workspaces | Yes | Yes | Yes |

> **How Invites Work:** When an Owner grants access to a teammate's Google email, the role is written immediately to Firestore (`users/{ownerUid}/members/{emailLower}` and `directory/{emailLower}/workspaces/{ownerUid}`). No automated email is sent—share your organization name with your teammate so they can sign in with that Google account and select your workspace in Android or Web. Revoking or removing a member immediately denies Firestore access on their next request and returns them to their own workspace.

---

## Automatic APK Builds (No Android Studio Needed)

Every push to `main` runs [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml), executes unit tests, builds the debug APK, and uploads it automatically:

1. Open the [**Actions**](https://github.com/teerthakoduri/StockChest/actions) tab in GitHub.
2. Click the latest green **Build Android APK** run.
3. Scroll to **Artifacts** and download **`StockChest-debug-apk`**.

> _(Required for Google Sign-In in GitHub CI APKs):_ For security, `google-services.json` and `debug.keystore` are not pushed automatically from AI Studio to GitHub. To sign in with an APK built by GitHub Actions, add **`GOOGLE_SERVICES_JSON`** (paste your `app/google-services.json`) and **`DEBUG_KEYSTORE_BASE64`** under **Settings → Secrets and variables → Actions** (or download the APK directly from AI Studio's menu).

---

## Companion Website Setup (GitHub Pages)

The web console lives in [`docs/`](docs/index.html) (`index.html`, `stockchest-core.js`, `stockchest-app.js`, `privacy.html`, `terms.html`, and `stockchest-logo.png`):

1. In GitHub, open **Settings → Pages → Build and deployment**:
   * **Source:** `Deploy from a branch`
   * **Branch:** `main` / `/docs` -> **Save**
2. In **Firebase Console → Authentication → Settings → Authorized domains**, add `teerthakoduri.github.io` so Google Sign-In works live on your site.
3. Visitors without signing in can also test every workflow safely in browser-only **Demo Mode** (editable sample data isolated in browser storage with role switching).

---

## Repository Structure

```text
├── app/src/main/java/com/example/
│   ├── auth/                  # Google Sign-In (Credential Manager + Firebase Auth)
│   ├── data/
│   │   ├── ai/                # Built-in runway math + optional BYOK Gemini client
│   │   ├── local/             # Models, WorkspaceRole RBAC matrix, India presets, prefs
│   │   └── repository/        # Real-time Cloud Firestore workspace sync & RBAC mutations
│   ├── firebase/              # App Check helper (Debug provider / Play Integrity / reCAPTCHA)
│   └── ui/
│       ├── components/        # Charts, Workspace/Identity banners, barcode scanner, splash
│       ├── screens/           # Home, Hubs, Stock, AI, Orders, Logistics, TeamAccessDialog
│       └── theme/             # Material 3 Dark & Light ColorSchemes + Typography
├── app/src/test/              # Local JVM unit tests (ExampleUnitTest)
├── docs/                      # Companion RBAC web console, GST calculator, Privacy & Terms pages
├── .github/workflows/         # GitHub Actions CI workflow (android-ci.yml)
├── firestore.rules            # Zero-trust multi-tenant RBAC Cloud Firestore rules
├── firestore.test.js          # Firestore emulator security rules test suite
├── firebase-blueprint.json    # Canonical Firestore entity & collection schema
├── PRIVACY.md                 # Data safety & permissions disclosure
└── CONTRIBUTING.md            # Local build, rules testing & PR guidelines
```

---

## Zero Developer Token Burn & Safety Architecture

* **3 User-Controlled AI Modes:**
  Users choose **Built-in Math** (`0 tokens`, instant deterministic runway/ABC/expiry analysis), **Own Gemini Key** (uses the user's own free [Google AI Studio key](https://aistudio.google.com/apikey)), or **Both** inside the AI tab.
  * Keys are encrypted locally using `AndroidKeyStore` (`AES-256-GCM`), excluded from backups/transfers, and never uploaded to Firestore or GitHub.
* **GenAI Moderation & Data Controls:**
  * Client-side prompt length/safety filtering (`AiSafetyGuard`) + Gemini API `safetySettings` (`BLOCK_LOW_AND_ABOVE`), plus one-tap **Flag / Remove** on AI messages.
  * Strict multi-tenant RBAC rules (`firestore.rules`) targeting named database `ai-studio-android-stockpul-eecf6bc7-73ee-442c-9378-b23e705faac9`, plus one-tap **Delete Account & Cloud Data** inside **Account & Settings**.
  * Full disclosure in [PRIVACY.md](PRIVACY.md).

---

## Disclaimer & Open-Source License

This is an experimental, open-source project created by **Teertha Koduri** ([GitHub Repository](https://github.com/teerthakoduri/StockChest)) and provided strictly **"AS IS"** under the [MIT License](LICENSE), without warranty of any kind. Inventory valuations, GST computations, and `₹50,000` e-Way Bill indicators are informational helpers only—verify all tax filings and e-Way Bill statutory documents against the official GST portal. The author (**Teertha Koduri**) takes **no responsibility or liability** for operational, financial, compliance, or data-loss outcomes.

---

## Local Development, Security Rules Testing & Release Builds

1. **Firebase Setup (if forking):**
   * Create a project at [console.firebase.google.com](https://console.firebase.google.com) with **Authentication (Google)** and **Cloud Firestore**.
   * Keep `applicationId` consistent with your Firebase Android app (`app/build.gradle.kts`, keeping `namespace = "com.example"`), register your keystore SHA-1/SHA-256, replace `app/google-services.json`, update `app/src/main/res/values/firebase_applet_config.xml` (`firestore_database_id`, `recaptcha_site_key`), and deploy `firestore.rules`.
2. **Build, Unit Tests & Firestore Rules Emulator Tests:**
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"
   gradle :app:assembleDebug
   firebase emulators:exec --only firestore --project demo-no-project "node --test firestore.test.js"
   ```
3. **Signed Release APK:**
   ```bash
   KEYSTORE_PATH=/path/to/my-upload-key.jks \
   STORE_PASSWORD=your_store_password \
   KEY_PASSWORD=your_key_password \
   gradle :app:assembleRelease
   ```
