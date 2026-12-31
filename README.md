# Callisto Keys

**Callisto Keys** (`com.callisto.keys`) is a privacy-conscious, offline-first, modular native Android Input Method Editor (IME) built with Kotlin, Jetpack Compose, Clean Architecture, Hilt, Room, DataStore, and a low-latency custom Android View keyboard surface.

## Highlights (Phases 1–12)
- **Core IME & Engine (`:keyboard:service`, `:keyboard:engine`, `:keyboard:presentation`):** Native `InputMethodService` (`BIND_INPUT_METHOD`), immutable state machine, dynamic QWERTY / Number / Symbol / Numeric / Phone layouts, Shift & Caps Lock, long-press popups, Backspace repeat, hardware keyboard sync, and Unicode grapheme-safe editing.
- **Sinhala + English Typing (`:core:language`):** Dedicated Sinhala Direct layout, deterministic Sinhala Phonetic transliteration (`setComposingText`), offline Sinhala dictionary (`PrefixTrieDictionary`), and instant `EN` / `සිං` / `සිං Ph` switcher.
- **Themes & Customization (`:keyboard:theme`, `:feature:themes`):** 10 WCAG-verified built-in themes, Custom Theme Studio (colors, gradients, patterns, Photo Picker wallpapers), layout/haptics/sound customization, and reduced-motion-aware falling flowers & hearts overlays.
- **Smart Suggestions & AI (`:core:ai`):** Unified offline suggestions, next-word prediction, autocorrection with Backspace undo, local English grammar/rewrite assist, Personal Dictionary (edit, search, TSV export/import), and off-by-default privacy-gated remote AI hook (`DisabledAIProvider`).
- **Voice Typing (`:core:voice`):** Keyboard microphone button, runtime-only `RECORD_AUDIO` via `VoicePermissionActivity`, optional API 31+ on-device routing, partial transcription, and session-token guards.
- **Smart Clipboard & Snippets (`:core:clipboard`):** Theme-matched keyboard clipboard panel (`Recent`, `Pinned`, `Favorites`, `Snippets`), Android 10+ focus compliance, `EXTRA_IS_SENSITIVE` honoring, best-effort secret/OTP/card exclusion, and Room persistence.
- **Emoji, GIF & Stickers (`:core:media`):** CLDR-aligned Unicode emoji catalog with skin-tone modifiers, offline built-in animated GIFs & bilingual sticker packs, optional HTTPS Tenor/GIPHY/Proxy configuration (zero embedded keys), and `InputConnectionCompat.commitContent` with Share/Link fallbacks.
- **Swipe Typing (`:keyboard:swipe`):** Continuous gesture tracking, measured-geometry hit testing, English swipe decoding, and experimental Sinhala swipe toggle.
- **Personalization (`:core:personalization`, `:feature:personalization`):** Offline aggregate ranking (`[-0.12, +0.18]`), recommendation-first adaptive suggestions with Undo, and granular reset controls.
- **Security, Privacy & Release Engineering (`:core:common`, `:core:preferences`, `:data`, `:feature:settings`, `:app`):** `network_security_config.xml` (HTTPS only), `data_extraction_rules.xml` & `backup_rules.xml`, Android Keystore AES-256-GCM encryption for optional GIF API key, SSRF/redirect/magic-byte hardening, `ContentUriValidator`, CWE-22 path confinement, SQLite corruption recovery, `SafeDiagnosticLogger`, payment/OTP/incognito firewall, Privacy & Security Center UI, `version.properties`, env/properties release signing, AAB packaging, and GitHub Actions workflows.

## Technology Stack
- **Language:** Kotlin `2.1.20` (JVM 17) | **AGP:** `8.13.2`
- **UI:** Jetpack Compose (Material 3, dual light/dark) + Custom Android Views (`CallistoKeyboardView`)
- **Architecture:** Clean Architecture + MVVM across 22 Gradle modules
- **DI:** Hilt `2.56.2` (KSP) | **Async:** Kotlin Coroutines `1.10.1` & Flow
- **Storage:** DataStore `1.1.3` + Room `2.7.1` (`CallistoDatabase` v6, `MIGRATION_1_2`–`MIGRATION_5_6`)
- **SDK:** `minSdk = 26` (Android 8.0) | `compileSdk = 35` | `targetSdk = 35`

## Build, Test & Release Commands
```powershell
# Run all unit tests
.\gradlew.bat :core:common:test :core:personalization:test :core:ai:test :core:language:test :core:clipboard:test :core:media:test :core:voice:test :keyboard:engine:test :keyboard:swipe:test :keyboard:theme:test :domain:test testDebugUnitTest --max-workers=1 --console=plain

# Lint + Debug APK + Release APK + Release AAB
.\gradlew.bat lintDebug assembleDebug assembleRelease bundleRelease --max-workers=1 --console=plain
```

See [docs/RELEASE_GUIDE.md](docs/RELEASE_GUIDE.md) for signing credentials (`signing.properties` or environment variables) and Play App Signing instructions.

## Documentation
- [Architecture Overview](docs/ARCHITECTURE.md)
- [IME Implementation Guide](docs/IME_IMPLEMENTATION.md)
- [Privacy Policy (Play Store)](PRIVACY_POLICY.md)
- [Privacy Architecture](docs/PRIVACY.md)
- [Security Architecture](docs/SECURITY.md)
- [Data Handling Inventory](docs/DATA_HANDLING.md)
- [Data Safety Declaration](docs/DATA_SAFETY_DECLARATION.md)
- [Third-Party Services](docs/THIRD_PARTY_SERVICES.md)
- [Play Store Listing Materials](docs/PLAY_STORE_LISTING.md)
- [Play Console Publishing Guide](docs/PLAY_CONSOLE_PUBLISHING_GUIDE.md)
- [Release, Signing & Maintenance Guide](docs/RELEASE_GUIDE.md)
- [Changelog](CHANGELOG.md) · [Release Notes](RELEASE_NOTES.md) · [Contributing](CONTRIBUTING.md)
- Feature docs: [AI System](docs/AI_SYSTEM.md) · [Voice Typing](docs/VOICE_TYPING.md) · [Clipboard](docs/CLIPBOARD.md) · [Media System](docs/MEDIA_SYSTEM.md) · [Swipe Typing](docs/SWIPE_TYPING.md) · [Personalization](docs/PERSONALIZATION.md) · [Themes](docs/THEME_SYSTEM.md) · [Sinhala Transliteration](docs/SINHALA_TRANSLITERATION.md) · [Testing](docs/TESTING.md)
