# Callisto Keys Testing & Verification Report

## 1. Automated Unit Tests

Executed after final edits via:

```powershell
.\gradlew.bat clean testDebugUnitTest :core:ai:test :core:language:test :keyboard:theme:test :keyboard:engine:test :domain:test :core:common:test lintDebug assembleDebug assembleDebugAndroidTest :keyboard:presentation:assembleDebugAndroidTest --console=plain
```

All **87 unit tests** across **24 test suites** passed with **0 failures, 0 errors, and 0 skipped tests**:

| Module | Test Suites | Tests | Passed | Failed | Skipped |
| --- | --- | --- | --- | --- | --- |
| `:core:ai` | `EnglishAndMixedSuggestionsTest` (5), `AutocorrectionEngineTest` (3), `GrammarAndRewriteEngineTest` (2), `AIPrivacyManagerTest` (3), `AIProviderAndOrchestrationTest` (3) | 16 | 16 | 0 | 0 |
| `:keyboard:theme` | `BuiltInThemesAndContrastTest` (1), `ThemeManagerTest` (4) | 5 | 5 | 0 | 0 |
| `:core:language` | `SinhalaDictionaryAndSuggestionsTest` (4), `SinhalaTransliterationEngineTest` (6) | 10 | 10 | 0 | 0 |
| `:keyboard:engine` | `InputClassificationTest` (5), `KeyboardEnginePhase5FlowTest` (6), `KeyboardLayoutEngineTest` (5), `KeyboardStateReducerTest` (7), `KeyEventProcessorAndGestureTest` (5), `MultilingualTypingFlowTest` (7), `TextEditingControllersTest` (6), `UnicodeGraphemeAnalyzerTest` (8) | 49 | 49 | 0 | 0 |
| `:data` | `KeyboardPreferencesRepositoryImplTest` | 1 | 1 | 0 | 0 |
| `:feature:onboarding` | `OnboardingViewModelTest` | 1 | 1 | 0 | 0 |
| `:feature:dashboard` | `DashboardViewModelTest` | 1 | 1 | 0 | 0 |
| `:feature:settings` | `PersonalDictionaryViewModelTest` (1), `SettingsViewModelTest` (1) | 2 | 2 | 0 | 0 |
| `:feature:themes` | `ThemeStoreViewModelTest` (1), `CustomThemeStudioViewModelTest` (1) | 2 | 2 | 0 | 0 |

### Key Phase 5 & Regression Coverage
- **Smart Suggestions & AI Engine (`:core:ai` — 16 tests)**: Verifies English prefix matching, Sinhala dictionary & Singlish phonetic ranking, mixed Sinhala-English next-word predictions, typo correction (`OFF`/`CONSERVATIVE`/`BALANCED`, 3+ repeated character collapse, personal-word protection), English grammar/rewrite styles, password/sensitive/opt-out privacy blocks, LRU cache deduplication, timeouts, network errors, HTTP error handling, and `CancellationException` propagation.
- **Engine Phase 5 Flow (`KeyboardEnginePhase5FlowTest` — 6 tests)**: Verifies `how` -> `are` -> `you`/`we`/`they` next-word flow, Balanced autocorrect on Space + immediate Backspace undo, `IME_FLAG_NO_PERSONALIZED_LEARNING` / `TYPE_TEXT_FLAG_NO_SUGGESTIONS` sensitive guarding, suggestion dismissal, and Sentence Assist text replacement.
- **Personal Dictionary & Settings (`PersonalDictionaryViewModelTest`, `SettingsViewModelTest`)**: Verifies adding/searching/removing EN & Sinhala personal vocabulary, blank-input rejection, DataStore persistence for all 9 Phase 5 settings, and suggestion cache clearing.
- **Theme Engine & Contrast (`BuiltInThemesAndContrastTest`, `ThemeManagerTest`)**: Verifies all 10 built-in themes pass WCAG contrast validation, built-in immutability when saving overrides, validation bounds checks, duplication, deletion, and fallback to `Callisto Midnight`.
- **Theme Store & Studio ViewModels (`ThemeStoreViewModelTest`, `CustomThemeStudioViewModelTest`)**: Verifies category/search filtering, custom theme creation/persistence, contrast auto-fix, background style switching, and reset/delete flows.
- **Settings & Preferences (`KeyboardPreferencesRepositoryImplTest`, `SettingsViewModelTest`)**: Verifies DataStore round-trips for theme selection, custom height (`180dp`–`320dp`), width (`85%`–`100%`), key size/spacing/shape, font scale, tap preview, haptic strength, sound level, and restore defaults.
- **Multilingual & Core Engine (`SinhalaTransliterationEngineTest`, `SinhalaDictionaryAndSuggestionsTest`, `UnicodeGraphemeAnalyzerTest`, `MultilingualTypingFlowTest`)**: Verifies all Phase 2–3 layout, editing, Sinhala phonetic (`amma → අම්මා`, `api → අපි`, `mama → මම`, `oyata → ඔයාට`, `kohomada → කොහොමද`, `sinhala → සිංහල`, `gedara → ගෙදර`, `hari → හරි`), Sinhala Direct, and Unicode grapheme protections.

## 2. Static Analysis & Build Validation

- **Android Lint**: Passed (`lintDebug` across all 17 modules -> `BUILD SUCCESSFUL`, **0 lint errors**).
- **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk` (`18,868,247` bytes).
- **AndroidTest APKs**:
  - `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`
  - `keyboard/presentation/build/outputs/apk/androidTest/debug/presentation-debug-androidTest.apk`
- **Merged Manifest Audit**: `app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml` declares zero `INTERNET`, `READ_MEDIA_IMAGES`, or storage permissions; only `BIND_INPUT_METHOD` on `CallistoKeyboardService` and `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, with `allowBackup="false"`.

## 3. Instrumentation Tests (Android 15 / API 35 x86_64 Emulator)

Executed on `android-35;google_apis;x86_64` (`pixel_7`, `1080x2400`, `420dpi`, `hw.keyboard=no`):

- **`:keyboard:presentation` (`CallistoKeyboardViewTest`)**:
  ```powershell
  adb shell am instrument -w com.callisto.keys.keyboard.presentation.test/androidx.test.runner.AndroidJUnitRunner
  ```
  Result: **`OK (4 tests)` in `15.066s`**.
  Verifies Phase 5 English next-word suggestions (`how are ` → `you`/`we`/`they`), suggestion tap commit, dismissal, Sentence Assist fix commit, compact `AT_MOST(2400)` bounds (`< 1200px`), and `isLayoutRequested == false` during active typing/suggestion/popup transitions, alongside Phase 1–4 theme switching (`MinimalLight`, `Aurora`, `RoseGold`, custom theme), touch, long-press, repeat, Shift/Caps Lock, Sinhala Direct/Phonetic, cursor navigation, and accessibility.

- **`:app` (`CallistoAppInstrumentationTest` via `HiltTestRunner`)**:
  ```powershell
  adb shell am instrument -w com.callisto.keys.test/com.callisto.keys.HiltTestRunner
  ```
  Result: **`OK (1 test)` in `51.049s`**.
  Exercises Splash → Onboarding → Dashboard → Theme Store (`Minimal Light`, `Aurora`) → Custom Theme Studio (creating & saving `"Instrumentation Neon"` in Room) → Dashboard → Settings (`Tall`, `Squared`, `Sound on keypress`, `Balanced` autocorrect, AI settings visibility) → Personal Dictionary (adding `"CallistoCustom"` locally) → Dashboard preview (`"Instrumentation Neon · Tall (284dp)"`) → About & Privacy (`"com.callisto.keys"`).

## 4. Live Android 15 IME Verification & Runtime Privacy Audit

- **Live External App Verification (`com.callisto.keys/.keyboard.service.CallistoKeyboardService`)**:
  - `ime enable` / `ime set` bound `CallistoKeyboardService` (`mCurMethodId=com.callisto.keys/.keyboard.service.CallistoKeyboardService`, `mHaveConnection=true`, `mBoundToMethod=true`, `mVisibleBound=true`, `mInputShown=true`).
  - Launching Android Settings (`com.android.settings/.Settings`) and focusing the Search `EditText` attached `CallistoKeyboardService` at compact window bounds (`Requested w=1080 h=907`) and committed a live keystroke tap (`"g"`) into the search box.
- **Runtime Memory & Privacy Audit**:
  - `adb shell dumpsys meminfo com.callisto.keys` while IME view was shown: `TOTAL PSS: 114166` kB (`Views: 70`, `ViewRootImpl: 1`).
  - `adb logcat -d`: **`FatalCount=0`** (0 crashes) and **`TypedTextLeakMatches=0`** across 44 `com.callisto.keys` log lines (`CallistoPidLogLines=44`).
