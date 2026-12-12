# Callisto Keys Testing & Verification Report

## 1. Automated Unit Tests

Executed after final edits via:

```powershell
.\gradlew.bat testDebugUnitTest :core:language:test :keyboard:theme:test :keyboard:engine:test :domain:test :core:common:test --console=plain
```

All **64 unit tests** across **17 test suites** passed with **0 failures, 0 errors, and 0 skipped tests**:

| Module | Test Suites | Tests | Passed | Failed | Skipped |
| --- | --- | --- | --- | --- | --- |
| `:keyboard:theme` | `BuiltInThemesAndContrastTest` (1), `ThemeManagerTest` (4) | 5 | 5 | 0 | 0 |
| `:core:language` | `SinhalaDictionaryAndSuggestionsTest` (4), `SinhalaTransliterationEngineTest` (6) | 10 | 10 | 0 | 0 |
| `:keyboard:engine` | `InputClassificationTest` (5), `KeyboardLayoutEngineTest` (5), `KeyboardStateReducerTest` (7), `KeyEventProcessorAndGestureTest` (5), `MultilingualTypingFlowTest` (7), `TextEditingControllersTest` (6), `UnicodeGraphemeAnalyzerTest` (8) | 43 | 43 | 0 | 0 |
| `:data` | `KeyboardPreferencesRepositoryImplTest` | 1 | 1 | 0 | 0 |
| `:feature:onboarding` | `OnboardingViewModelTest` | 1 | 1 | 0 | 0 |
| `:feature:dashboard` | `DashboardViewModelTest` | 1 | 1 | 0 | 0 |
| `:feature:settings` | `SettingsViewModelTest` | 1 | 1 | 0 | 0 |
| `:feature:themes` | `ThemeStoreViewModelTest` (1), `CustomThemeStudioViewModelTest` (1) | 2 | 2 | 0 | 0 |

### Key Phase 4 & Regression Coverage
- **Theme Engine & Contrast (`BuiltInThemesAndContrastTest`, `ThemeManagerTest`)**: Verifies all 10 built-in themes pass WCAG contrast validation, built-in immutability when saving overrides, validation bounds checks, duplication, deletion, and fallback to `Callisto Midnight`.
- **Theme Store & Studio ViewModels (`ThemeStoreViewModelTest`, `CustomThemeStudioViewModelTest`)**: Verifies category/search filtering, custom theme creation/persistence, contrast auto-fix, background style switching, and reset/delete flows.
- **Settings & Preferences (`KeyboardPreferencesRepositoryImplTest`, `SettingsViewModelTest`)**: Verifies DataStore round-trips for theme selection, custom height (`180dp`–`320dp`), width (`85%`–`100%`), key size/spacing/shape, font scale, tap preview, haptic strength, sound level, and restore defaults.
- **Multilingual & Core Engine (`SinhalaTransliterationEngineTest`, `SinhalaDictionaryAndSuggestionsTest`, `UnicodeGraphemeAnalyzerTest`, `MultilingualTypingFlowTest`)**: Verifies all Phase 2–3 layout, editing, Sinhala phonetic (`amma → අම්මා`, `api → අපි`, `mama → මම`, `oyata → ඔයාට`, `kohomada → කොහොමද`, `sinhala → සිංහල`, `gedara → ගෙදර`, `hari → හරි`), Sinhala Direct, and Unicode grapheme protections.

## 2. Static Analysis & Build Validation

- **Android Lint**: Passed (`lintDebug` across all modules and post-edit `lintDebug` across `:app`, `:feature:themes`, and `:feature:settings` -> `BUILD SUCCESSFUL`, **0 lint errors**).
- **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk` (`18,874,225` bytes).
- **AndroidTest APKs**:
  - `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`
  - `keyboard/presentation/build/outputs/apk/androidTest/debug/presentation-debug-androidTest.apk`
- **Merged Manifest Audit**: `app/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml` declares zero `INTERNET`, `READ_MEDIA_IMAGES`, or storage permissions; only `BIND_INPUT_METHOD` on `CallistoKeyboardService` and `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`.

## 3. Instrumentation Tests (Android 15 / API 35 x86_64 Emulator)

Executed on `android-35;google_apis;x86_64` (`pixel_6`, `1080x2400`, `420dpi`, `hw.keyboard=no`):

- **`:keyboard:presentation` (`CallistoKeyboardViewTest`)**:
  ```powershell
  adb shell am instrument -w -r com.callisto.keys.keyboard.presentation.test/androidx.test.runner.AndroidJUnitRunner
  ```
  Result: **`OK (3 tests)` in `2.048s`**.
  Verifies live application of `MinimalLight`, `Aurora`, `RoseGold`, and custom gradient `KeyboardTheme` instances across English, `SINHALA_PHONETIC`, and `SINHALA_DIRECT` layouts, custom height/width/shape/font-scale geometry, tap preview popup lifecycle (`VISIBLE` on `ACTION_DOWN`, `GONE` on `ACTION_UP`), plus Phase 2–3 touch, long-press, repeat, Shift/Caps Lock, cursor navigation, accessibility, and candidate chip behavior.

- **`:app` (`CallistoAppInstrumentationTest` via `HiltTestRunner`)**:
  ```powershell
  adb shell am instrument -w -r com.callisto.keys.test/com.callisto.keys.HiltTestRunner
  ```
  Result: **`OK (1 test)` in `20.707s`**.
  Exercises Splash → Onboarding → Dashboard → Theme Store (`Minimal Light`, `Aurora`) → Custom Theme Studio (creating & saving `"Instrumentation Neon"` in Room) → Dashboard → Settings (`Tall`, `Squared`, `Sound on keypress`) → Dashboard preview (`"Instrumentation Neon · Tall (284dp)"`) → About & Privacy (`"com.callisto.keys"`).

## 4. Measured Performance & Live Emulator Verification

- **Measured View Latency (`CallistoPerf` logcat tag on emulator)**:
  - `cold_inflate_measure_ms = 7.3164 ms`
  - `warm_inflate_measure_ms = 3.2584 ms`
  - `warm_rebind_measure_ms = 0.148 ms` (live `KeyboardVisualTokens` swap + re-measure/layout)
  - `mode_switch_layout_ms = 2.7613 ms`
- **Live External App Verification (`com.callisto.keys/.keyboard.service.CallistoKeyboardService`)**:
  - `ime enable` / `ime set` bound `CallistoKeyboardService` (`mCurMethodId=com.callisto.keys/.keyboard.service.CallistoKeyboardService`, `mBoundToMethod=true`, `mVisibleBound=true`, `mInputShown=true`).
  - Launching Android Settings Search (`com.google.android.settings.intelligence`) connected `RemoteInputConnectionImpl` to `open_search_view_edit_text` and inserted live taps (`"aszakdk"`) into the external search box under the persisted `Tall (284dp)` configuration.
- **Runtime Memory & Privacy Audit**:
  - `adb shell dumpsys meminfo com.callisto.keys`: `TOTAL PSS: 114083` kB (~111.4 MB) with active IME + host process (`Views: 75`, `ViewRootImpl: 2`, `AppContexts: 8`).
  - `adb logcat -d -b crash`: **0 crashes** for `com.callisto.keys`.
  - `adb logcat -d -s CallistoKeyboardService:D InputConnBridge:W RoomThemeRepo:W KeyboardBgRenderer:W`: Logged only `onStartInput field=TEXT action=SEARCH sensitive=false restarting=false`; zero typed characters logged.
