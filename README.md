# Callisto Keys

**Callisto Keys** (`com.callisto.keys`) is a privacy-first, modular, native Android Input Method Editor (IME) built with Kotlin, Jetpack Compose, Clean Architecture, Hilt, DataStore, and a zero-allocation custom Android View keyboard surface.

## Phase 1 Scope

Phase 1 delivers the production-ready foundation of Callisto Keys:

- **Genuine Android IME (`InputMethodService`)** registered with `BIND_INPUT_METHOD`, `res/xml/method.xml`, and full input session lifecycle management (`onCreate`, `onCreateInputView`, `onStartInput`, `onStartInputView`, `onFinishInputView`, `onUpdateSelection`, `onDestroy`).
- **Real Text Insertion Across External Apps**: Safe `InputConnection` commits, UTF-16 surrogate-pair-aware Backspace, selection deletion, Space, Enter/action dispatch, and raw key event fallbacks.
- **Complete Phase 1 Layouts**:
  - QWERTY Alphabet layout (26 letters, long-press digits `1`–`0` on row 1, long-press `?` on `.`, context-aware `@` for email fields and `/` for URI fields).
  - Number layout (`0`–`9` + common punctuation).
  - Symbol layout (extended symbols and currency/punctuation).
  - Dedicated 4×4 `NUMBER_PAD` and `PHONE_PAD` layouts for numeric and phone editors.
- **Shift & Caps Lock**: Single-tap Shift (auto-reverts after committing a letter), double-tap Shift within 350ms for Caps Lock, and long-press Shift to toggle Caps Lock.
- **Responsive Keyboard Height & Multi-Pointer Touch**: Portrait height presets (`Compact` 200dp, `Normal` 228dp, `Comfortable` 256dp, `Tall` 284dp), automatic landscape height capping, overlapping two-thumb touch coordination, and Backspace key repeat.
- **Editor Compatibility & Sensitive Field Handling**: Classifies `TYPE_CLASS_TEXT`, `TYPE_CLASS_NUMBER`, `TYPE_CLASS_PHONE`, email, URI, password, visible password, web password, and multi-line fields. Disables auto-caps and marks the toolbar as `CALLISTO · SECURE INPUT` on password fields.
- **Companion Application (Jetpack Compose + Material 3)**:
  - Animated Splash screen routing based on onboarding state.
  - Step-by-step Onboarding with live enabled/selected status tracking.
  - Dashboard with live IME status, system settings/picker launchers, ephemeral Typing Sandbox, and live interactive keyboard preview.
  - Settings screen backed by local Jetpack DataStore (sound, haptics, height, default layout, theme).
  - About & Privacy screen.

## Technology Stack

- **Language**: Kotlin 2.1.20 (JVM 17)
- **UI**: Jetpack Compose (Material 3) for companion app + Custom Android Views (`CallistoKeyboardView`) for the IME surface
- **Architecture**: Clean Architecture + MVVM (`Presentation → Domain ← Data`)
- **DI**: Hilt 2.56.2 (KSP)
- **Async**: Kotlin Coroutines & Flow
- **Persistence**: Jetpack DataStore Preferences (local-only, singleton across app & IME)
- **Minimum SDK**: API 26 (Android 8.0) | **Target / Compile SDK**: API 35 (Android 15)
- **Testing**: JUnit 4, MockK, Coroutines Test, AndroidX Test, Compose UI Test

## Module Structure

| Module | Type | Responsibility |
| --- | --- | --- |
| `:app` | Android Application | Application class, Hilt entry point, `MainActivity`, navigation graph, splash screen |
| `:core:common` | Kotlin JVM | `AppResult`, `DispatcherProvider`, `TimeProvider`, privacy-safe `CallistoLogger` |
| `:core:designsystem` | Android Library | `CallistoColorTokens`, `KeyboardVisualTokens`, `CallistoTheme`, UI components, `ImeSystemActions` |
| `:core:preferences` | Android Library | Singleton `DataStore<Preferences>` & `CallistoPreferencesDataSource` |
| `:core:testing` | Android Library | `MainDispatcherRule`, `FakeTimeProvider`, fake repositories for tests |
| `:domain` | Kotlin JVM | Pure domain models, repository interfaces, and use cases (zero Android imports) |
| `:data` | Android Library | `KeyboardPreferencesRepositoryImpl`, `AndroidImeStatusRepository`, Hilt `DataModule` |
| `:keyboard:engine` | Kotlin JVM | Pure-Kotlin IME state machine, `InputTypeClassifier`, `InputActionMapper`, `KeyboardLayoutFactory`, `KeyboardEventProcessor` |
| `:keyboard:presentation` | Android Library | `CallistoKeyboardView`, `KeyboardGridView`, `KeyTileView`, `KeyboardToolbarView`, `KeyboardTouchCoordinator`, `KeyboardFeedbackController`, `CallistoKeyboardPreview` |
| `:keyboard:service` | Android Library | `CallistoKeyboardService`, `AndroidInputConnectionHandler`, `EditorInfoMapper`, IME manifest & `method.xml` |
| `:feature:onboarding` | Android Library | `OnboardingScreen`, `OnboardingViewModel` |
| `:feature:dashboard` | Android Library | `DashboardScreen`, `DashboardViewModel` |
| `:feature:settings` | Android Library | `SettingsScreen`, `AboutScreen`, `SettingsViewModel` |

## Development Setup & Build Instructions

### Prerequisites
- JDK 17 (`JAVA_HOME` configured)
- Android SDK with Platform 35 and Build-Tools 35.0.0 (`local.properties` pointing to your SDK)

### Build & Test Commands (Windows)

```powershell
# Run all unit tests
.\gradlew.bat test

# Run Android lint
.\gradlew.bat lintDebug

# Build debug APK
.\gradlew.bat assembleDebug

# Run instrumentation tests on connected emulator or device
.\gradlew.bat connectedDebugAndroidTest
```

### Installing, Enabling, and Selecting Callisto Keys

1. **Install APK**:
   ```powershell
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   ```
2. **Open Callisto Keys** from your app drawer and follow the Onboarding steps:
   - Tap **Enable in Android Settings** (`Settings.ACTION_INPUT_METHOD_SETTINGS`) and toggle **Callisto Keys** on.
   - Return to Callisto Keys and tap **Select Callisto Keys** (`InputMethodManager.showInputMethodPicker()`), then pick **Callisto Keys**.
3. **Verify in any app**: Tap the in-app **Typing Sandbox** or open any external Android app (Messages, Browser, Notes, Search) to type with Callisto Keys.

*(Via ADB for QA automation only)*:
```powershell
adb shell ime enable com.callisto.keys/.keyboard.service.CallistoKeyboardService
adb shell ime set com.callisto.keys/.keyboard.service.CallistoKeyboardService
```

## Privacy Principles

- **Zero `<uses-permission>` declarations** in `app/src/main/AndroidManifest.xml` (no `INTERNET`, no `ACCESS_NETWORK_STATE`, no `BIND_ACCESSIBILITY_SERVICE`, no `SYSTEM_ALERT_WINDOW`).
- **No keystroke logging or telemetry**: `CallistoLogger` and `AndroidInputConnectionHandler` never log typed characters or editor contents.
- **No network transmission or cloud sync**.
- **Password & sensitive field protection**: Disables auto-capitalization and suppresses any learning or personalized state.

See [docs/PRIVACY.md](docs/PRIVACY.md) for the full privacy architecture.

## Current Phase 1 Limitations & Roadmap

Phase 1 intentionally excludes predictive/AI features to keep the core engine rock-solid:
- No Sinhala phonetic conversion or transliteration yet (planned for Phase 2).
- No autocorrect, spellcheck, or next-word prediction dictionary yet.
- No swipe/glide typing, clipboard history, voice input, or emoji/GIF picker yet.

**Phase 2 Roadmap**:
- Modular `TextInputMiddleware` / phonetic composer pipeline inside `:keyboard:engine` for Sinhala & multilingual transliteration.
- On-device dictionary suggestions rendered inside `KeyboardToolbarView`.
- Emoji panel and expanded long-press accented character popups.
