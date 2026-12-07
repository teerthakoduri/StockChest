# Contributing to StockChest

Thanks for checking out **StockChest**! Contributions, bug fixes, and localization improvements are welcome under the [MIT License](LICENSE). See the [README](README.md) for the RBAC permission matrix and project overview, and [Privacy Policy](PRIVACY.md) for data-safety standards.

## Local Development Setup
1. Open the project in Android Studio (JDK 17, Gradle 9.3.1, `compileSdk = 36`, `minSdk = 24`).
2. Configure your own Firebase project if forking:
   - Keep `namespace = "com.example"` unchanged and match `applicationId` in `app/build.gradle.kts` (`com.example.stockpulse` for upstream).
   - Register your package name + debug/release SHA-1 & SHA-256 in Firebase Console.
   - Replace `app/google-services.json` and update `app/src/main/res/values/firebase_applet_config.xml` (`firestore_database_id` and `recaptcha_site_key`).
   - Add your web hosting domain (e.g., `<username>.github.io`) to **Firebase Console → Authentication → Settings → Authorized domains**.
   - Deploy `firestore.rules` targeting your Firestore database.
3. Keep all Firestore schema writes across Kotlin (`InventoryRepository.kt`, `AuthViewModel.kt`), Web (`docs/index.html`), `firebase-blueprint.json`, and `firestore.rules` strictly synchronized (including normalized lowercase email keys for `members/{emailLower}` and `/directory/{emailLower}/workspaces/{ownerUid}`).
4. Run verification checks before opening a PR:
   ```bash
   gradle :app:compileDebugKotlin
   gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"
   gradle :app:assembleDebug
   firebase emulators:exec --only firestore --project demo-no-project "node --test firestore.test.js"
   ```

## Pull Request Guidelines
- Keep changes focused and modular.
- Never commit API keys, `.env`, `.jks`, `.keystore`, `*-debug.log`, or `.apk` files.
- Add or update unit tests in `app/src/test/java/com/example/ExampleUnitTest.kt` and emulator rules tests in `firestore.test.js` whenever permissions or business logic change.
