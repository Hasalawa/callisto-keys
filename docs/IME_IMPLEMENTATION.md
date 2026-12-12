# Callisto Keys IME Implementation Guide

## 1. Input View Rendering Strategy Decision

### Options Evaluated
1. **`ComposeView` inside `InputMethodService`**: Requires manually attaching `ViewTreeLifecycleOwner`, `ViewTreeViewModelStoreOwner`, and `ViewTreeSavedStateRegistryOwner` to the IME `Dialog` decor view, managing `WindowRecomposer` disposal across `onFinishInputView`/`onDestroy`, and paying Compose runtime slot-table overhead for ~35 rapidly invalidating key tiles during Shift and touch-press transitions.
2. **Modular Custom Android View Architecture (Selected)**: Composes focused single-responsibility Views (`CallistoKeyboardView` → `KeyboardToolbarView` + `KeyboardGridView` → recycled `KeyTileView`s + `KeyboardIconRenderer` + `KeyboardTouchCoordinator` + `KeyboardFeedbackController`).

### Why Custom Views Were Selected for the IME Surface
- **Fast Cold Startup**: Direct constructor inflation without Compose `WindowRecomposer` initialization keeps `onCreateInputView()` lightweight.
- **Zero Allocation Rendering**: `KeyTileView` pre-allocates `Paint`, `RectF`, and `Path` instances; key press highlights and Shift casing transitions invalidate only dirty tiles.
- **Deterministic Multi-Pointer Input**: `KeyboardTouchCoordinator` intercepts motion events at the grid level so overlapping two-thumb taps commit the earlier non-repeating key immediately when a second finger lands.
- **OEM IME Window Stability**: Avoids `ViewTreeLifecycleOwner` crashes across diverse OEM `InputMethodService` window configurations.
- **Accessibility**: Every `KeyTileView` sets `importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES`, `isClickable = true`, and an explicit `contentDescription` for TalkBack and UI automation.

Meanwhile, the companion application (`:app`, `:feature:*`) uses **Jetpack Compose + Material 3**, and the Dashboard embeds `CallistoKeyboardView` via `AndroidView` (`CallistoKeyboardPreview`) so the preview matches the real IME pixel-for-pixel.

## 2. IME Lifecycle (`CallistoKeyboardService`)

1. `onCreate()`: Initializes `SupervisorJob` service scope, `AndroidInputConnectionHandler`, and `KeyboardEventProcessor`; subscribes to `ObserveKeyboardPreferencesUseCase` and `eventProcessor.state`.
2. `onCreateInputView()`: Instantiates `CallistoKeyboardView`, attaches key/long-press/repeat callbacks, applies current theme & configuration.
3. `onStartInput(attribute, restarting)`: Classifies `EditorInfo` via `EditorInfoMapper` → `InputTypeClassifier`, updates `KeyboardEventProcessor` mode (`ALPHABET`, `NUMBER_PAD`, or `PHONE_PAD`) and `ShiftState`.
4. `onStartInputView(info, restarting)`: Refreshes editor context, theme tokens, and rendered layout before the IME window becomes visible.
5. `onFinishInputView(finishingInput)`: Cancels all active touch timers, repeat loops, and pressed visuals via `cancelActiveTouches()`.
6. `onUpdateSelection(...)`: Lifecycle-compliant override; Phase 1 performs zero text capture or learning.
7. `onConfigurationChanged(newConfig)`: Cancels active touches and triggers re-layout for portrait/landscape adaptation.
8. `onDestroy()`: Cancels active touches, nulls view reference, and cancels `serviceScope`.

## 3. InputConnection Safety & Editor Compatibility

`AndroidInputConnectionHandler` wraps all `InputConnection` calls in null-safe `runCatching` guards:
- **Selection deletion**: Backspace checks `getSelectedText(0)`; if non-empty, replaces selection with `commitText("", 1)` instead of deleting surrounding characters.
- **Surrogate-pair deletion**: Reads at most 2 UTF-16 code units via `getTextBeforeCursor(2, 0)` strictly in-memory (never logged or stored) and deletes 2 code units when `Character.isSurrogatePair` is true.
- **Raw key fallback**: When `EditorInfo.inputType == TYPE_NULL` (`RAW_KEY_INPUT`) or `deleteSurroundingText` returns `false`, dispatches `KEYCODE_DEL` / `KEYCODE_ENTER` via `sendKeyEvent` (`ACTION_DOWN` + `ACTION_UP`).
- **IME Actions**: Maps `IME_ACTION_GO/SEARCH/SEND/NEXT/DONE/PREVIOUS` to `performEditorAction`; respects `IME_FLAG_NO_ENTER_ACTION` and multi-line editors by inserting `\n` instead of submitting prematurely.

## 4. Manifest & Subtype Registration

Registered in `keyboard/service/src/main/AndroidManifest.xml`:
- `android:permission="android.permission.BIND_INPUT_METHOD"` (system-enforced binding permission; never requested from user).
- `android:exported="true"`.
- `<intent-filter>` with `android.view.InputMethod`.
- `<meta-data android:name="android.view.im" android:resource="@xml/method" />`.
