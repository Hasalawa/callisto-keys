# Callisto Keys Architecture

## 1. Architectural Principles

Callisto Keys follows **Clean Architecture** and **MVVM** across 13 Gradle modules with a strict directed acyclic dependency graph (`Presentation → Domain ← Data`).

```
                      +-------------------+
                      |       :app        |
                      +---------+---------+
                                |
       +------------------------+------------------------+
       |                        |                        |
       v                        v                        v
+--------------+      +------------------+      +------------------+
| :feature:*   |      | :keyboard:service|      |      :data       |
+------+-------+      +--------+---------+      +--------+---------+
       |                       |                         |
       |              +--------+---------+               |
       |              v                  v               |
       |   +---------------------+ +------------------+  |
       |   |:keyboard:presentation| | :keyboard:engine |  |
       |   +----------+----------+ +--------+---------+  |
       |              |                     |            |
       +--------------+----------+----------+------------+
                                 |
                                 v
                           +-----------+
                           |  :domain  |  (Pure Kotlin JVM)
                           +-----+-----+
                                 |
                                 v
                           +-----------+
                           |:core:common| (Pure Kotlin JVM)
                           +-----------+
```

## 2. Layer Responsibilities

### Core Layer (`:core:*`)
- **`:core:common`**: Cross-cutting pure-Kotlin primitives (`AppResult`, `DispatcherProvider`, `TimeProvider`, `CallistoLogger`).
- **`:core:designsystem`**: Centralized design tokens (`CallistoColorTokens`, `KeyboardVisualTokens`), `CallistoTheme`, typography, reusable Compose components, and `ImeSystemActions`.
- **`:core:preferences`**: Singleton `DataStore<Preferences>` (`callisto_keys_preferences.preferences_pb`) with `ReplaceFileCorruptionHandler`, shared safely across `MainActivity` and `CallistoKeyboardService` within the `com.callisto.keys` process.
- **`:core:testing`**: `MainDispatcherRule`, `FakeTimeProvider`, `FakeKeyboardPreferencesRepository`, and `FakeImeStatusRepository`.

### Domain Layer (`:domain`)
- Pure Kotlin JVM module with zero Android framework imports.
- Models: `KeyboardHeightPreset`, `DefaultKeyboardLayout`, `KeyboardThemeMode`, `KeyboardPreferences`, `ImeActivationState`.
- Contracts: `KeyboardPreferencesRepository`, `ImeStatusRepository`.
- Use Cases: `ObserveKeyboardPreferencesUseCase`, `UpdateSoundFeedbackUseCase`, `UpdateHapticFeedbackUseCase`, `UpdateKeyboardHeightUseCase`, `UpdateDefaultLayoutUseCase`, `UpdateThemeModeUseCase`, `CompleteOnboardingUseCase`, `GetImeActivationStateUseCase`.

### Data Layer (`:data`)
- **`KeyboardPreferencesRepositoryImpl`**: Wraps `CallistoPreferencesDataSource` on `dispatchers.io` and surfaces explicit `AppResult` failures.
- **`AndroidImeStatusRepository`**: Queries `InputMethodManager.enabledInputMethodList` and `Settings.Secure.DEFAULT_INPUT_METHOD` (plus `currentInputMethodInfo` on API 34+), and observes `Intent.ACTION_INPUT_METHOD_CHANGED` via `callbackFlow`.

### Keyboard Layer (`:keyboard:*`)
- **`:keyboard:engine`**: Pure Kotlin state machine (`KeyboardEventProcessor`), bitmask classifier (`InputTypeClassifier`, `InputActionMapper`), layout generator (`KeyboardLayoutFactory`), and `InputConnectionHandler` abstraction.
- **`:keyboard:presentation`**: Modular custom Android Views (`CallistoKeyboardView`, `KeyboardToolbarView`, `KeyboardGridView`, `KeyTileView`, `KeyboardIconRenderer`, `KeyboardTouchCoordinator`, `KeyboardFeedbackController`) and Compose preview wrapper (`CallistoKeyboardPreview`).
- **`:keyboard:service`**: Android `InputMethodService` (`CallistoKeyboardService`), `AndroidInputConnectionHandler`, `EditorInfoMapper`, and IME manifest/metadata registration.

### Feature Layer (`:feature:*`)
- **`:feature:onboarding`**: 2-step system activation guide + privacy summary.
- **`:feature:dashboard`**: Live IME readiness status, system launcher buttons, ephemeral typing sandbox, live keyboard preview, and navigation hub.
- **`:feature:settings`**: Sound, haptic, height, layout, and theme controls, plus `AboutScreen`.

## 3. Extensibility for Phase 2+

To add Sinhala phonetic transliteration, autocorrect, or emoji/toolbar panels without rewriting the core:
1. Introduce a `TextCompositionMiddleware` interface in `:keyboard:engine` called by `KeyboardEventProcessor` before `InputConnectionHandler.insertText` when `!editorContext.isSensitive`.
2. Populate `KeyboardToolbarView` with candidate chips driven by a new `StateFlow` in `:keyboard:engine`.
3. Keep `CallistoKeyboardService` and `AndroidInputConnectionHandler` decoupled from language-specific rules.
