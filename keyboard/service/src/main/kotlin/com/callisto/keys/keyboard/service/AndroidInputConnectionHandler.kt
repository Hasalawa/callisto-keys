package com.callisto.keys.keyboard.service

import android.os.SystemClock
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.keyboard.engine.ImeActionType
import com.callisto.keys.keyboard.engine.InputConnectionHandler

private const val TAG = "InputConnHandler"

/**
 * Safe bridge between [com.callisto.keys.keyboard.engine.KeyboardEventProcessor] and
 * Android's active [InputConnection]. Never logs user-typed characters or editor text.
 */
class AndroidInputConnectionHandler(
    private val inputConnectionProvider: () -> InputConnection?,
    private val isRawKeyModeProvider: () -> Boolean,
    private val logger: CallistoLogger,
) : InputConnectionHandler {

    override fun insertText(text: String): Boolean {
        val ic = inputConnectionProvider() ?: return false
        return runCatching {
            ic.commitText(text, 1)
        }.onFailure { error ->
            logger.warn(TAG, "commitText failed", error)
        }.getOrDefault(false)
    }

    override fun deleteBeforeCursor(count: Int): Boolean {
        if (count <= 0) return false
        val ic = inputConnectionProvider() ?: return false

        return runCatching {
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                return@runCatching ic.commitText("", 1)
            }

            if (isRawKeyModeProvider()) {
                return@runCatching sendDownUpKey(ic, KeyEvent.KEYCODE_DEL)
            }

            if (count == 1) {
                val before = ic.getTextBeforeCursor(2, 0)
                if (before != null && before.length >= 2 &&
                    Character.isSurrogatePair(before[before.length - 2], before[before.length - 1])
                ) {
                    return@runCatching ic.deleteSurroundingText(2, 0)
                }
            }

            val deleted = ic.deleteSurroundingText(count, 0)
            if (!deleted) {
                sendDownUpKey(ic, KeyEvent.KEYCODE_DEL)
            } else {
                true
            }
        }.onFailure { error ->
            logger.warn(TAG, "deleteBeforeCursor failed", error)
        }.getOrDefault(false)
    }

    override fun insertSpace(): Boolean = insertText(" ")

    override fun insertNewLine(): Boolean {
        val ic = inputConnectionProvider() ?: return false
        return runCatching {
            if (isRawKeyModeProvider()) {
                sendDownUpKey(ic, KeyEvent.KEYCODE_ENTER)
            } else {
                ic.commitText("\n", 1)
            }
        }.onFailure { error ->
            logger.warn(TAG, "insertNewLine failed", error)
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
            -> return insertNewLine()
        }
        return runCatching {
            ic.performEditorAction(androidAction)
        }.onFailure { error ->
            logger.warn(TAG, "performEditorAction failed", error)
        }.getOrDefault(false)
    }

    private fun sendDownUpKey(ic: InputConnection, keyCode: Int): Boolean {
        val now = SystemClock.uptimeMillis()
        val down = KeyEvent(
            now,
            now,
            KeyEvent.ACTION_DOWN,
            keyCode,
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
            keyCode,
            0,
            0,
            KeyCharacterMap.VIRTUAL_KEYBOARD,
            0,
            KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE,
        )
        return ic.sendKeyEvent(down) && ic.sendKeyEvent(up)
    }
}
