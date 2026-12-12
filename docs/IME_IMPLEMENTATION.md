# Callisto Keys IME Implementation Guide

## 1. Input View Rendering Strategy Decision

### Options Evaluated
1. **`ComposeView` inside `InputMethodService`**: Requires manually attaching `ViewTreeLifecycleOwner`, `ViewTreeViewModelStoreOwner`, and `ViewTreeSavedStateRegistryOwner` to the IME `Dialog` decor view, managing `WindowRecomposer` disposal across `onFinishInputView`/`onDestroy`, and incurring Compose slot-table overhead for ~35 rapidly invalidating key tiles.
2. **Modular Custom Android View Architecture (Selected)**: Composes focused single-responsibility Views inside a `FrameLayout` root (`CallistoKeyboardView` → `KeyboardToolbarView` + `KeyboardGridView` → recycled `KeyTileView`s + `KeyPopupOverlayView` + `KeyboardIconRenderer` + `KeyboardTouchCoordinator` + `KeyboardFeedbackController`).

### Why Custom Views Were Selected for the IME Surface
- **Zero-Allocation Drawing**: `KeyTileView`, `KeyboardToolbarView`, `KeyPopupOverlayView`, `KeyboardIconRenderer`, and `KeyboardBackgroundRenderer` pre-allocate `Paint`, `RectF`, `Matrix`, and share process-wide cached `Typeface` instances (`CallistoTypefaces`).
- **Lazy Feedback Lookup & Memory Trim**: `KeyboardFeedbackController` resolves `AudioManager` lazily so initial view construction incurs zero Binder latency when key sounds are disabled; `CallistoKeyboardView.releaseCachedResources()` recycles cached background bitmaps cleanly during `onTrimMemory` and `onDestroy`.
- **Layout Identity Fast-Path**: `KeyboardGridView.renderLayout` checks reference equality (`if (layoutModel === newLayout) return`) so transient popup hovers, cursor updates, and visibility transitions skip tile rebinding completely.
- **Deterministic Multi-Pointer & Gesture Routing**: `KeyboardTouchCoordinator` delegates timing to coroutine-based `KeyGestureHandler` (`LongPressHandler` + `RepeatHandler`), handles overlapping two-thumb taps, slide-to-select popups, and Spacebar horizontal cursor dragging.
- **Edge-to-Edge Safe Insets & Accessibility**: `CallistoKeyboardView` applies bottom `WindowInsetsCompat.Type.navigationBars()` padding, while `KeyTileView` and `KeyboardToolbarView` configure `AccessibilityDelegateCompat` `Button` roles, `stateDescription`, and `ACTION_LONG_CLICK` support.

## 2. IME Lifecycle (`CallistoKeyboardService`)

1. `onCreate()`: Initializes `SupervisorJob` `serviceScope`, `AndroidInputConnectionBridge`, `TextEditingController`, `KeyActionDispatcher`, `KeyEventProcessor`, and `HardwareKeyHandler`; combines `ObserveKeyboardPreferencesUseCase()` with `ThemeRepository.observeActiveTheme()` to push live theme/layout/feedback changes into `CallistoKeyboardView.applyKeyboardTheme(...)` without restarting the IME.
2. `onCreateInputView()`: Instantiates `CallistoKeyboardView(this, externalScope = serviceScope)`, applies the current `KeyboardTheme` + `KeyboardPreferences`, and connects `onKeyboardEvent = { eventProcessor.process(it) }`.
3. `onStartInput(attribute, restarting)`: Cancels active touches and dispatches `KeyboardEvent.SessionStarted(EditorInfoMapper.map(attribute), restarting)`.
4. `onStartInputView(info, restarting)`: Dispatches `SessionStarted` + `SessionVisible` and refreshes theme/layout before display.
5. `onFinishInputView(finishingInput)`: Calls `cancelActiveTouches()` (cancelling all coroutine repeat/long-press jobs) and dispatches `KeyboardEvent.SessionFinished`.
6. `onUpdateSelection(...)`: Dispatches `KeyboardEvent.SelectionChanged(newSelStart, newSelEnd)` so `CursorController` and `SelectionController` track live cursor positions without extracting or logging text.
7. `onKeyDown` / `onKeyUp`: Filters out soft-keyboard synthetic events (`FLAG_SOFT_KEYBOARD`) and routes physical keyboard events to `HardwareKeyHandler` without duplicating printable text commits.
8. `onConfigurationChanged(newConfig)`: Cancels active touches and triggers re-layout for orientation/density changes.
9. `onTrimMemory(level)` / `onDestroy()`: Cancels active touches, calls `keyboardView?.releaseCachedResources()` on trim/teardown, nulls `keyboardView`, and cancels `serviceScope`.

## 3. InputConnection Safety (`AndroidInputConnectionBridge`)

`AndroidInputConnectionBridge` wraps every `InputConnection` call (`commitText`, `setComposingText`, `finishComposingText`, `deleteSurroundingText`, `deleteSurroundingTextInCodePoints`, `getTextBeforeCursor`, `getTextAfterCursor`, `getSelectedText`, `setSelection`, `sendKeyEvent`, `performEditorAction`) in null-safe `runCatching` guards and never logs user text or retrieved surrounding characters.

## 3.1 Multilingual Composing & Language Switching Lifecycle

- **`SINHALA_PHONETIC`**: Letters update `ComposingState.latinBuffer`, compute Sinhala Unicode via `TransliterationEngine`, and push live underlined previews via `setComposingText(text, 1)` without inserting duplicate characters. Space, punctuation, Enter, candidate chip tap, cursor movement, or mode switch commit or finish composing cleanly before continuing.
- **`SINHALA_DIRECT`**: Keys emit Sinhala Unicode directly from `SinhalaDirectLayout`; optional prefix dictionary suggestions update `KeyboardToolbarView` candidates cleanly.
- **Language Persistence**: `CallistoKeyboardService` seeds `SinhalaDictionaryRepository` asynchronously on `dispatcherProvider.io` at startup and persists `lastUsedLanguageMode` across sessions when `rememberLastLanguage` is enabled (never inside sensitive password fields).

## 4. Manifest & Subtype Registration

Registered in `keyboard/service/src/main/AndroidManifest.xml`:
- `android:permission="android.permission.BIND_INPUT_METHOD"` (system-enforced binding permission; never requested from user).
- `android:exported="true"`.
- `<intent-filter>` with `android.view.InputMethod`.
- `<meta-data android:name="android.view.im" android:resource="@xml/method" />` declaring `en_US` (`English (US) · QWERTY`) and `si_LK` (`Sinhala · Direct & Phonetic`) subtypes.
