# Callisto Keys IME Implementation Guide

## 1. Input View Rendering Strategy Decision

### Options Evaluated
1. **`ComposeView` inside `InputMethodService`**: Requires manually attaching `ViewTreeLifecycleOwner`, `ViewTreeViewModelStoreOwner`, and `ViewTreeSavedStateRegistryOwner` to the IME `Dialog` decor view, managing `WindowRecomposer` disposal across `onFinishInputView`/`onDestroy`, and incurring Compose slot-table overhead for ~35 rapidly invalidating key tiles.
2. **Modular Custom Android View Architecture (Selected)**: Composes focused single-responsibility Views inside a `FrameLayout` root (`CallistoKeyboardView` → `KeyboardToolbarView` + `KeyboardGridView` → recycled `KeyTileView`s + `KeyPopupOverlayView` + `KeyboardIconRenderer` + `KeyboardTouchCoordinator` + `KeyboardFeedbackController`).

### Why Custom Views Were Selected for the IME Surface
- **Zero-Allocation Drawing**: `KeyTileView`, `KeyboardToolbarView`, `KeyPopupOverlayView`, `KeyboardIconRenderer`, and `KeyboardBackgroundRenderer` pre-allocate `Paint`, `RectF`, `Matrix`, and share process-wide cached `Typeface` instances (`CallistoTypefaces`).
- **Lazy Feedback Lookup & Memory Trim**: `KeyboardFeedbackController` resolves `AudioManager` lazily so initial view construction incurs zero Binder latency when key sounds are disabled; `CallistoKeyboardView.releaseCachedResources()` recycles cached background bitmaps cleanly during `onTrimMemory` and `onDestroy`.
- **Layout Identity Fast-Path & Zero-Relayout Toolbar**: `KeyboardGridView.renderLayout` checks reference equality (`if (layoutModel === newLayout) return`) so transient popup hovers and cursor updates skip tile rebinding completely. `KeyboardToolbarView` hosts a fixed-bounds `FixedToolbarSlot` that toggles visibility (`INVISIBLE`/`VISIBLE`) and relayouts suggestion pills in-place with bounds locked, ensuring `CallistoKeyboardView.isLayoutRequested == false` during active typing, popup previews, and live suggestion updates.
- **Compact Window Bounding**: `CallistoKeyboardService` and `CallistoKeyboardView` measure inside compact height constraints instead of expanding to full screen (`Requested w=1080 h=907` verified on Android 15 `1080x2400`).
- **Deterministic Multi-Pointer & Gesture Routing**: `KeyboardTouchCoordinator` delegates timing to coroutine-based `KeyGestureHandler` (`LongPressHandler` + `RepeatHandler`), handles overlapping two-thumb taps, slide-to-select popups, and Spacebar horizontal cursor dragging.
- **Edge-to-Edge Safe Insets & Accessibility**: `CallistoKeyboardView` applies bottom `WindowInsetsCompat.Type.navigationBars()` padding, while `KeyTileView` and `KeyboardToolbarView` configure `AccessibilityDelegateCompat` `Button` roles, `stateDescription`, and `ACTION_LONG_CLICK` support.

## 2. IME Lifecycle (`CallistoKeyboardService`)

1. `onCreate()`: Initializes `SupervisorJob` `serviceScope`, `AndroidInputConnectionBridge`, `TextEditingController`, `KeyActionDispatcher`, `KeyEventProcessor`, and `HardwareKeyHandler`; warms `SinhalaDictionaryRepository` and `PersonalDictionaryRepository.warmSnapshot()` asynchronously; combines `ObserveKeyboardPreferencesUseCase()` with `ThemeRepository.observeActiveTheme()` to push live theme/layout/feedback/AI settings changes without restarting the IME; and launches a `flatMapLatest` AI trigger pipeline so rapid keystrokes cancel stale remote requests ("switch first, wait second").
2. `onCreateInputView()`: Instantiates `CallistoKeyboardView(this, externalScope = serviceScope)`, applies the current `KeyboardTheme` + `KeyboardPreferences`, and connects `onKeyboardEvent = { eventProcessor.process(it) }`.
3. `onStartInput(attribute, restarting)`: Cancels active touches and dispatches `KeyboardEvent.SessionStarted(EditorInfoMapper.map(attribute), restarting)`.
4. `onStartInputView(info, restarting)`: Dispatches `SessionStarted` + `SessionVisible` and refreshes theme/layout before display.
5. `onFinishInputView(finishingInput)`: Calls `cancelActiveTouches()` (cancelling all coroutine repeat/long-press jobs) and dispatches `KeyboardEvent.SessionFinished`.
6. `onUpdateSelection(...)`: Dispatches `KeyboardEvent.SelectionChanged(newSelStart, newSelEnd, selectedText, textBeforeCursor)` only when selection state requires non-sensitive context/Sentence Assist updates, keeping `CursorController`, `SelectionController`, and smart prediction context synchronized without logging user text.
7. `onKeyDown` / `onKeyUp`: Filters out soft-keyboard synthetic events (`FLAG_SOFT_KEYBOARD`) and routes physical keyboard events to `HardwareKeyHandler` without duplicating printable text commits.
8. `onConfigurationChanged(newConfig)`: Cancels active touches and triggers re-layout for orientation/density changes.
9. `onTrimMemory(level)` / `onDestroy()`: Cancels active touches, calls `keyboardView?.releaseCachedResources()` on trim/teardown, nulls `keyboardView`, and cancels `serviceScope`.

## 3. InputConnection Safety (`AndroidInputConnectionBridge`)

`AndroidInputConnectionBridge` wraps every `InputConnection` call (`commitText`, `setComposingText`, `finishComposingText`, `deleteSurroundingText`, `deleteSurroundingTextInCodePoints`, `getTextBeforeCursor`, `getTextAfterCursor`, `getSelectedText`, `setSelection`, `sendKeyEvent`, `performEditorAction`) in null-safe `runCatching` guards and never logs user text or retrieved surrounding characters.

## 3.1 Multilingual Composing & Language Switching Lifecycle

- **`SINHALA_PHONETIC`**: Letters update `ComposingState.latinBuffer`, compute Sinhala Unicode via `TransliterationEngine`, and push live underlined previews via `setComposingText(text, 1)` without inserting duplicate characters. Space, punctuation, Enter, candidate chip tap, cursor movement, or mode switch commit or finish composing cleanly before continuing.
- **`SINHALA_DIRECT`**: Keys emit Sinhala Unicode directly from `SinhalaDirectLayout`; optional prefix dictionary suggestions update `KeyboardToolbarView` candidates cleanly.
- **Smart Suggestions, Autocorrect & Sentence Assist (`Phase 5`)**:
  - English typing maintains `ComposingState.englishBuffer` + `textBeforeCursorWindow` and evaluates local `SuggestionEngine` candidates instantaneously on each keystroke while dispatching asynchronous optional AI refreshes via `aiTriggerFlow`.
  - In `CONSERVATIVE` / `BALANCED` modes, Space/punctuation can apply high-confidence non-personal corrections via `KeyAction.ReplaceBeforeCursor` while saving `UndoAutocorrectState`; an immediate Backspace (`UndoLastAutocorrect`) restores the exact typed word and cancels suppression for that token.
  - Inline Sentence Assist (`✦ Fix`) opens rewrite/grammar strips inside `FixedToolbarSlot` (`Fix Grammar`, `Fix Spelling`, `Improve`, `Shorter`, `Professional`, `Friendly`) and applies `ApplySentenceAssist` only on explicit tap.

## 4. Manifest & Subtype Registration

Registered in `keyboard/service/src/main/AndroidManifest.xml`:
- `android:permission="android.permission.BIND_INPUT_METHOD"` (system-enforced binding permission; never requested from user).
- `android:exported="true"`.
- `<intent-filter>` with `android.view.InputMethod`.
- `<meta-data android:name="android.view.im" android:resource="@xml/method" />` declaring `en_US` (`English (US) · QWERTY`) and `si_LK` (`Sinhala · Direct & Phonetic`) subtypes.
