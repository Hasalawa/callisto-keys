package com.callisto.keys.keyboard.engine

/**
 * Action emitted when a key is pressed, repeated, or long-pressed.
 */
sealed interface KeyAction {
    data class CommitText(val text: String) : KeyAction
    data object Shift : KeyAction
    data object CapsLockToggle : KeyAction
    data object Backspace : KeyAction
    data object Space : KeyAction
    data object Enter : KeyAction
    data class SwitchMode(val targetMode: KeyboardMode) : KeyAction
    data object NoOp : KeyAction
}

enum class KeyVisualStyle {
    STANDARD,
    FUNCTIONAL,
    ACCENT_ACTION,
    SPACEBAR,
}

enum class KeyIcon {
    SHIFT_OFF,
    SHIFT_ON,
    CAPS_LOCK,
    BACKSPACE,
    ENTER_NEWLINE,
    ENTER_SEARCH,
    ENTER_SEND,
    ENTER_GO,
    ENTER_NEXT,
    ENTER_DONE,
}

/**
 * Pure data definition for a single key on the virtual keyboard.
 */
data class KeyDefinition(
    val id: String,
    val primaryLabel: String,
    val secondaryLabel: String? = null,
    val primaryAction: KeyAction,
    val longPressAction: KeyAction? = null,
    val weight: Float = 1.0f,
    val visualStyle: KeyVisualStyle = KeyVisualStyle.STANDARD,
    val icon: KeyIcon? = null,
    val isRepeatable: Boolean = false,
    val accessibilityLabel: String = primaryLabel,
)

data class KeyboardRow(
    val keys: List<KeyDefinition>,
    val horizontalInsetRatio: Float = 0f,
)

data class KeyboardLayout(
    val mode: KeyboardMode,
    val rows: List<KeyboardRow>,
)

data class KeyboardState(
    val mode: KeyboardMode = KeyboardMode.ALPHABET,
    val shiftState: ShiftState = ShiftState.UNSHIFTED,
    val editorContext: EditorContext = EditorContext.Default,
    val layout: KeyboardLayout = KeyboardLayoutFactory.buildLayout(
        mode = KeyboardMode.ALPHABET,
        shiftState = ShiftState.UNSHIFTED,
        editorContext = EditorContext.Default,
    ),
    val configuration: KeyboardConfiguration = KeyboardConfiguration(),
)
