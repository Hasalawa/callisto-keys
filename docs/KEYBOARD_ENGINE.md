# Callisto Keys Keyboard Engine (`:keyboard:engine`)

## 1. Overview

`:keyboard:engine` is a pure Kotlin JVM module with zero Android framework or Compose dependencies. It owns keyboard state transitions, layout generation, Unicode-safe editing logic, hardware key routing, and lifecycle-safe coroutine gesture timers.

## 2. Package Organization

```
keyboard/engine/src/main/kotlin/com/callisto/keys/keyboard/engine/
├── config/
│   ├── KeyboardConfiguration.kt    # Height, feedback, shift, long-press, repeat, and cursor drag config + validate()
│   └── EditorConfiguration.kt      # EditorFieldType, ImeActionType, AutoCapMode, InputTypeClassifier, InputActionMapper
├── state/
│   ├── KeyboardStateModels.kt      # KeyboardMode, ShiftState (OFF / ONESHOT / CAPS_LOCK), CursorState
│   ├── KeyboardState.kt            # KeyboardInteractionState + immutable KeyboardState aggregate
│   └── KeyboardStateReducer.kt     # Pure deterministic reducer (state + event -> next state + actions)
├── layout/
│   ├── KeySize.kt                  # Validated relative key sizing (Standard, Medium, Wide, Spacebar, Custom)
│   ├── KeyDefinition.kt            # KeyVisualStyle, KeyIcon, PopupOption, KeyDefinition
│   ├── KeyboardLayout.kt           # KeyboardRow (with computeKeyWidthsPx) and KeyboardLayout.validate()
│   ├── CommonLayoutKeys.kt         # Shared Backspace, context-aware Enter/Action, and bottom utility row
│   ├── AlphabetLayout.kt           # QWERTY letter grid, top-row long-press digits, Shift/Caps Lock styling
│   ├── NumberAndSymbolLayouts.kt   # NumberLayout (0-9 + arithmetic/punctuation) & SymbolLayout (brackets/currency/math)
│   └── KeyboardLayoutEngine.kt     # NumericPadLayout (4x4 NUMBER_PAD / PHONE_PAD) + central KeyboardLayoutEngine
├── editing/
│   ├── UnicodeGraphemeAnalyzer.kt  # Grapheme cluster boundary detector (surrogates, ZWJ, VS16, keycaps, flags)
│   ├── TextEditingBridge.kt        # Platform-agnostic InputConnection contract + BridgeKeyCode + CursorDirection
│   └── TextEditingControllers.kt   # DeleteController, CursorController, SelectionController, TextEditingController
├── event/
│   ├── KeyAction.kt                # Emitted editing & mode commands
│   ├── KeyboardEvent.kt            # Sealed input/lifecycle/gesture event hierarchy
│   ├── KeyActionDispatcher.kt      # Executes KeyAction list against TextEditingController
│   ├── KeyEventProcessor.kt        # Holds StateFlow<KeyboardState> and runs reducer + dispatcher
│   └── HardwareKeyHandler.kt       # Physical keyboard pass-through & Caps Lock sync without duplicate commits
└── gesture/
    └── KeyGestureHandlers.kt       # Coroutine-managed LongPressHandler, RepeatHandler, and KeyGestureHandler
```

## 3. State Management & Performance Rules

- **Pure Reducer**: `KeyboardStateReducer.reduce(state, event, nowMillis)` has zero side effects and emits `(nextState, actions)`.
- **Layout Identity Preservation**: Transient UI events (`KeyLongPress` opening a popup, `PopupOptionHover`, `SelectionChanged`, `SessionVisible`) preserve the existing `KeyboardLayout` instance reference (`state.layout === nextState.layout`), allowing `KeyboardGridView` to skip tile rebinding entirely.
- **Session Isolation**: Switching to an unrelated editor (`SessionStarted(..., restarting = false)`) clears transient popups, cursor-drag state, and double-tap Shift timers, and disables auto-caps (`ShiftState.OFF`) whenever `editorConfiguration.isSensitive` is true.

## 4. Phase 3 Extensibility

`KeyboardState` carries `languageTag` (`"en-US"`) and `KeyboardLayoutEngine` routes layout construction by `(mode, shiftState, languageTag, editorConfiguration)`. Adding Sinhala phonetic or Wijesekara layouts in Phase 3 requires only:
1. Adding a `PhoneticComposerMiddleware` inside `KeyEventProcessor` (automatically bypassed when `editorConfiguration.isSensitive == true`).
2. Registering a Sinhala `KeyboardLayout` provider inside `KeyboardLayoutEngine`.
