package com.callisto.keys.keyboard.engine.state

import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.layout.KeyboardLayout
import com.callisto.keys.keyboard.engine.layout.KeyboardLayoutEngine
import com.callisto.keys.keyboard.engine.layout.PopupOption

/**
 * Transient interaction state separated from layout identity so popup/visibility updates
 * do not trigger full keyboard layout rebuilds.
 */
data class KeyboardInteractionState(
    val activePopupKeyId: String? = null,
    val popupAnchorCenterXNorm: Float = 0.5f,
    val popupAnchorTopNorm: Float = 0.5f,
    val popupOptions: List<PopupOption> = emptyList(),
    val highlightedPopupIndex: Int = 0,
    val isRepeatingDelete: Boolean = false,
    val isVisible: Boolean = false,
    val lastShiftTapMillis: Long = Long.MIN_VALUE,
) {
    val hasActivePopup: Boolean
        get() = activePopupKeyId != null && popupOptions.isNotEmpty()
}

/**
 * Complete immutable keyboard state observed by `:keyboard:presentation` and `:keyboard:service`.
 */
data class KeyboardState(
    val mode: KeyboardMode = KeyboardMode.ALPHABET,
    val shiftState: ShiftState = ShiftState.OFF,
    val languageTag: String = "en-US",
    val editorConfiguration: EditorConfiguration = EditorConfiguration.Default,
    val cursorState: CursorState = CursorState(),
    val interactionState: KeyboardInteractionState = KeyboardInteractionState(),
    val layout: KeyboardLayout = KeyboardLayoutEngine.buildLayout(
        mode = KeyboardMode.ALPHABET,
        shiftState = ShiftState.OFF,
        languageTag = "en-US",
        editorConfiguration = EditorConfiguration.Default,
    ),
    val configuration: KeyboardConfiguration = KeyboardConfiguration(),
) {
    val isCapsLock: Boolean
        get() = shiftState == ShiftState.CAPS_LOCK

    val isNumericMode: Boolean
        get() = mode == KeyboardMode.NUMBER || mode == KeyboardMode.NUMBER_PAD || mode == KeyboardMode.PHONE_PAD

    val isSymbolMode: Boolean
        get() = mode == KeyboardMode.SYMBOL
}
