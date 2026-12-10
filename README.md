# StockChest (India Edition)

[![Web & Firestore CI](https://github.com/teerthakoduri/StockChest/actions/workflows/web-ci.yml/badge.svg)](https://github.com/teerthakoduri/StockChest/actions/workflows/web-ci.yml)
![Platform](https://img.shields.io/badge/Platform-Cloud%20Web%20%2B%20PWA-2563EB?logo=googlechrome&logoColor=white)
![Backend](https://img.shields.io/badge/Firebase-Auth%20%26%20Cloud%20Firestore-0F766E?logo=firebase&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue)
![Region](https://img.shields.io/badge/India-INR%20%7C%20GST%20%7C%20HSN-FF9933)

Open-source institutional multi-warehouse inventory web platform for India built by **[Teertha Koduri](https://github.com/teerthakoduri)** ([LinkedIn](https://www.linkedin.com/in/teertha-koduri-922333425)) — crafted with a tactile **Glass-Claymorphism** web interface, **Installable PWA** support, **Firebase Auth & Cloud Firestore**, and tailored Indian operations (`₹` INR Lakhs/Crores formatting, HSN codes, `0/5/12/18/28%` GST slabs, and `₹50,000` GST e-Way Bill alerts).

[Live Web Console](https://teerthakoduri.github.io/StockChest/) • [Creator LinkedIn](https://www.linkedin.com/in/teertha-koduri-922333425) • [Privacy Policy](PRIVACY.md) • [Contributing](CONTRIBUTING.md) • [MIT License](LICENSE)

---

## Core Capabilities

| Module | What It Does |
|---|---|
| **Institutional RBAC & Workspaces** | Full **Owner / Manager / Employee** role hierarchy in the web console, workspace switcher (`My Organization` + shared workspaces), Owner UI role preview, and server-enforced Firestore isolation |
| **Interactive Demo Mode** | Pre-login editable Indian sandbox (*Demo Enterprises India*) with 11 realistic SKUs, 4 hubs, FIFO batches, POs, vehicles, and live role switching in browser storage |
| **Multi-Warehouse & Bins** | Track SKU quantities per hub (Mumbai, Hyderabad, Bengaluru, Delhi NCR, Chennai, Pune presets), rack bins, and inter-warehouse stock transfers |
| **Browser Barcode / QR Lookup** | Camera barcode scanning (via `BarcodeDetector` on compatible browsers) and instant manual SKU lookup chips |
| **India GST & e-Way Alerts** | HSN code tracking, `0/5/12/18/28%` GST Input Tax Credit math, CGST/SGST split, and automatic `₹50,000` e-Way Bill compliance badges on POs |
| **Automated Reordering & Fleet** | Auto-PO creation at reorder thresholds, `PENDING → APPROVED → SENT → RECEIVED` workflow, backup supplier switching, FIFO batch expiry tracking, and dock scheduling |
| **3-Choice AI & Runway Math** | Pick **Built-in Math** (0 tokens), **Own Gemini Key** (session-only in browser `sessionStorage`), or **Both (Flexible)** inside the AI tab |
| **Light/Dark Glass-Clay UI & PWA** | Daylight Light and Slate Dark Glass-Claymorphism themes with smooth animations, print-friendly reports, and optional browser home-screen installation |
| **Exports & Account Control** | Instant CSV/JSON exports, Owner-only JSON restore, plus full in-console **Delete Account & Cloud Data** |

---

## Institutional Role Matrix (`OWNER` / `MANAGER` / `EMPLOYEE`)

Every workspace lives at `/users/{workspaceId}` and uses normalized email pointers at `/directory/{emailLower}/workspaces/{workspaceId}` plus role grants at `/users/{workspaceId}/members/{emailLower}`. Permissions are enforced both in the Web UI **and** server-side in [`firestore.rules`](firestore.rules) (requiring verified Google emails):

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

> **How Invites Work:** When an Owner grants access to a teammate's Google email, the role is written immediately to Firestore (`users/{ownerUid}/members/{emailLower}` and `directory/{emailLower}/workspaces/{ownerUid}`). No automated email is sent—share your organization name with your teammate so they can sign in with that Google account and select your workspace in the Web Console. Revoking or removing a member immediately denies Firestore access on their next request and returns them to their own workspace.

---

## Hosting & Deployment (GitHub Pages + Firebase)

The complete standalone web application and PWA live inside [`docs/`](docs/index.html) (`index.html`, `stockchest-core.js`, `stockchest-app.js`, `manifest.json`, `sw.js`, `privacy.html`, `terms.html`, `stockchest-logo.png`, and `assets/`):

1. In GitHub, open **Settings → Pages → Build and deployment**:
   * **Source:** `Deploy from a branch`
   * **Branch:** `main` / `/docs` -> **Save**
2. In **Firebase Console → Authentication → Settings → Authorized domains**, add `teerthakoduri.github.io` (and your custom domain if applicable) so Google Sign-In works live on your site.
3. Every push runs [`.github/workflows/web-ci.yml`](.github/workflows/web-ci.yml) to verify all JavaScript modules, JSON manifest validity, and required web assets.

---

## Repository Structure (Web & Cloud)

```text
├── docs/                      # Standalone Glass-Claymorphism Web Console & PWA (GitHub Pages root)
│   ├── index.html             # Main command console, GST calculator, RBAC matrix & modals
│   ├── stockchest-core.js     # Pure India GST math, RBAC rules, Demo seed & CSV/JSON helpers
│   ├── stockchest-app.js      # Firebase Auth/Firestore sync, interactive tabs, charts & AI client
│   ├── manifest.json          # PWA install manifest
│   ├── sw.js                  # Network-first same-origin PWA service worker
│   ├── privacy.html           # Web Privacy Policy page
│   ├── terms.html             # Web Terms of Service & MIT notice
│   └── assets/                # Background artwork & 3D logistics showcase graphics
├── .github/workflows/         # Web & Firestore CI workflow (web-ci.yml)
├── firestore.rules            # Zero-trust multi-tenant RBAC Cloud Firestore rules
├── firestore.test.js          # Firestore emulator security rules test suite
├── firebase-blueprint.json    # Canonical Firestore entity & collection schema
├── firebase.json              # Named Firestore database & emulator config
├── PRIVACY.md                 # Data safety & permissions disclosure
└── CONTRIBUTING.md            # Local web preview & Firestore rules testing guide
```

---

## Zero Developer Token Burn & Safety Architecture

* **3 User-Controlled AI Modes:**
  Users choose **Built-in Math** (`0 tokens`, instant deterministic runway/ABC/expiry analysis), **Own Gemini Key** (uses the user's own free [Google AI Studio key](https://aistudio.google.com/apikey)), or **Both** inside the AI tab.
  * Pasted session keys are stored strictly in browser `sessionStorage` (tab-scoped) and are never uploaded to Firestore or GitHub.
* **GenAI Moderation & Data Controls:**
  * Client-side prompt length/safety filtering + Gemini API `safetySettings` (`BLOCK_LOW_AND_ABOVE`), plus one-tap **Flag / Remove** on AI messages.
  * Strict multi-tenant RBAC rules (`firestore.rules`) targeting named database `ai-studio-android-stockpul-eecf6bc7-73ee-442c-9378-b23e705faac9`, plus one-tap **Delete Account & Cloud Data** inside **Account & Settings**.
  * Full disclosure in [PRIVACY.md](PRIVACY.md).

---

## Disclaimer & Open-Source License

This is an experimental, open-source project created by **Teertha Koduri** ([GitHub Repository](https://github.com/teerthakoduri/StockChest) · [LinkedIn](https://www.linkedin.com/in/teertha-koduri-922333425)) and provided strictly **"AS IS"** under the [MIT License](LICENSE), without warranty of any kind. Inventory valuations, GST computations, and `₹50,000` e-Way Bill indicators are informational helpers only—verify all tax filings and e-Way Bill statutory documents against the official GST portal. The author (**Teertha Koduri**) takes **no responsibility or liability** for operational, financial, compliance, or data-loss outcomes.

---

## Local Verification & Security Rules Testing

```bash
# Check Web Console & Service Worker JavaScript syntax
node --check docs/stockchest-core.js
node --check docs/stockchest-app.js
node --check docs/sw.js

# Serve docs/ locally over HTTP (required for ES modules & Service Worker)
npx serve docs

# Run Cloud Firestore RBAC security rules test suite
firebase emulators:exec --only firestore --project demo-no-project "node --test firestore.test.js"
```
