package com.callisto.keys.keyboard.service

import android.os.SystemClock
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.security.SecurityPolicy
import com.callisto.keys.keyboard.engine.config.ImeActionType
import com.callisto.keys.keyboard.engine.editing.BridgeKeyCode
import com.callisto.keys.keyboard.engine.editing.TextEditingBridge

private const val TAG = "InputConnBridge"

/**
 * Safe bridge between `:keyboard:engine`'s [TextEditingBridge] and Android's active [InputConnection].
 * Never logs user-typed text or surrounding editor contents.
 */
class AndroidInputConnectionBridge(
    private val inputConnectionProvider: () -> InputConnection?,
    private val logger: CallistoLogger,
) : TextEditingBridge {

    override fun commitText(text: String, newCursorPosition: Int): Boolean {
        val ic = inputConnectionProvider() ?: return false
        val safeText = sanitizeIpcText(text)
        return runCatching {
            ic.commitText(safeText, newCursorPosition)
        }.onFailure { error ->
            logger.warn(TAG, "commitText failed", error)
        }.getOrDefault(false)
    }

    override fun setComposingText(text: CharSequence, newCursorPosition: Int): Boolean {
        val ic = inputConnectionProvider() ?: return false
        val safeText = sanitizeIpcText(text.toString())
        return runCatching {
            ic.setComposingText(safeText, newCursorPosition)
        }.onFailure { error ->
            logger.warn(TAG, "setComposingText failed", error)
        }.getOrDefault(false)
    }

    override fun finishComposingText(): Boolean {
        val ic = inputConnectionProvider() ?: return false
        return runCatching {
            ic.finishComposingText()
        }.onFailure { error ->
            logger.warn(TAG, "finishComposingText failed", error)
        }.getOrDefault(false)
    }

    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
        if (beforeLength < 0 || afterLength < 0) return false
        val ic = inputConnectionProvider() ?: return false
        return runCatching {
            ic.deleteSurroundingText(beforeLength, afterLength)
        }.onFailure { error ->
            logger.warn(TAG, "deleteSurroundingText failed", error)
        }.getOrDefault(false)
    }

    override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean {
        if (beforeLength < 0 || afterLength < 0) return false
        val ic = inputConnectionProvider() ?: return false
        return runCatching {
            ic.deleteSurroundingTextInCodePoints(beforeLength, afterLength)
        }.onFailure { error ->
            logger.warn(TAG, "deleteSurroundingTextInCodePoints failed", error)
        }.getOrDefault(false)
    }

    override fun getTextBeforeCursor(maxChars: Int): CharSequence? {
        if (maxChars <= 0) return null
        val ic = inputConnectionProvider() ?: return null
        return runCatching {
            ic.getTextBeforeCursor(maxChars, 0)
        }.onFailure { error ->
            logger.warn(TAG, "getTextBeforeCursor failed", error)
        }.getOrNull()
    }

    override fun getTextAfterCursor(maxChars: Int): CharSequence? {
        if (maxChars <= 0) return null
        val ic = inputConnectionProvider() ?: return null
        return runCatching {
            ic.getTextAfterCursor(maxChars, 0)
        }.onFailure { error ->
            logger.warn(TAG, "getTextAfterCursor failed", error)
        }.getOrNull()
    }

    override fun getSelectedText(): CharSequence? {
        val ic = inputConnectionProvider() ?: return null
        return runCatching {
            ic.getSelectedText(0)
        }.onFailure { error ->
            logger.warn(TAG, "getSelectedText failed", error)
        }.getOrNull()
    }

    override fun setSelection(start: Int, end: Int): Boolean {
        if (start < 0 || end < 0) return false
        val ic = inputConnectionProvider() ?: return false
        return runCatching {
            ic.setSelection(start, end)
        }.onFailure { error ->
            logger.warn(TAG, "setSelection failed", error)
        }.getOrDefault(false)
    }

    override fun sendKeyEvent(keyCode: BridgeKeyCode): Boolean {
        val ic = inputConnectionProvider() ?: return false
        val androidKeyCode = when (keyCode) {
            BridgeKeyCode.DEL -> KeyEvent.KEYCODE_DEL
            BridgeKeyCode.ENTER -> KeyEvent.KEYCODE_ENTER
            BridgeKeyCode.DPAD_LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
            BridgeKeyCode.DPAD_RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
        }
        return runCatching {
            val now = SystemClock.uptimeMillis()
            val down = KeyEvent(
                now,
                now,
                KeyEvent.ACTION_DOWN,
                androidKeyCode,
                0,
                0,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE,
            )
            val up = KeyEvent(
                now,
                now,
                KeyEvent.ACTION_UP,
                androidKeyCode,
                0,
                0,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE,
            )
            ic.sendKeyEvent(down) && ic.sendKeyEvent(up)
        }.onFailure { error ->
            logger.warn(TAG, "sendKeyEvent failed", error)
        }.getOrDefault(false)
    }

    override fun performEditorAction(action: ImeActionType): Boolean {
        val ic = inputConnectionProvider() ?: return false
        val androidAction = when (action) {
            ImeActionType.GO -> EditorInfo.IME_ACTION_GO
            ImeActionType.SEARCH -> EditorInfo.IME_ACTION_SEARCH
            ImeActionType.SEND -> EditorInfo.IME_ACTION_SEND
            ImeActionType.NEXT -> EditorInfo.IME_ACTION_NEXT
            ImeActionType.DONE -> EditorInfo.IME_ACTION_DONE
            ImeActionType.PREVIOUS -> EditorInfo.IME_ACTION_PREVIOUS
            ImeActionType.NONE,
            ImeActionType.NEWLINE,
            -> return commitText("\n", 1)
        }
        return runCatching {
            ic.performEditorAction(androidAction)
        }.onFailure { error ->
            logger.warn(TAG, "performEditorAction failed", error)
        }.getOrDefault(false)
    }

    private fun sanitizeIpcText(raw: String): String {
        val noNul = if (raw.indexOf('\u0000') >= 0) raw.replace("\u0000", "") else raw
        return if (noNul.length > SecurityPolicy.MAX_COMMIT_TEXT_CHARS) {
            noNul.substring(0, SecurityPolicy.MAX_COMMIT_TEXT_CHARS)
        } else {
            noNul
        }
    }
}
