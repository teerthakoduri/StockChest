# Privacy Policy & Data Safety Summary — StockChest

_Last updated: December 9, 2026_ · _Creator: [Teertha Koduri](https://www.linkedin.com/in/teertha-koduri-922333425) ([GitHub Repository](https://github.com/teerthakoduri/StockChest))_

This document describes how the **StockChest** web application collects, stores, uses, and deletes data so users and reviewers can verify runtime behavior against the open-source codebase.

## 1. Data Collected & Purpose
- **Google Account Identity (`uid`, `displayName`, `email`)**: Used via Firebase Authentication (Google Sign-In) to authenticate you, isolate your personal workspace at `users/{uid}`, and verify email ownership when accessing shared institutional workspaces. StockChest never modifies your Google account profile name or credentials.
- **Institutional Workspace Access & Directory (`users/{workspaceId}/members/{emailLower}`, `directory/{emailLower}/workspaces/{ownerUid}`)**: When a workspace Owner grants `MANAGER` or `EMPLOYEE` access to a teammate's Google email, those role and workspace metadata records allow invited users to discover and access the shared workspace. Only verified Google accounts matching `emailLower` and granted an `ACTIVE` status by the Owner can read or act within that workspace.
- **Warehouse & Operations Data (`items`, `warehouses`, `orders`, `movements`, `batches`, `vehicles`, `backupSuppliers`)**: User-entered inventory records stored in Cloud Firestore under `users/{workspaceId}` for real-time workspace sync.
- **Local Preferences & Demo Cache (`stockchest_theme`, `stockchest_ai_mode_v1`, `stockchest_workspace_{uid}`, `stockchest_demo_state_v2`)**: Stored locally in browser `localStorage` and never overwrite signed-in customer workspaces or get sold to advertisers.
- **Optional Gemini API Key (BYOK)**: If you choose **Own Gemini Key** or **Both**, your personal Google AI Studio key is kept strictly in browser `sessionStorage` (tab-scoped) for direct requests to `generativelanguage.googleapis.com` and is **never** written to Firestore, analytics logs, or GitHub. Users who choose **Built-in Math** use zero AI tokens.

## 2. Browser Permissions & Flows
- **Internet**: Required for Cloud Firestore sync, Google Sign-In, and optional direct calls to `generativelanguage.googleapis.com` using your own key.
- **Camera (Runtime, Optional)**: Requested only when you click **Start Camera Scanner** in supported browsers. Frames are processed locally for barcode detection and never uploaded.
- **File Export & Backup**: CSV and JSON exports/imports run via standard browser downloads and file pickers.

## 3. Data Sharing, Ads & Tracking
- **Zero Ads**: The web console contains no ad SDKs.
- **Zero Third-Party Analytics/Tracking**: No behavioral tracking SDKs or advertising cookies are included.
- **Institutional Sharing Scope**: Workspace inventory and order data are shared **only** with teammates explicitly granted `ACTIVE` `MANAGER` or `EMPLOYEE` access by that workspace's Owner.
- **Optional Gemini Requests**: Only triggered when you explicitly run a live forecast or send a message in **Ask Gemini AI Assistant** using your own key. Input length/safety checks run before dispatch, and Google's `safetySettings` (`BLOCK_LOW_AND_ABOVE`) are enabled on every request.

## 4. Account & Cloud Data Deletion
You can permanently delete your own workspace and StockChest account inside the web console at any time:
1. Click **Account & Settings** in your workspace banner.
2. Click **Delete Account & Cloud Data** and confirm **Permanently Delete**.

This removes all Firestore subcollections under your `users/{uid}` (including `members` and their `/directory/{memberEmail}/workspaces/{uid}` pointers), cleans up your own `/directory/{yourEmail}/workspaces` pointers, deletes your `users/{uid}` profile document, clears any saved `sessionStorage` Gemini key, and deletes your Firebase Auth user record.
