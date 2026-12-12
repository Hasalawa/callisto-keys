# Callisto Keys Testing & Verification Report

## 1. Automated Unit Tests

Executed via:

```powershell
.\gradlew.bat testDebugUnitTest :keyboard:engine:test :domain:test :core:common:test --console=plain
```

All **23 unit tests** passed with 0 failures and 0 skipped tests:

| Module | Test Suites | Tests | Passed | Failed | Skipped |
| --- | --- | --- | --- | --- | --- |
| `:keyboard:engine` | `InputClassificationTest`, `KeyboardLayoutFactoryTest`, `KeyboardEventProcessorTest` | 19 | 19 | 0 | 0 |
| `:data` | `KeyboardPreferencesRepositoryImplTest` | 1 | 1 | 0 | 0 |
| `:feature:onboarding` | `OnboardingViewModelTest` | 1 | 1 | 0 | 0 |
| `:feature:dashboard` | `DashboardViewModelTest` | 1 | 1 | 0 | 0 |
| `:feature:settings` | `SettingsViewModelTest` | 1 | 1 | 0 | 0 |

### Covered Engine & App Behaviors
- **Input Classification & Action Mapping**: `TYPE_CLASS_TEXT`, `TYPE_CLASS_NUMBER`, `TYPE_CLASS_PHONE`, `TYPE_TEXT_VARIATION_EMAIL_ADDRESS`, `TYPE_TEXT_VARIATION_URI`, password/visible password/web password/numeric password sensitivity (`isSensitive = true`, no auto-cap), `TYPE_TEXT_FLAG_MULTI_LINE` + `IME_FLAG_NO_ENTER_ACTION` mapping to `NEWLINE`, and `TYPE_NULL` raw key input.
- **Layout Generation**: QWERTY alphabet casing, row 1 long-press digits (`1`–`0`), email `@` and URI `/` context keys, Number (`0`–`9` + symbols), Symbol (`~`–`¥`), `NUMBER_PAD`, and `PHONE_PAD` (`0` long-press `+`).
- **Event Processing (MockK `InputConnectionHandler`)**: Single-tap Shift auto-revert, double-tap Shift within 350ms → Caps Lock, outside window → Unshifted, long-press Caps Lock toggle, repeatable Backspace, Space, Enter action + newline fallback, mode switching, and `KeyboardConfiguration.validate()`.
- **DataStore Persistence**: Real file-backed `PreferenceDataStoreFactory` reads/writes across repository instances.
- **ViewModels**: Reactive `StateFlow` updates and explicit error propagation.

## 2. Static Analysis & Build Validation

- **Android Lint (`.\gradlew.bat lintDebug`)**: Passed (`BUILD SUCCESSFUL`, 0 issues in `app/build/reports/lint-results-debug.xml`).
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
  Result: `OK (1 test)` in `0.304s`. Verifies `CallistoKeyboardView` inflation, layout measurement, `KeyTileView` hierarchy, key click callback dispatch, mode switch to `NUMBER`, and sensitive toolbar mode.
- **`:app` (`CallistoAppInstrumentationTest` via `HiltTestRunner`)**:
  ```powershell
  adb shell am instrument -w -r com.callisto.keys.test/com.callisto.keys.HiltTestRunner
  ```
  Result: `OK (1 test)` in `20.621s`. Verifies Splash → Onboarding → Dashboard → Settings (height `Tall` + sound toggle) → Dashboard (`Callisto Graphite · Tall (284dp)` persisted) → About & Privacy flow.

## 4. End-to-End IME & External App Verification

Verified on the running Android 15 emulator:

1. **IME Registration (`adb shell ime list -a`)**:
   - Confirmed `com.callisto.keys/.keyboard.service.CallistoKeyboardService` listed with `mSettingsActivityName=com.callisto.keys.MainActivity`, `mSupportsSwitchingToNextInputMethod=true`, `mSubtypeLocale=en_US`, `mIsAsciiCapable=true`, and `permission=android.permission.BIND_INPUT_METHOD`.
2. **IME Activation & Selection**:
   - Enabled and selected via `ime enable` / `ime set`; companion app Dashboard UI reported `"Ready"` and `"Callisto Keys is enabled and selected as your active keyboard."`.
3. **External Application Input Verification (`com.google.android.settings.intelligence`)**:
   - Opened Android Settings search (`android.settings.APP_SEARCH_SETTINGS`) and focused `open_search_view_edit_text`.
   - Verified `dumpsys input_method` showed `mCurId=com.callisto.keys/.keyboard.service.CallistoKeyboardService`, `mBoundToMethod=true`, `mInputShown=true`, `mIsInputViewShown=true`.
   - Verified `dumpsys window windows` showed `Window InputMethod` owned by `com.callisto.keys` (`1080x839` at `[0,1561,1080,2400]`).
   - Tapped screen coordinates on the rendered `CallistoKeyboardView` (`Shift`, `c`, `a`, `l`, `l`, `i`, `s`, `t`, `o`, `Space`, `?123`, `1`, `2`, `Backspace`).
   - Confirmed via `uiautomator dump` that `com.google.android.settings.intelligence:id/open_search_view_edit_text` contained `text="Callisto 1"`.
4. **Measured Runtime & Privacy Checks**:
   - `adb shell dumpsys meminfo com.callisto.keys`: `TOTAL PSS: 106609` kB (~104.1 MB combined companion Activity + active IME ViewRootImpl), `Views: 103`, `ViewRootImpl: 2`.
   - `adb logcat -d -b crash`: 0 crashes for `com.callisto.keys`.
   - `adb logcat -d` audit: Only lifecycle metadata (`IME service created`, `onStartInput field=TEXT action=SEARCH sensitive=false restarting=false`); zero typed characters logged.
