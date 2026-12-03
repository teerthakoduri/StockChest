# Contributing to StockPulse AI

Thanks for checking out **StockPulse AI**! Contributions, bug fixes, and localization improvements are welcome under the [MIT License](LICENSE). See the [README](README.md) for project overview and [Privacy Policy](PRIVACY.md) for data-safety standards.

## Local Development Setup
1. Open the project in Android Studio (JDK 17, Gradle 9.3.1, `compileSdk = 36`, `minSdk = 24`).
2. Configure your own Firebase project:
   - Update `applicationId` in `app/build.gradle.kts` to your own unique package name (keep `namespace = "com.example"` unchanged).
   - Register your package name + debug/release SHA-1 & SHA-256 in Firebase Console.
   - Replace `app/google-services.json` and update `app/src/main/res/values/firebase_applet_config.xml` and `strings.xml` (`default_web_client_id`).
   - Deploy `firestore.rules` with `firebase deploy --only firestore:rules`.
3. If editing the companion website (`docs/index.html`), keep any Firestore writes aligned with `firestore.rules` field and type constraints.
4. Run verification checks before opening a PR:
   ```bash
   gradle :app:compileDebugKotlin
   gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"
   ```

## Pull Request Guidelines
- Keep changes focused and modular.
- Never commit API keys, `.env`, `.jks`, `.keystore`, or `.apk` files.
- Add or update unit tests in `app/src/test/java/com/example/ExampleUnitTest.kt` for business-logic changes.
