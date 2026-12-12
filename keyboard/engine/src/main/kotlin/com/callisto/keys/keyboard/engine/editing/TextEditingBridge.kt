package com.callisto.keys.keyboard.engine.editing

import com.callisto.keys.keyboard.engine.config.ImeActionType

/**
 * Key codes dispatched through [TextEditingBridge.sendKeyEvent] when direct surrounding-text
 * or selection APIs are unavailable or the target editor uses raw key input.
 */
enum class BridgeKeyCode {
    DEL,
    ENTER,
    DPAD_LEFT,
    DPAD_RIGHT,
}

/**
 * Pure-Kotlin abstraction over Android's `InputConnection`.
 * Keeps editing logic deterministic, testable, and independent of Android framework types.
 */
interface TextEditingBridge {
    fun commitText(text: String, newCursorPosition: Int = 1): Boolean
    fun setComposingText(text: CharSequence, newCursorPosition: Int = 1): Boolean
    fun finishComposingText(): Boolean
    fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean
    fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean
    fun getTextBeforeCursor(maxChars: Int): CharSequence?
    fun getTextAfterCursor(maxChars: Int): CharSequence?
    fun getSelectedText(): CharSequence?
    fun setSelection(start: Int, end: Int): Boolean
    fun sendKeyEvent(keyCode: BridgeKeyCode): Boolean
    fun performEditorAction(action: ImeActionType): Boolean
}

enum class CursorDirection {
    LEFT,
    RIGHT,
}
