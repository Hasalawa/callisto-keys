# Callisto Keys Testing & Verification Report

## 1. Automated Unit Tests

Executed via:

```powershell
.\gradlew.bat testDebugUnitTest :core:ai:test :core:language:test :keyboard:theme:test :keyboard:engine:test :domain:test :core:common:test lintDebug assembleDebug assembleRelease assembleDebugAndroidTest :keyboard:presentation:assembleDebugAndroidTest --console=plain
```

All **121 unit tests** across **40 test suites** passed with **0 failures, 0 errors, and 0 skipped tests** (13 new `:core:media` tests across 5 test classes + updated `KeyboardPreferencesRepositoryImplTest` and `SettingsViewModelTest`):

| Module | Test Suites | Tests | Passed | Failed | Skipped |
| --- | --- | --- | --- | --- | --- |
| `:core:media` | `EmojiCatalogAndSkinToneTest` (4), `EmojiPersistenceManagerTest` (2), `GifRepositoryAndOrchestrationTest` (3), `RichContentSupportAndInsertTest` (2), `StickerRepositoryAndValidationTest` (2) | 13 | 13 | 0 | 0 |
| `:core:clipboard` | `ClipboardValidatorTest` (3), `ClipboardSecurityManagerTest` (4), `ClipboardHistoryManagerTest` (2), `ClipboardManagerOrchestrationTest` (1), `ClipboardPasteGuardTest` (1) | 11 | 11 | 0 | 0 |
| `:core:voice` | `VoiceStateMachineAndEngineTest` (3), `VoiceTextProcessorTest` (2), `VoicePrivacyAndInputConnectionTest` (1), `VoicePermissionAndLanguageResolverTest` (2), `VoiceProviderLifecycleTest` (1) | 9 | 9 | 0 | 0 |
| `:core:ai` | `EnglishAndMixedSuggestionsTest` (5), `AutocorrectionEngineTest` (3), `GrammarAndRewriteEngineTest` (2), `AIPrivacyManagerTest` (3), `AIProviderAndOrchestrationTest` (3) | 16 | 16 | 0 | 0 |
| `:keyboard:theme` | `BuiltInThemesAndContrastTest` (1), `ThemeManagerTest` (4) | 5 | 5 | 0 | 0 |
| `:core:language` | `SinhalaDictionaryAndSuggestionsTest` (4), `SinhalaTransliterationEngineTest` (6) | 10 | 10 | 0 | 0 |
| `:keyboard:engine` | `InputClassificationTest` (5), `KeyboardEnginePhase5FlowTest` (6), `KeyboardLayoutEngineTest` (5), `KeyboardStateReducerTest` (7), `KeyEventProcessorAndGestureTest` (5), `MultilingualTypingFlowTest` (7), `TextEditingControllersTest` (6), `UnicodeGraphemeAnalyzerTest` (8) | 49 | 49 | 0 | 0 |
| `:data` | `KeyboardPreferencesRepositoryImplTest` | 1 | 1 | 0 | 0 |
| `:feature:onboarding` | `OnboardingViewModelTest` | 1 | 1 | 0 | 0 |
| `:feature:dashboard` | `DashboardViewModelTest` | 1 | 1 | 0 | 0 |
| `:feature:settings` | `PersonalDictionaryViewModelTest` (1), `SettingsViewModelTest` (1), `SnippetManagerViewModelTest` (1) | 3 | 3 | 0 | 0 |
| `:feature:themes` | `ThemeStoreViewModelTest` (1), `CustomThemeStudioViewModelTest` (1) | 2 | 2 | 0 | 0 |

### Key Phase 8 Verification Highlights
- **Media Core Engine (`:core:media` — 13 tests across 5 classes)**: Verifies all 9 standard Unicode emoji categories, Fitzpatrick skin-tone modifiers (`👍🏽`, ZWJ `👩🏼‍💻` preserved, ineligible `😀`/`🇱🇰` untouched), Sinhala (`හරි`, `ආදර`) + English keyword search, frequency+recency `FREQUENTLY_USED` sorting + single-remove + clear-recent (preserving favorites), 300ms debounced GIF search cancellation/pagination/deduplication/error-retry/sensitive-field blocking, `GifUrlValidator` HTTPS/SSRF rejection, `RichContentSupportChecker` exact & wildcard MIME checks, and `BuiltInStickerCatalog` + `StickerRepository` pack toggles/favorites/custom stickers.
- **Room v3 → v4 → v5 Migration, Media DAOs, `FileProvider` & OS Clipboard (`CallistoDatabaseMigrationTest` — Android 15 Emulator)**: `OK (3 tests)` in `10.827s`, verifying real SQLite v3 data survival across `MIGRATION_3_4` + `MIGRATION_4_5`, `EmojiUsageDao` / `GifItemDao` / `StickerUsageDao` / `ImportedStickerDao`, `OriginalStickerRenderer` + `MediaContentInserter.buildShareUri` confined `com.callisto.keys.media.fileprovider` URI generation (plus null rejection outside approved roots), and Android 15 `ClipboardManager` read/write + `EXTRA_IS_SENSITIVE` inside a focused Activity window.
- **IME Presentation (`CallistoKeyboardViewTest` — Android 15 Emulator)**: `OK (8 tests)` in `12.676s`, verifying Phase 8 `ToolbarMediaButton`, `KeyboardMediaPanelView` Emoji/GIF/Stickers tab switching, skin tones, `MinimalLight` theme switching, constant keyboard body height enforced by `PanelHostFrame`, and sensitive-field hiding alongside all Phase 1–7 tests.
- **End-to-End Companion App (`CallistoAppInstrumentationTest` — Android 15 Emulator)**: `OK (1 test)` in `19.452s`, covering Splash, Onboarding, Dashboard, Theme Store, Custom Theme Studio, Settings (including Phase 8 `Enable GIF search & previews` and `Import Custom Sticker`), Personal Dictionary, Text Snippets, and About & Privacy.
- **Build & Static Analysis**: `lintDebug` passed (0 errors), `app/build/outputs/apk/debug/app-debug.apk` (`19,591,005` bytes), `app/build/outputs/apk/release/app-release-unsigned.apk` (`1,828,806` bytes), `FatalCount=0` across `adb logcat -d *:E`, and merged `AndroidManifest.xml` audited (`INTERNET` + `RECORD_AUDIO` + path-confined `FileProvider` + `BIND_INPUT_METHOD` + `allowBackup="false"`).

### Previous Phase 7 Verification Highlights
- **Clipboard Engine (`:core:clipboard` — 11 tests)**: Verifies English, Sinhala, mixed-language, and emoji validation (`codePointCount`, 20 KB UTF-8 cap, CRLF normalization preserving ZWJ/ZWNJ), `EXTRA_IS_SENSITIVE` metadata & OTP/card/JWT/API-key/password heuristics, duplicate SHA-256 timestamp refresh, pin limit & expiration preservation, clear-unpinned vs clear-all, debounced Sinhala/English search, clear-on-disable, metadata-only log summaries, and `ClipboardPasteRequest` session-token & password-field guards.
- **Room v3 → v4 Migration & OS Clipboard (`CallistoDatabaseMigrationTest` — Android 15 Emulator)**: `OK (2 tests)` in `8.018s`, verifying real SQLite v3 data survival across `MIGRATION_3_4`, `ClipboardHistoryDao` & `TextSnippetDao` CRUD/Sinhala search/expiry pruning, and Android 15 `ClipboardManager` read/write + `ClipDescription.EXTRA_IS_SENSITIVE` detection.
- **IME Presentation (`CallistoKeyboardViewTest` — Android 15 Emulator)**: `OK (7 tests)` in `19.41s`, verifying Phase 7 clipboard panel toggling, constant keyboard body height, `MinimalLight` theme styling, Sinhala/emoji paste callbacks, snippet insertion, search toolbar mode, and sensitive-field hiding alongside all Phase 1–6 tests.
- **End-to-End Companion App (`CallistoAppInstrumentationTest` — Android 15 Emulator)**: `OK (1 test)` in `62.226s`, covering Onboarding, Theme Store, Custom Theme Studio, Settings, Personal Dictionary, Clipboard settings, and multiline Sinhala `SnippetManagerScreen` creation.
- **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk` (`19,179,783` bytes), `FatalCount=0`, `LeakedClipLines=0` across emulator `logcat`.

### Previous Phase 5–6 Baseline Coverage
- **Voice Typing Engine (`:core:voice` — 9 tests)**: Verifies finite-state transitions (`IDLE -> INITIALIZING -> LISTENING -> PARTIAL_RESULT -> FINAL_RESULT -> IDLE`), rapid double-tap debouncing, stale `sessionId` callback rejection, duplicate final callback deduping, manual confirmation mode, `VoiceTextProcessor` Sinhala NFC & mixed-script preservation + English formatting, sensitive field blocking, input session-switch cancellation, permission grant/denial/permanent-denial/revocation transitions, explicit Sinhala unsupported reporting, and metadata-only log sanitization.
- **Smart Suggestions & AI Engine (`:core:ai` — 16 tests)**: Verifies English prefix matching, Sinhala dictionary & Singlish phonetic ranking, mixed Sinhala-English next-word predictions, typo correction (`OFF`/`CONSERVATIVE`/`BALANCED`, 3+ repeated character collapse, personal-word protection), English grammar/rewrite styles, password/sensitive/opt-out privacy blocks, LRU cache deduplication, timeouts, network errors, HTTP error handling, and `CancellationException` propagation.
- **Engine Phase 5 Flow (`KeyboardEnginePhase5FlowTest` — 6 tests)**: Verifies `how` -> `are` -> `you`/`we`/`they` next-word flow, Balanced autocorrect on Space + immediate Backspace undo, `IME_FLAG_NO_PERSONALIZED_LEARNING` / `TYPE_TEXT_FLAG_NO_SUGGESTIONS` sensitive guarding, suggestion dismissal, and Sentence Assist text replacement.
- **Personal Dictionary & Settings (`PersonalDictionaryViewModelTest`, `SettingsViewModelTest`)**: Verifies adding/searching/removing EN & Sinhala personal vocabulary, blank-input rejection, DataStore persistence for all 9 Phase 5 settings, and suggestion cache clearing.
- **Theme Engine & Contrast (`BuiltInThemesAndContrastTest`, `ThemeManagerTest`)**: Verifies all 10 built-in themes pass WCAG contrast validation, built-in immutability when saving overrides, validation bounds checks, duplication, deletion, and fallback to `Callisto Midnight`.
- **Theme Store & Studio ViewModels (`ThemeStoreViewModelTest`, `CustomThemeStudioViewModelTest`)**: Verifies category/search filtering, custom theme creation/persistence, contrast auto-fix, background style switching, and reset/delete flows.
- **Settings & Preferences (`KeyboardPreferencesRepositoryImplTest`, `SettingsViewModelTest`)**: Verifies DataStore round-trips for theme selection, custom height (`180dp`–`320dp`), width (`85%`–`100%`), key size/spacing/shape, font scale, tap preview, haptic strength, sound level, and restore defaults.
- **Multilingual & Core Engine (`SinhalaTransliterationEngineTest`, `SinhalaDictionaryAndSuggestionsTest`, `UnicodeGraphemeAnalyzerTest`, `MultilingualTypingFlowTest`)**: Verifies all Phase 2–3 layout, editing, Sinhala phonetic (`amma → අම්මා`, `api → අපි`, `mama → මම`, `oyata → ඔයාට`, `kohomada → කොහොමද`, `sinhala → සිංහල`, `gedara → ගෙදර`, `hari → හරි`), Sinhala Direct, and Unicode grapheme protections.

## 2. Static Analysis & Build Validation

- **Android Lint**: Passed (`lintDebug` across all 18 modules -> `BUILD SUCCESSFUL`, **0 lint errors**).
- **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk` (`18,983,175` bytes).
- **AndroidTest APKs**:
  - `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`
  - `keyboard/presentation/build/outputs/apk/androidTest/debug/presentation-debug-androidTest.apk`
- **Merged Manifest Audit**: `app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml` declares only `RECORD_AUDIO` + `<queries>` (`android.speech.RecognitionService`) + `BIND_INPUT_METHOD` on `CallistoKeyboardService` and `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, with `allowBackup="false"` and zero `INTERNET`/`SYSTEM_ALERT_WINDOW`/storage permissions.

## 3. Instrumentation Tests (Android 15 / API 35 x86_64 Emulator)

Executed on `android-35;google_apis;x86_64` (`pixel_7`, `1080x2400`, `420dpi`, `hw.keyboard=no`):

- **`:keyboard:presentation` (`CallistoKeyboardViewTest`)**:
  ```powershell
  adb shell am instrument -w com.callisto.keys.keyboard.presentation.test/androidx.test.runner.AndroidJUnitRunner
  ```
  Result: **`OK (6 tests)` in `4.84s`**.
  Verifies Phase 6 `ToolbarMicButton` visibility & click callback, `LISTENING`/`PARTIAL_RESULT`/`FINAL_RESULT` `✓ Insert` strip rendering inside `FixedToolbarSlot` (`isLayoutRequested == false`), sensitive-field mic hiding, Falling Flowers & Hearts full-screen (`2400px`) / compact toggle collapse, Phase 5 smart suggestions & Sentence Assist, and Phase 1–4 theme switching, touch, long-press, repeat, Shift/Caps Lock, Sinhala Direct/Phonetic, cursor navigation, and accessibility.

- **`:app` (`CallistoAppInstrumentationTest` via `HiltTestRunner`)**:
  ```powershell
  adb shell am instrument -w com.callisto.keys.test/com.callisto.keys.HiltTestRunner
  ```
  Result: **`OK (1 test)` in `38.316s`**.
  Exercises Splash → Onboarding → Dashboard → Theme Store (`Minimal Light`, `Aurora`) → Custom Theme Studio (creating & saving `"Instrumentation Neon"` in Room) → Dashboard → Settings (`Tall`, `Squared`, `Sound on keypress`, `Balanced` autocorrect, AI settings, Voice Typing toggle/stop behavior) → Personal Dictionary (`"CallistoCustom"`) → Dashboard preview (`"Instrumentation Neon · Tall (284dp)"`) → About & Privacy (`"com.callisto.keys"`).

## 4. Live Android 15 IME & Voice Verification

- **Speech Recognition Providers Discovered (`pm query-services -a android.speech.RecognitionService`)**:
  - `com.google.android.as/.app.AiAiSpeechRecognitionService`
  - `com.google.android.tts/.service.GoogleTTSRecognitionService`
- **Permission Flow & Recognizer Startup**:
  - When `RECORD_AUDIO` was revoked, tapping the toolbar Mic button inside Android Settings Search cleanly launched `com.callisto.keys/.VoicePermissionActivity` (`topResumedActivity`).
  - After granting `RECORD_AUDIO` (`appops get com.callisto.keys RECORD_AUDIO` -> `foreground`), tapping Mic invoked `VoiceSessionController` (`voice_session=3 state=INITIALIZING -> LISTENING`) and `AndroidSpeechRecognitionProvider` (`Started voice session=3 onDevice=false`), with `FatalCount=0` and zero spoken text logged.
  - Because the headless x86_64 emulator image lacks downloaded offline speech packs and physical Sinhala microphone audio, `SodaSpeechRecognizer` reported pack unavailability (`error 13`); live Sinhala (`si-LK`) and offline speech pack transcription remain dependent on physical device/provider installation.
