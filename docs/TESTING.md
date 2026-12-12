# Callisto Keys Testing & Verification Report

## 1. Automated Unit Tests

Executed via:

```powershell
.\gradlew.bat clean testDebugUnitTest :keyboard:engine:test :domain:test :core:common:test --console=plain
```

All **39 unit tests** passed with 0 failures, 0 errors, and 0 skipped tests:

| Module | Test Suites | Tests | Passed | Failed | Skipped |
| --- | --- | --- | --- | --- | --- |
| `:keyboard:engine` | `InputClassificationTest` (5), `KeyboardLayoutEngineTest` (5), `KeyboardStateReducerTest` (7), `KeyEventProcessorAndGestureTest` (5), `TextEditingControllersTest` (6), `UnicodeGraphemeAnalyzerTest` (7) | 35 | 35 | 0 | 0 |
| `:data` | `KeyboardPreferencesRepositoryImplTest` | 1 | 1 | 0 | 0 |
| `:feature:onboarding` | `OnboardingViewModelTest` | 1 | 1 | 0 | 0 |
| `:feature:dashboard` | `DashboardViewModelTest` | 1 | 1 | 0 | 0 |
| `:feature:settings` | `SettingsViewModelTest` | 1 | 1 | 0 | 0 |

### Covered Phase 2 Engine & Editing Behaviors
- **State Reducer (`KeyboardStateReducerTest`)**: Initial state, single-tap `ONESHOT` auto-reset, double-tap `CAPS_LOCK` within/outside window, Shift/Caps Lock survival across mode switches, punctuation consistency, session reset vs `restarting`, layout identity reuse on transient popup/cursor events, Spacebar cursor drag events.
- **Layout Engine (`KeyboardLayoutEngineTest`)**: Alphabet, Number, Symbol, `NUMBER_PAD`, `PHONE_PAD` generation, proportional row width calculations (`computeKeyWidthsPx`) across phone and tablet widths, invalid `KeySize` / `KeyboardLayout` / `KeyboardConfiguration` validation.
- **Event Pipeline, Gestures & Hardware Keys (`KeyEventProcessorAndGestureTest`)**: End-to-end event dispatch to mocked `TextEditingBridge`, `TestScope` virtual-time verification of `LongPressHandler` and `RepeatHandler` (initial delay, interval repeat, immediate cancellation), cursor drag step accumulator, and `HardwareKeyHandler` pass-through + Caps Lock sync.
- **Unicode & Text Editing (`UnicodeGraphemeAnalyzerTest`, `TextEditingControllersTest`)**: Surrogate pairs (`😀`), combining marks (`e\u0301`), variation selectors (`❤️`), skin-tone modifiers (`👍🏽`), keycap sequences (`1️⃣`), ZWJ emoji (`👩‍💻`, `👨‍👩‍👧‍👦`), adjacent Regional Indicator flag pairs (`🇱🇰🇺🇸`), selection deletion, sensitive-field lookbehind capping, `InputConnection` failure fallbacks, cursor movement + DPAD fallback, selection extension, and editor action fallback.

## 2. Static Analysis & Build Validation

- **Android Lint (`.\gradlew.bat lintDebug`)**: Passed (`BUILD SUCCESSFUL`, **0 issues** across all 10 Android modules).
- **Debug APK (`.\gradlew.bat assembleDebug`)**: Built `app/build/outputs/apk/debug/app-debug.apk`.
- **Merged Manifest Audit** (`app/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml`):
  - `CallistoKeyboardService` registered with `android:permission="android.permission.BIND_INPUT_METHOD"`, `android:exported="true"`, `android.view.InputMethod` intent-filter, and `@xml/method`.
  - Zero `INTERNET`, `ACCESS_NETWORK_STATE`, `BIND_ACCESSIBILITY_SERVICE`, or `SYSTEM_ALERT_WINDOW` permissions.

## 3. Instrumentation Tests (Android 15 / API 35 x86_64 Emulator)

Executed on an Android 15 (`android-35-ext15`, `1080x2400`, `420dpi`) emulator:

- **`:keyboard:presentation` (`CallistoKeyboardViewTest`)**:
  ```powershell
  adb shell am instrument -w -r com.callisto.keys.keyboard.presentation.test/androidx.test.runner.AndroidJUnitRunner
  ```
  Result: `OK (1 test)` in `5.306s`. Verifies `CallistoKeyboardView` inflation/layout, `MotionEvent` key taps, Shift `ONESHOT` + `AccessibilityNodeInfoCompat` (`Button` role + `stateDescription`), long-press popup overlay visibility & release commit, `?123 → =\< → ABC` layout switching, coroutine Backspace continuous repeat & immediate stop on `ACTION_UP`, toolbar cursor left button dispatch, and sensitive password toolbar state.
- **`:app` (`CallistoAppInstrumentationTest` via `HiltTestRunner`)**:
  ```powershell
  adb shell am instrument -w -r com.callisto.keys.test/com.callisto.keys.HiltTestRunner
  ```
  Result: `OK (1 test)` in `43.214s` (Phase 1 regression: Splash → Onboarding → Dashboard → Settings persistence → About & Privacy).

## 4. Measured Performance & Live External-App Verification

- **Measured Rendering Timings (`CallistoPerf` logcat tag on emulator)**:
  - `cold_inflate_measure_ms = 2614.13 ms` (first-in-process debuggable ART classload + `CallistoKeyboardView` construction + measure/layout; improved from `4158.31 ms` prior to caching `CallistoTypefaces`)
  - `warm_inflate_measure_ms = 185.79 ms`
  - `mode_switch_layout_ms = 19.77 ms` (`ALPHABET → NUMBER` tap + measure + layout)
- **Live External Application (`com.google.android.settings.intelligence` / `SearchActivity`)**:
  - Verified `dumpsys input_method` showed `mCurId=com.callisto.keys/.keyboard.service.CallistoKeyboardService`, `mBoundToMethod=true`, `mInputShown=true`, `mIsInputViewShown=true`.
  - Verified `Window InputMethod` owned by `com.callisto.keys` (`1080x902` at `[0,1498,1080,2400]`, including `63px` bottom navigation-bar safe inset).
  - Tapped Shift + `c a l l i s t o` + Space + `?123` + `2 3` + Backspace → Toolbar Cursor Left → `1` → Toolbar Cursor Right + physical `KEYCODE_9`.
  - Confirmed via `uiautomator dump` that `open_search_view_edit_text` contained exact text `"Callisto 129"` (proving real external-app text insertion, mid-string cursor movement, and zero duplicate hardware key insertion).
- **Runtime Memory & Privacy Audit**:
  - `adb shell dumpsys meminfo com.callisto.keys` (active IME service): `TOTAL PSS: 99236` kB (~96.9 MB), `Views: 64`, `ViewRootImpl: 1`.
  - `adb logcat -d -b crash`: 0 crashes for `com.callisto.keys`.
  - `adb logcat -d` audit: Only lifecycle metadata (`IME service created`, `onStartInput field=TEXT action=SEARCH sensitive=false restarting=false`); zero typed characters logged.
