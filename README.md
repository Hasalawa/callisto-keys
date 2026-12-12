# Callisto Keys

**Callisto Keys** (`com.callisto.keys`) is a privacy-first, modular, native Android Input Method Editor (IME) built with Kotlin, Jetpack Compose, Clean Architecture, Hilt, DataStore, and a low-latency custom Android View keyboard surface.

## Phase 1–4 Capabilities

Callisto Keys delivers a complete production-ready IME foundation (Phase 1), an advanced core keyboard engine & interaction system (Phase 2), a **Sinhala + English Multilingual Typing Engine** (Phase 3), and **Premium UI, Themes & Keyboard Customization** (Phase 4):

- **Genuine Android IME (`InputMethodService`)** registered with `BIND_INPUT_METHOD`, `res/xml/method.xml`, and full lifecycle management (`onCreate`, `onCreateInputView`, `onStartInput`, `onStartInputView`, `onFinishInputView`, `onUpdateSelection`, `onKeyDown`/`onKeyUp`, `onConfigurationChanged`, `onDestroy`).
- **Predictable State Machine (`KeyboardStateReducer`)**: Immutable `KeyboardState` (`mode`, `shiftState`, `languageTag`, `editorConfiguration`, `cursorState`, `interactionState`, `layout`, `configuration`) with layout reference-identity preservation across transient popup/cursor/visibility events.
- **Dynamic Layout Engine (`KeyboardLayoutEngine`)**:
  - `AlphabetLayout`: QWERTY rows, top-row long-press digits `1`–`0`, Shift/Caps Lock styling, Spacebar cursor-drag key, context-aware `,`/`@`/`/` and `.` long-press punctuation popups.
  - `NumberLayout`: Digits `0`–`9`, arithmetic operators, punctuation, and `=\<` symbol toggle.
  - `SymbolLayout`: Brackets, currency symbols (`$ € £ ¥ ₹`), math/special symbols (`± × ÷ √ π`), and mode switches.
  - `NumericPadLayout`: Clean 4×4 `NUMBER_PAD` and `PHONE_PAD` (long-press `0` → `+`) without inappropriate text punctuation.
- **Advanced Shift & Caps Lock**: Single tap → `ONESHOT` (auto-resets after normal character commit), double-tap within 350ms or long-press Shift → `CAPS_LOCK`, and Shift state preservation across layout switches.
- **Coroutine Long-Press & Backspace Repeat (`KeyGestureHandler`)**: Lifecycle-safe `LongPressHandler` and `RepeatHandler` bound to the IME/View `CoroutineScope` with immediate cancellation on release, input finish, or destruction.
- **Unicode-Safe Editing & Cursor Navigation**:
  - `UnicodeGraphemeAnalyzer` preserves UTF-16 surrogate pairs, combining marks, variation selectors, keycaps, skin-tone modifiers, ZWJ emoji sequences, and flag pairs during deletion and cursor movement.
  - `DeleteController`, `CursorController`, `SelectionController`, and `TextEditingController` manage selection replacement, grapheme-safe Backspace, `setSelection` cursor movement with `DPAD_LEFT`/`DPAD_RIGHT` fallbacks, and safe multiline/action handling.
  - Dedicated accessible toolbar cursor buttons (`←` / `→`) plus Spacebar long-press/horizontal drag cursor navigation.
- **Hardware Keyboard Support (`HardwareKeyHandler`)**: Syncs physical Caps Lock and avoids duplicate character commits on pass-through physical typing.
- **Responsive UI, Safe Areas & Accessibility**: Portrait height presets (`200dp`–`284dp`), landscape height capping, Android 15 edge-to-edge bottom navigation-bar inset padding, cached `Typeface` instances (`CallistoTypefaces`), `KeyPopupOverlayView`, and `AccessibilityNodeInfoCompat` `Button` roles + `stateDescription`.
- **Companion Application (Jetpack Compose + Material 3)**: Animated Splash, 2-step Onboarding, Dashboard with live readiness + ephemeral Typing Sandbox + live interactive keyboard preview, Settings (DataStore + Sinhala/Language preferences), and About/Privacy.
- **Multilingual Typing (`:core:language`)**:
  - **English QWERTY (`EN`)**: Standard QWERTY layout preserving all Phase 2 Shift, Caps Lock, and editor-aware behaviors.
  - **Sinhala Direct (`සිං`)**: Dedicated 2-page Sinhala Unicode layout (`SinhalaDirectLayout`) keeping Direct key presses independent of phonetic transliteration.
  - **Sinhala Phonetic (`සිං Ph`)**: Deterministic longest-valid-match transliteration engine (`RuleBasedSinhalaTransliterationEngine`) updating live composing text via `InputConnection.setComposingText()` and committing cleanly on Space/punctuation/Enter/candidate selection.
  - **Mixed Sinhala + English Typing**: Compact toolbar switcher (`EN` | `සිං` | `සිං Ph` + Globe cycle key) switches modes mid-sentence without erasing existing text.
  - **Offline Sinhala Dictionary & Suggestions**: Room (`CallistoDatabase`) + lock-free in-memory `PrefixTrieDictionary` powering fast keystroke candidate suggestions (`OfflineWordCandidateProvider`) without main-thread SQLite I/O.
  - **Sinhala Unicode Safety**: `SinhalaNormalizationService` (NFC) + `UnicodeGraphemeAnalyzer` preserving Sinhala vowel signs, halant, `ZWJ` conjuncts (`ශ්‍රී`, `ක්‍ර`), `ZWNJ`, and emoji-adjacent clusters during cursor movement and Backspace.
- **Theme Engine & Customization (`:keyboard:theme`, `:feature:themes`)**:
  - **10 WCAG-Verified Built-In Themes**: `Callisto Midnight`, `Arctic Blue`, `Nebula Purple`, `Obsidian`, `Aurora`, `Minimal Light`, `Ocean`, `Emerald`, `Rose Gold`, and `Classic` (`BuiltInThemes`).
  - **Theme Store & Custom Theme Studio**: Interactive preview grid using live `CallistoThemePreview` components (no static screenshots), category & search filtering, color pickers, gradient/pattern/Android Photo Picker wallpaper backgrounds + dark overlay scrim, key geometry sliders, WCAG contrast validator + auto-fix, and Room v2 persistence (`CustomThemeEntity`).
  - **Layout, Haptic & Audio Customization**: Adaptive height presets (`200dp`–`284dp`) + custom height (`180dp`–`320dp`), width (`85%`–`100%`), key size, spacing, key shape (`Squared`/`Soft`/`Rounded`), font scale, tap preview popup toggle, haptic strength, and sound volume presets — applied reactively to the open IME without service restart.

## Technology Stack

- **Language**: Kotlin 2.1.20 (JVM 17)
- **UI**: Jetpack Compose (Material 3 + dual Light/Dark `CallistoTheme`) for companion app + Custom Android Views (`CallistoKeyboardView`) for the IME surface
- **Architecture**: Clean Architecture + MVVM (`Presentation → Domain ← Data`) across 16 Gradle modules
- **DI**: Hilt 2.56.2 (KSP)
- **Async**: Kotlin Coroutines & Flow
- **Persistence**: Jetpack DataStore Preferences (local-only settings) + Room 2.7.1 (`CallistoDatabase` v2 with `MIGRATION_1_2` for Sinhala dictionary + custom themes) + `PrefixTrieDictionary` + downsampled local wallpaper storage (`KeyboardBackgroundImageStorage`)
- **Minimum SDK**: API 26 (Android 8.0) | **Target / Compile SDK**: API 35 (Android 15)
- **Testing**: JUnit 4, MockK, Coroutines Test, AndroidX Test, Compose UI Test

## Module Structure

| Module | Type | Responsibility |
| --- | --- | --- |
| `:app` | Android Application | Application class, Hilt entry point, `MainActivity`, navigation graph, splash screen |
| `:core:common` | Kotlin JVM | `AppResult`, `DispatcherProvider`, `TimeProvider`, privacy-safe `CallistoLogger` |
| `:core:designsystem` | Android Library | `CallistoColorTokens`, `KeyboardVisualTokens`, dual light/dark `CallistoTheme`, reusable UI components (`CallistoButton`, `CallistoSlider`, `CallistoColorPicker`, `CallistoThemePreview`, etc.), `ImeSystemActions` |
| `:core:language` | Kotlin JVM | `RuleBasedSinhalaTransliterationEngine`, `SinhalaTransliterationRules`, `SinhalaNormalizationService`, `SinhalaSeedDictionary`, `PrefixTrieDictionary`, `OfflineWordCandidateProvider` |
| `:core:preferences` | Android Library | Singleton `DataStore<Preferences>` & `CallistoPreferencesDataSource` |
| `:core:testing` | Android Library | `MainDispatcherRule`, `FakeTimeProvider`, fake repositories for tests |
| `:domain` | Kotlin JVM | Pure domain models (`LanguageMode`, `SinhalaInputMethod`, etc.), repository interfaces, and use cases (zero Android imports) |
| `:data` | Android Library | `KeyboardPreferencesRepositoryImpl`, `RoomSinhalaDictionaryRepository`, `CallistoDatabase`, `AndroidImeStatusRepository`, Hilt `DataModule` |
| `:keyboard:engine` | Kotlin JVM | Modular engine (`config/`, `state/`, `layout/`, `editing/`, `event/`, `gesture/`) |
| `:keyboard:theme` | Kotlin JVM | Pure-Kotlin theme engine (`KeyboardTheme`, `BuiltInThemes`, `ThemeContrastValidator`, `ThemeManager`, `ThemeRepository`, `BackgroundImageImporter`) |
| `:keyboard:presentation` | Android Library | `CallistoKeyboardView`, `KeyboardBackgroundRenderer`, `KeyboardToolbarView`, `KeyboardGridView`, `KeyTileView`, `KeyPopupOverlayView`, `KeyboardTouchCoordinator`, `CallistoKeyboardPreview` |
| `:keyboard:service` | Android Library | `CallistoKeyboardService`, `AndroidInputConnectionBridge`, `EditorInfoMapper`, IME manifest & `method.xml` |
| `:feature:onboarding` | Android Library | `OnboardingScreen`, `OnboardingViewModel` |
| `:feature:dashboard` | Android Library | `DashboardScreen`, `DashboardViewModel` |
| `:feature:settings` | Android Library | Categorized `SettingsScreen`, `AboutScreen`, `SettingsViewModel` |
| `:feature:themes` | Android Library | `ThemeStoreScreen`, `ThemeStoreViewModel`, `CustomThemeStudioScreen`, `CustomThemeStudioViewModel` |

## Development Setup & Build Instructions

```powershell
# Clean and run all unit tests
.\gradlew.bat clean testDebugUnitTest :core:language:test :keyboard:theme:test :keyboard:engine:test :domain:test :core:common:test --console=plain

# Run Android lint across all modules
.\gradlew.bat lintDebug --console=plain

# Build debug APK
.\gradlew.bat assembleDebug --console=plain

# Run instrumentation tests on connected emulator or device
.\gradlew.bat connectedDebugAndroidTest
```

### Installing, Enabling, and Selecting Callisto Keys

1. Install `app\build\outputs\apk\debug\app-debug.apk`.
2. Open **Callisto Keys**, tap **Enable in Android Settings** (`Settings.ACTION_INPUT_METHOD_SETTINGS`), toggle **Callisto Keys** on, return, and tap **Select Callisto Keys** (`showInputMethodPicker()`).
3. Test in the Dashboard **Typing Sandbox** or any external Android app.

## Documentation

- [Architecture Overview](docs/ARCHITECTURE.md)
- [Design System](docs/DESIGN_SYSTEM.md)
- [Theme & Customization System](docs/THEME_SYSTEM.md)
- [IME Implementation Guide](docs/IME_IMPLEMENTATION.md)
- [Keyboard Engine Design](docs/KEYBOARD_ENGINE.md)
- [Dynamic Keyboard Layouts](docs/KEYBOARD_LAYOUTS.md)
- [Keyboard Interactions & Editing](docs/KEYBOARD_INTERACTIONS.md)
- [Privacy Architecture](docs/PRIVACY.md)
- [Sinhala Transliteration Engine](docs/SINHALA_TRANSLITERATION.md)
- [Offline Sinhala Dictionary](docs/SINHALA_DICTIONARY.md)
- [Testing & Verification Report](docs/TESTING.md)

## Current Scope & Future Roadmap (Phase 5+)

Phase 4 deliberately excludes predictive AI and cloud features:
- No cloud/AI-powered next-word predictions, English autocorrect, voice typing, clipboard history manager, GIF search, swipe/glide typing, online theme marketplace, or cloud theme synchronization.
