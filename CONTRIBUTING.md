# Contributing to StockChest (Web Platform)

Thanks for checking out **StockChest**! Contributions, UI enhancements, and localization improvements are welcome under the [MIT License](LICENSE). See the [README](README.md) for the RBAC permission matrix and project overview, and [Privacy Policy](PRIVACY.md) for data-safety standards.

## Local Development Setup
1. Serve the `docs/` folder over a local HTTP server (required for ES modules `stockchest-app.js`, `stockchest-core.js`, and PWA `sw.js`):
   ```bash
   npx serve docs
   ```
2. Configure your own Firebase project if deploying a separate fork:
   - Create a project in Firebase Console with **Authentication (Google)** and **Cloud Firestore**.
   - Update `firebaseConfig` and `FIRESTORE_DB_ID` in `docs/stockchest-app.js` plus `firebase.json`.
   - Add your hosting domain (e.g., `<username>.github.io` and `localhost`) to **Firebase Console → Authentication → Settings → Authorized domains**.
   - Deploy `firestore.rules` targeting your Firestore database.
3. Keep all Firestore schema writes across `docs/stockchest-app.js`, `firebase-blueprint.json`, and `firestore.rules` strictly synchronized (including normalized lowercase email keys for `members/{emailLower}` and `/directory/{emailLower}/workspaces/{ownerUid}`).
4. Run verification checks before opening a PR:
   ```bash
   node --check docs/stockchest-core.js
   node --check docs/stockchest-app.js
   node --check docs/sw.js
   firebase emulators:exec --only firestore --project demo-no-project "node --test firestore.test.js"
   ```

## Pull Request Guidelines
- Keep changes focused and modular.
- Never commit API keys, `.env`, service-account credentials, or private config files.
- Add or update emulator rules tests in `firestore.test.js` whenever permissions or schema rules change.
