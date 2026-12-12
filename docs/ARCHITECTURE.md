# Callisto Keys Architecture

## 1. Architectural Principles

Callisto Keys follows **Clean Architecture** and **MVVM** across 14 Gradle modules with a strict directed acyclic dependency graph (`Presentation → Domain ← Data`).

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
- **`:core:common`**: Pure-Kotlin primitives (`AppResult`, `DispatcherProvider`, `TimeProvider`, `CallistoLogger`).
- **`:core:designsystem`**: Centralized design tokens (`CallistoColorTokens`, `KeyboardVisualTokens`), `CallistoTheme`, typography, reusable Compose components, and `ImeSystemActions`.
- **`:core:language`**: Pure-Kotlin Sinhala transliteration engine (`RuleBasedSinhalaTransliterationEngine`), rule definitions (`SinhalaTransliterationRules`), Unicode normalization (`SinhalaNormalizationService`), `SinhalaSeedDictionary`, in-memory `PrefixTrieDictionary`, and `WordCandidateProvider` (`OfflineWordCandidateProvider`).
- **`:core:preferences`**: Singleton `DataStore<Preferences>` (`callisto_keys_preferences.preferences_pb`) with `ReplaceFileCorruptionHandler`, shared safely across `MainActivity` and `CallistoKeyboardService`.
- **`:core:testing`**: `MainDispatcherRule`, `FakeTimeProvider`, `FakeKeyboardPreferencesRepository`, and `FakeImeStatusRepository`.

### Domain Layer (`:domain`)
- Pure Kotlin JVM module with zero Android framework imports.
- Models, repository interfaces, and 8 use cases governing preferences and system IME activation status.

### Data Layer (`:data`)
- **`KeyboardPreferencesRepositoryImpl`**: Wraps `CallistoPreferencesDataSource` on `dispatchers.io` and returns explicit `AppResult` outcomes.
- **`RoomSinhalaDictionaryRepository`**: Wraps Room `CallistoDatabase` (`sinhala_dictionary`, `dictionary_metadata`) and maintains an atomic `@Volatile PrefixTrieDictionary` cache for zero-blocking main-thread lookups.
- **`AndroidImeStatusRepository`**: Queries `InputMethodManager.enabledInputMethodList` and `Settings.Secure.DEFAULT_INPUT_METHOD` (plus `currentInputMethodInfo` on API 34+) and observes `Intent.ACTION_INPUT_METHOD_CHANGED`.

### Keyboard Layer (`:keyboard:*`)
- **`:keyboard:engine`**: Modular pure-Kotlin engine organized into `config/`, `state/`, `layout/`, `editing/`, `event/`, and `gesture/` — see [docs/KEYBOARD_ENGINE.md](KEYBOARD_ENGINE.md).
- **`:keyboard:presentation`**: Modular custom Android Views (`CallistoKeyboardView`, `KeyboardToolbarView`, `KeyboardGridView`, `KeyTileView`, `KeyPopupOverlayView`, `KeyboardIconRenderer`, `KeyboardTouchCoordinator`, `KeyboardFeedbackController`, `CallistoTypefaces`) and Compose preview (`CallistoKeyboardPreview`).
- **`:keyboard:service`**: Android `InputMethodService` (`CallistoKeyboardService`), `AndroidInputConnectionBridge`, `EditorInfoMapper`, and IME manifest/metadata registration.

### Feature Layer (`:feature:*`)
- **`:feature:onboarding`**: 2-step system activation guide + privacy summary.
- **`:feature:dashboard`**: Live IME readiness status, system launcher buttons, ephemeral typing sandbox, live interactive keyboard preview, and navigation hub.
- **`:feature:settings`**: Sound, haptic, height, layout, and theme controls, plus `AboutScreen`.

## 3. Detailed Design Documents

- [Keyboard Engine Architecture](KEYBOARD_ENGINE.md)
- [Dynamic Keyboard Layouts](KEYBOARD_LAYOUTS.md)
- [Interactions, Gestures & Text Editing](KEYBOARD_INTERACTIONS.md)
- [IME Service & InputConnection Strategy](IME_IMPLEMENTATION.md)
- [Sinhala Transliteration Engine](SINHALA_TRANSLITERATION.md)
- [Offline Sinhala Dictionary](SINHALA_DICTIONARY.md)
- [Privacy & Permission Audit](PRIVACY.md)
