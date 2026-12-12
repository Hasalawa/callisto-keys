# Callisto Keys Interaction & Text Editing Architecture

## 1. Event-Processing Pipeline

```
Touch MotionEvent / Accessibility Click / Toolbar Cursor Button
        ↓
KeyboardTouchCoordinator (multi-pointer tracking + KeyGestureHandler coroutines)
        ↓
KeyboardEvent (KeyPress / KeyLongPress / KeyRepeat / PopupOption* / SpacebarCursor*)
        ↓
KeyEventProcessor → KeyboardStateReducer (immutable KeyboardState + List<KeyAction>)
        ↓
KeyActionDispatcher → TextEditingController (Delete / Cursor / Selection)
        ↓
TextEditingBridge (AndroidInputConnectionBridge → android.view.inputmethod.InputConnection)
```

## 2. Shift & Caps Lock State Machine

- `ShiftState.OFF` → single Shift tap → `ShiftState.ONESHOT` (uppercases the next alphabetic commit, then auto-resets to `OFF`).
- `ShiftState.ONESHOT` → second Shift tap within `doubleTapShiftWindowMs` (350ms) → `ShiftState.CAPS_LOCK`.
- `ShiftState.ONESHOT` → second Shift tap after 350ms → `ShiftState.OFF`.
- Long-press Shift → `CapsLockToggle` (`OFF` / `ONESHOT` ↔ `CAPS_LOCK`).
- Switching between `ALPHABET`, `NUMBER`, and `SYMBOL` preserves `ShiftState` (`ONESHOT` or `CAPS_LOCK`), and punctuation commits never break `CAPS_LOCK`.

## 3. Coroutine Long-Press & Backspace Repeat Lifecycle

- `LongPressHandler` and `RepeatHandler` run strictly inside the view/service `CoroutineScope` (never `GlobalScope` or unmanaged `Handler` timers).
- Holding Backspace commits one deletion immediately, waits `repeatInitialDelayMs` (400ms), then repeats every `repeatIntervalMs` (55ms) until `ACTION_UP`, `ACTION_CANCEL`, `onFinishInputView()`, `onStartInput()`, `onConfigurationChanged()`, or `onDestroy()`.
- Long-pressing keys with `longPressOptions` (e.g., top-row letters `q..p` for digits `1..0`, `.` for `. ? ! , : ; - ' "`, `,` / `@` / `/`, `$`, `+`, `-`) displays `KeyPopupOverlayView`; sliding horizontally highlights options (`PopupOptionHover`) and lifting commits the selected option (`PopupOptionCommit`).

## 4. Unicode-Safe Deletion & Cursor Navigation

- `UnicodeGraphemeAnalyzer` detects full user-perceived grapheme clusters backward and forward:
  - UTF-16 surrogate pairs (`😀`)
  - Combining diacritical marks (`e\u0301`)
  - Variation selectors (`❤️`)
  - Skin-tone modifiers (`👍🏽`)
  - Keycap sequences (`1️⃣`)
  - ZWJ sequences (`👩‍💻`, `👨‍👩‍👧‍👦`)
  - Regional Indicator flag pairs (`🇱🇰`, `🇺🇸`, handling adjacent flag parity)
- `DeleteController` removes active selections first (`getSelectedText()` → `commitText("", 1)`), reads bounded in-memory context (`2` chars max in sensitive password fields, `32` chars otherwise), deletes the exact grapheme cluster UTF-16 length, and falls back gracefully (`deleteSurroundingTextInCodePoints(1, 0)` → `deleteSurroundingText(1, 0)` → `KeyEvent.KEYCODE_DEL`).
- `CursorController` moves left/right across grapheme clusters via `InputConnection.setSelection` using indices updated by `onUpdateSelection`, falling back to `KEYCODE_DPAD_LEFT` / `KEYCODE_DPAD_RIGHT` when the target editor does not report valid selection indices.
- Spacebar supports both long-press and horizontal drag (`SpacebarCursorStart` → `SpacebarCursorMove` → `SpacebarCursorEnd`) as well as dedicated accessible toolbar left/right cursor buttons.

## 5. Hardware Keyboard Compatibility

`CallistoKeyboardService.onKeyDown` / `onKeyUp` filters out soft-keyboard synthetic events (`FLAG_SOFT_KEYBOARD`) and routes physical key events to `HardwareKeyHandler`:
- Physical Caps Lock syncs `ShiftState` (`CapsLockToggle`).
- Non-composing physical keys pass through to Android's native input pipeline (`HardwareKeyResult.PassThrough`) so characters are never duplicated.
