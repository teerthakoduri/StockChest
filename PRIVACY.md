# Privacy Policy & Data Safety Summary — StockChest

_Last updated: December 6, 2026_ · _Creator: Teertha Koduri ([GitHub Repository](https://github.com/teerthakoduri/StockChest))_

This document describes how **StockChest** (Android app and optional GitHub Pages companion website) collects, stores, uses, and deletes data so users and reviewers can verify runtime behavior against the source code.

## 1. Data Collected & Purpose
- **Google Account Identity (`uid`, `displayName`, `email`)**: Used via Firebase Authentication & Jetpack Credential Manager (or Firebase Google Popup Sign-In on Web) to authenticate you, isolate your personal workspace at `users/{uid}`, and verify email ownership when accessing shared institutional workspaces.
- **Institutional Workspace Access & Directory (`users/{workspaceId}/members/{emailLower}`, `directory/{emailLower}/workspaces/{ownerUid}`)**: When a workspace Owner grants `MANAGER` or `EMPLOYEE` access to a teammate's Google email, those role and workspace metadata records allow invited users to discover and access the shared workspace. Only verified Google accounts matching `emailLower` and granted an `ACTIVE` status by the Owner can read or act within that workspace.
- **Warehouse & Operations Data (`items`, `warehouses`, `orders`, `movements`, `batches`, `vehicles`, `backupSuppliers`)**: User-entered inventory records stored in Cloud Firestore under `users/{workspaceId}` for real-time Android & Web sync and offline caching.
- **Local App Preferences (`theme`, `aiForecastMode`, `termsAccepted`, `selectedWorkspace_{uid}`)**: Stored locally on your device (`SharedPreferences` on Android, `localStorage` on Web for theme and selected workspace) and never sold or shared with advertisers.
- **Optional Gemini API Key (BYOK)**: If you choose **Own Gemini Key** or **Both**, your personal Google AI Studio key is encrypted locally on Android using `AndroidKeyStore` (`AES/GCM/NoPadding`), excluded from Google Auto Backup and device transfers, and **never** sent to the developer or Firestore. Users who choose **Built-in Math** use zero AI tokens.

## 2. Permissions & Zero-Permission Flows
- **Internet**: Required for Cloud Firestore sync, Google Sign-In, and optional direct calls to `generativelanguage.googleapis.com` using your own key.
- **Camera (Runtime, Optional)**: Requested only when you open the live barcode/QR scanner on Android. No photos or video frames are stored or uploaded.
- **File Export & Backup (Zero-Permission)**: CSV and JSON exports/imports use Android's Storage Access Framework (`CreateDocument` / `OpenDocument`), requiring no broad storage permissions.

## 3. Data Sharing, Ads & Tracking
- **Zero Ads**: The app and website contain no ad SDKs.
- **Zero Third-Party Analytics/Tracking**: No behavioral tracking SDKs or advertising cookies are included.
- **Institutional Sharing Scope**: Workspace inventory and order data are shared **only** with teammates explicitly granted `ACTIVE` `MANAGER` or `EMPLOYEE` access by that workspace's Owner.
- **Optional Gemini Requests**: Only triggered when you explicitly tap **Run Live Gemini Forecast** or send a message in **Ask Gemini AI Assistant** using your own key. Input length/safety checks run before dispatch, and Google's `safetySettings` (`BLOCK_LOW_AND_ABOVE`) are enabled on every request.

## 4. Account & Cloud Data Deletion
You can permanently delete your own workspace and account inside either the **Android app** or the **companion website** at any time:
1. Tap your profile banner → **Account & Settings**.
2. Tap **Delete Account & Cloud Data** and confirm **Permanently Delete**.

This removes all Firestore subcollections under your `users/{uid}` (including `members` and their `/directory/{memberEmail}/workspaces/{uid}` pointers), cleans up your own `/directory/{yourEmail}/workspaces` pointers, deletes your `users/{uid}` profile document, wipes your locally stored Gemini API key (`AndroidKeyStore` on Android / `sessionStorage` on Web), and deletes your Firebase Auth user record.

