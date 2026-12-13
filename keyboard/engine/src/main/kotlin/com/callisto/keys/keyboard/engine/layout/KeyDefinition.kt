package com.callisto.keys.keyboard.engine.layout

import com.callisto.keys.keyboard.engine.event.KeyAction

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
    CURSOR_LEFT,
    CURSOR_RIGHT,
    MICROPHONE,
    CLIPBOARD,
    EMOJI,
}

/**
 * Character/symbol option presented inside a long-press popup strip.
 */
data class PopupOption(
    val label: String,
    val text: String = label,
    val accessibilityLabel: String = label,
)

/**
 * Pure metadata description for a single key on the virtual keyboard.
 */
data class KeyDefinition(
    val id: String,
    val primaryLabel: String,
    val secondaryLabel: String? = null,
    val primaryAction: KeyAction,
    val longPressAction: KeyAction? = null,
    val longPressOptions: List<PopupOption> = emptyList(),
    val size: KeySize = KeySize.Standard,
    val visualStyle: KeyVisualStyle = KeyVisualStyle.STANDARD,
    val icon: KeyIcon? = null,
    val isRepeatable: Boolean = false,
    val supportsCursorDrag: Boolean = false,
    val accessibilityLabel: String = primaryLabel,
    val accessibilityStateDescription: String? = null,
) {
    val weight: Float
        get() = size.weight
}
