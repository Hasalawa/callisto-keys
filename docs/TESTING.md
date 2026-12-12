# Callisto Keys Testing & Verification Report

## 1. Automated Unit Tests

Executed via:

```powershell
.\gradlew.bat testDebugUnitTest :core:language:test :keyboard:engine:test :domain:test :core:common:test --console=plain
```

All **57 unit tests** across **13 test suites** passed with **0 failures, 0 errors, and 0 skipped tests**:

| Module | Test Suites | Tests | Passed | Failed | Skipped |
| --- | --- | --- | --- | --- | --- |
| `:core:language` | `SinhalaTransliterationEngineTest` (6), `SinhalaDictionaryAndSuggestionsTest` (4) | 10 | 10 | 0 | 0 |
| `:keyboard:engine` | `InputClassificationTest` (5), `KeyboardLayoutEngineTest` (5), `KeyboardStateReducerTest` (7), `KeyEventProcessorAndGestureTest` (5), `MultilingualTypingFlowTest` (7), `TextEditingControllersTest` (6), `UnicodeGraphemeAnalyzerTest` (8) | 43 | 43 | 0 | 0 |
| `:data` | `KeyboardPreferencesRepositoryImplTest` | 1 | 1 | 0 | 0 |
| `:feature:onboarding` | `OnboardingViewModelTest` | 1 | 1 | 0 | 0 |
| `:feature:dashboard` | `DashboardViewModelTest` | 1 | 1 | 0 | 0 |
| `:feature:settings` | `SettingsViewModelTest` | 1 | 1 | 0 | 0 |

### Key Phase 3 Behaviors Covered by Unit Tests
- **Sinhala Phonetic Transliteration (`SinhalaTransliterationEngineTest`, `MultilingualTypingFlowTest`)**: Verified exact outputs for `amma → අම්මා`, `api → අපි`, `mama → මම`, `oyata → ඔයාට`, `kohomada → කොහොමද`, `sinhala → සිංහල`, `gedara → ගෙදර`, `hari → හරි`, `yanawa → යනවා`, progressive composing updates, Rakaransaya/conjuncts (`ක්‍රම`, `ප්‍රශ්න`, `ශ්‍රී`), `nangi` / `malli`, Backspace recalculation during composition, and post-commit grapheme deletion.
- **Offline Dictionary & Suggestions (`SinhalaDictionaryAndSuggestionsTest`)**: Verified `PrefixTrieDictionary` ranking, Sinhala Direct prefix matching, candidate suppression when disabled or in English mode, and dynamic entry insertion.
- **Sinhala Unicode Safety (`UnicodeGraphemeAnalyzerTest`)**: Verified consonant + vowel signs (`මා`), `ZWJ` conjuncts (`ශ්‍රී`, `ක්‍ර`), `ZWNJ` breaks, emoji adjacent to Sinhala clusters (`මම 😀`, `😀මා`), and cursor movement across Sinhala graphemes.
- **Multilingual Mode & Security (`MultilingualTypingFlowTest`, `SettingsViewModelTest`)**: Verified `මම today office යනවා.` mixed sentence flow without text loss, Sinhala Direct 2-page shift + candidate selection, field-switching composing reset, multiline Enter handling, password-field transliteration/suggestion blocking, and DataStore language preferences.

## 2. Static Analysis & Build Validation

- **Android Lint (`.\gradlew.bat lintDebug`)**: Passed (`BUILD SUCCESSFUL`, **0 lint errors**; only Gradle dependency/API version warnings).
- **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk`.
- **AndroidTest APKs**:
  - `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`
  - `keyboard/presentation/build/outputs/apk/androidTest/debug/presentation-debug-androidTest.apk`
- **Merged Manifest Audit**: `CallistoKeyboardService` registered with `BIND_INPUT_METHOD`, `exported="true"`, `android.view.InputMethod`, and `@xml/method` (`en_US` + `si_LK` subtypes); zero `INTERNET` or invasive permissions.

## 3. Instrumentation Tests (Android 15 / API 35 x86_64 Emulator)

Executed on an Android 15 (`android-35;google_apis;x86_64`, `1080x2400`, `420dpi`) emulator:

- **`:keyboard:presentation` (`CallistoKeyboardViewTest`)**:
  ```powershell
  adb shell am instrument -w -r com.callisto.keys.keyboard.presentation.test/androidx.test.runner.AndroidJUnitRunner
  ```
  Result: **`OK (2 tests)` in `4.495s`**. Verifies Phase 2 touch/long-press/repeat/Shift/layout/accessibility behaviors AND Phase 3 toolbar language switching (`EN` / `සිං` / `සිං Ph`), live phonetic composing (`mama → මම`), candidate suggestion chip tapping, and `SinhalaDirectLayout` tile rendering + Unicode insertion (`ක`).
- **`:app` (`CallistoAppInstrumentationTest` via `HiltTestRunner`)**:
  ```powershell
  adb shell am instrument -w -r com.callisto.keys.test/com.callisto.keys.HiltTestRunner
  ```
  Result: **`OK (1 test)` in `11.452s`** (Splash → Onboarding → Dashboard → Settings persistence → About & Privacy).

## 4. Measured Performance & Live Multi-App Verification

- **Measured Rendering Timings (`CallistoPerf` logcat tag on emulator)**:
  - `cold_inflate_measure_ms = 1590.78 ms`
  - `warm_inflate_measure_ms = 28.19 ms` (lazy-allocated suggestion strip + layout equality guard)
  - `mode_switch_layout_ms = 27.91 ms`
- **Live Verification Across 3 External Android Applications**:
  1. **Files Search (`com.google.android.documentsui`)** — **Sinhala Phonetic (`සිං Ph`)**: Verified live `setComposingText` + suggestion strip rendering + Space commit inserting `කොහොමද සිංහල` (`\u0D9A\u0DDC\u0DC4\u0DDC\u0DB8\u0DAF \u0DC3\u0DD2\u0D82\u0DC4\u0DBD`) into `search_src_text`.
  2. **Settings Search (`com.google.android.settings.intelligence`)** — **Sinhala Direct (`සිං`) + Unicode Backspace**: Tapped direct Sinhala keys `ම ම Space ග ෙ ද ර Space` followed by two Backspace taps (deleting trailing space and `ර`), leaving `මම ගෙද` (`\u0DB8\u0DB8 \u0D9C\u0DD9\u0DAF`).
  3. **Contacts (`com.google.android.contacts`)** — **Mixed Sinhala + English (`සිං Ph` ↔ `EN` ↔ `සිං Ph`)**: Switched modes mid-input without erasing text and verified `මම today යනවා ` (`\u0DB8\u0DB8 today \u0DBA\u0DB1\u0DC0\u0DCF `) inside `First name` plus `PHONE_PAD` typing (`-6-6454964649`) in the Phone field and toolbar cursor navigation.
- **Runtime Memory & Privacy Audit**:
  - `adb shell dumpsys meminfo com.callisto.keys`: `TOTAL PSS: 101339` kB (~98.9 MB), `Views: 75`, `ViewRootImpl: 1`.
  - `adb logcat -d -b crash`: 0 crashes for `com.callisto.keys`.
  - `adb logcat -d -s CallistoKeyboardService:D InputConnBridge:W`: Only editor metadata (`field`, `action`, `sensitive`, `restarting`); zero typed characters logged.
