# Contributing to Callisto Keys

Thank you for contributing to **Callisto Keys**.

## Development Requirements
- JDK 17
- Android SDK (`compileSdk = 35`, `minSdk = 26`, `build-tools 35.0.0`)
- Android Studio (latest stable compatible with AGP `8.13.2` & Kotlin `2.1.20`)

## Workflow
1. Fork or create a feature branch from `main`.
2. Follow Clean Architecture module boundaries (`Presentation → Domain ← Data`). Keep pure-Kotlin JVM modules free of `android.*` imports.
3. Never commit secrets, API keys, `.jks`/`.keystore` files, `signing.properties`, or `local.properties`.
4. Never log user-typed text, clipboard contents, or voice transcripts — route all diagnostics through `CallistoLogger` / `SafeDiagnosticLogger`.
5. Run checks before opening a pull request:
   ```powershell
   .\gradlew.bat :core:common:test :core:personalization:test :core:ai:test :core:language:test :core:clipboard:test :core:media:test :core:voice:test :keyboard:engine:test :keyboard:swipe:test :keyboard:theme:test :domain:test testDebugUnitTest --max-workers=1 --console=plain
   .\gradlew.bat lintDebug assembleDebug --max-workers=1 --console=plain
   ```
6. Ensure new Room schema changes include explicit `Migration` objects and migration tests.

## Security Disclosures
Do not open public issues containing private API keys, passwords, or exploitable security vulnerabilities. Contact the repository maintainer privately to report security issues.
