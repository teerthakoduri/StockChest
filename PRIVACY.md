# Privacy Policy & Data Safety Summary — StockPulse AI

_Last updated: December 3, 2026_ · _Creator: Teertha Koduri ([GitHub Repository](https://github.com/teerthakoduri/ai-chat-box-assisted-inventory-management-for-multipple-whare-house))_

This document describes how **StockPulse AI** (Android app and optional GitHub Pages companion website) collects, stores, uses, and deletes data so users and reviewers can verify runtime behavior against the source code.

## 1. Data Collected & Purpose
- **Google Account Identity (`uid`, `displayName`, `email`)**: Used solely via Firebase Authentication & Jetpack Credential Manager (or Firebase Google Popup Sign-In on Web) to sign you in and isolate your workspace at `users/{uid}`.
- **Warehouse & Operations Data (`items`, `warehouses`, `orders`, `movements`, `batches`, `vehicles`, `backupSuppliers`)**: User-entered inventory records stored in Cloud Firestore under `users/{uid}` for two-way sync across Android & Web and offline caching.
- **Local App Preferences (`theme`, `aiForecastMode`, `termsAccepted`)**: Stored locally on your device (`SharedPreferences` on Android, `localStorage` on Web for theme) and never sold or shared.
- **Optional Gemini API Key (BYOK)**: If you choose **Own Gemini Key** or **Both**, your personal Google AI Studio key is encrypted locally on Android using `AndroidKeyStore` (`AES/GCM/NoPadding`), excluded from Google Auto Backup and device transfers, and **never** sent to the developer or Firestore. Users who choose **Built-in Math** use zero AI tokens.

## 2. Permissions & Zero-Permission Flows
- **Internet**: Required for Cloud Firestore sync, Google Sign-In, and optional direct calls to `generativelanguage.googleapis.com` using your own key.
- **Camera (Runtime, Optional)**: Requested only when you open the live barcode/QR scanner on Android. No photos or video frames are stored or uploaded.
- **File Export & Backup (Zero-Permission)**: CSV and JSON exports/imports use Android's Storage Access Framework (`CreateDocument` / `OpenDocument`), requiring no broad storage permissions.

## 3. Data Sharing, Ads & Tracking
- **Zero Ads**: The app and website contain no ad SDKs.
- **Zero Third-Party Analytics/Tracking**: No behavioral tracking SDKs or cookies are included.
- **Optional Gemini Requests**: Only triggered when you explicitly tap **Run Live Gemini Forecast** or send a message in **Ask Gemini AI Assistant** using your own key. Input length/safety checks run before dispatch, and Google's `safetySettings` (`BLOCK_LOW_AND_ABOVE`) are enabled on every request.

## 4. Account & Cloud Data Deletion
You can permanently delete your account and all associated cloud data inside the Android app at any time:
1. Tap your profile banner → **Account & Settings**.
2. Tap **Delete Account & Cloud Data** and confirm **Permanently Delete**.

This removes all Firestore subcollections under `users/{uid}`, deletes the `users/{uid}` profile document, wipes your locally encrypted Gemini API key, and deletes your Firebase Auth user record.
