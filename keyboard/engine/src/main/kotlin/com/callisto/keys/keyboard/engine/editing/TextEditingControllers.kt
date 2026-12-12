package com.callisto.keys.keyboard.engine.editing

import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.config.ImeActionType
import com.callisto.keys.keyboard.engine.state.CursorState

/**
 * Handles Unicode-safe backward deletion and active selection removal.
 */
class DeleteController(
    private val bridge: TextEditingBridge,
) {
    fun deleteSelectedText(): Boolean {
        val selected = bridge.getSelectedText()
        if (selected.isNullOrEmpty()) return false
        return bridge.commitText("", 1)
    }

    fun deleteBackward(editor: EditorConfiguration): Boolean {
        if (deleteSelectedText()) {
            return true
        }

        if (editor.fieldType == EditorFieldType.RAW_KEY_INPUT) {
            return bridge.sendKeyEvent(BridgeKeyCode.DEL)
        }

        val lookbehindLimit = if (editor.isSensitive) 2 else 32
        val before = bridge.getTextBeforeCursor(lookbehindLimit)
        if (!before.isNullOrEmpty()) {
            val clusterLength = UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(before)
            if (clusterLength > 0 && bridge.deleteSurroundingText(clusterLength, 0)) {
                return true
            }
        }

        if (bridge.deleteSurroundingTextInCodePoints(1, 0)) {
            return true
        }
        if (bridge.deleteSurroundingText(1, 0)) {
            return true
        }
        return bridge.sendKeyEvent(BridgeKeyCode.DEL)
    }
}

/**
 * Moves the editor cursor safely across grapheme clusters with DPAD key fallbacks.
 */
class CursorController(
    private val bridge: TextEditingBridge,
) {
    fun moveCursor(
        direction: CursorDirection,
        cursorState: CursorState,
        editor: EditorConfiguration,
    ): Boolean {
        if (editor.fieldType == EditorFieldType.RAW_KEY_INPUT || !cursorState.hasValidSelection) {
            return sendDpad(direction)
        }

        if (cursorState.hasSelection) {
            val collapseTo = when (direction) {
                CursorDirection.LEFT -> minOf(cursorState.selectionStart, cursorState.selectionEnd)
                CursorDirection.RIGHT -> maxOf(cursorState.selectionStart, cursorState.selectionEnd)
            }
            if (bridge.setSelection(collapseTo, collapseTo)) {
                return true
            }
            return sendDpad(direction)
        }

        if (editor.isSensitive) {
            // Avoid reading surrounding characters from password fields; step cleanly by 1 unit or DPAD.
            val target = when (direction) {
                CursorDirection.LEFT -> (cursorState.selectionStart - 1).coerceAtLeast(0)
                CursorDirection.RIGHT -> cursorState.selectionEnd + 1
            }
            return if (bridge.setSelection(target, target)) true else sendDpad(direction)
        }

        val currentPos = cursorState.selectionEnd
        val step = when (direction) {
            CursorDirection.LEFT -> {
                if (currentPos <= 0) return false
                val before = bridge.getTextBeforeCursor(32)
                val cluster = if (before.isNullOrEmpty()) 1 else UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(before).coerceAtLeast(1)
                (currentPos - cluster).coerceAtLeast(0)
            }
            CursorDirection.RIGHT -> {
                val after = bridge.getTextAfterCursor(32)
                if (after != null && after.isEmpty()) return false
                val cluster = if (after.isNullOrEmpty()) 1 else UnicodeGraphemeAnalyzer.firstGraphemeClusterLength(after).coerceAtLeast(1)
                currentPos + cluster
            }
        }

        return if (bridge.setSelection(step, step)) {
            true
        } else {
            sendDpad(direction)
        }
    }

    private fun sendDpad(direction: CursorDirection): Boolean = when (direction) {
        CursorDirection.LEFT -> bridge.sendKeyEvent(BridgeKeyCode.DPAD_LEFT)
        CursorDirection.RIGHT -> bridge.sendKeyEvent(BridgeKeyCode.DPAD_RIGHT)
    }
}

/**
 * Manages text selection extension and clearing where supported by the target editor.
 */
class SelectionController(
    private val bridge: TextEditingBridge,
) {
    fun extendSelection(
        direction: CursorDirection,
        cursorState: CursorState,
        editor: EditorConfiguration,
    ): Boolean {
        if (!cursorState.hasValidSelection || editor.isSensitive || editor.fieldType == EditorFieldType.RAW_KEY_INPUT) {
            return false
        }

        val anchor = cursorState.selectionStart
        val active = cursorState.selectionEnd
        val newActive = when (direction) {
            CursorDirection.LEFT -> {
                if (active <= 0) return false
                val before = bridge.getTextBeforeCursor(32)
                val cluster = if (before.isNullOrEmpty()) 1 else UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(before).coerceAtLeast(1)
                (active - cluster).coerceAtLeast(0)
            }
            CursorDirection.RIGHT -> {
                val after = bridge.getTextAfterCursor(32)
                if (after != null && after.isEmpty()) return false
                val cluster = if (after.isNullOrEmpty()) 1 else UnicodeGraphemeAnalyzer.firstGraphemeClusterLength(after).coerceAtLeast(1)
                active + cluster
            }
        }

        return bridge.setSelection(anchor, newActive)
    }

    fun clearSelection(cursorState: CursorState): Boolean {
        if (!cursorState.hasSelection) return false
        val pos = cursorState.selectionEnd.coerceAtLeast(0)
        return bridge.setSelection(pos, pos)
    }
}

/**
 * High-level coordinator for all text editing operations dispatched by the engine.
 */
class TextEditingController(
    private val bridge: TextEditingBridge,
) {
    private val deleteController = DeleteController(bridge)
    private val cursorController = CursorController(bridge)
    private val selectionController = SelectionController(bridge)

    fun insertText(text: String): Boolean = bridge.commitText(text, 1)

    fun replaceBeforeCursor(deleteChars: Int, replacement: String): Boolean {
        if (deleteChars > 0) {
            bridge.deleteSurroundingText(deleteChars, 0)
        }
        return bridge.commitText(replacement, 1)
    }

    fun setComposingText(text: String): Boolean = bridge.setComposingText(text, 1)

    fun finishComposingText(): Boolean = bridge.finishComposingText()

    fun insertPunctuation(punctuation: String): Boolean = bridge.commitText(punctuation, 1)

    fun insertSpace(): Boolean = bridge.commitText(" ", 1)

    fun insertNewLine(editor: EditorConfiguration): Boolean {
        return if (editor.fieldType == EditorFieldType.RAW_KEY_INPUT) {
            bridge.sendKeyEvent(BridgeKeyCode.ENTER)
        } else {
            bridge.commitText("\n", 1)
        }
    }

    fun deleteBackward(editor: EditorConfiguration): Boolean =
        deleteController.deleteBackward(editor)

    fun deleteSelection(): Boolean =
        deleteController.deleteSelectedText()

    fun moveCursor(
        direction: CursorDirection,
        cursorState: CursorState,
        editor: EditorConfiguration,
    ): Boolean = cursorController.moveCursor(direction, cursorState, editor)

    fun extendSelection(
        direction: CursorDirection,
        cursorState: CursorState,
        editor: EditorConfiguration,
    ): Boolean = selectionController.extendSelection(direction, cursorState, editor)

    fun performEditorAction(editor: EditorConfiguration): Boolean {
        val action = editor.imeAction
        if (action == ImeActionType.NEWLINE || action == ImeActionType.NONE) {
            return insertNewLine(editor)
        }
        val handled = bridge.performEditorAction(action)
        return if (handled) true else insertNewLine(editor)
    }
}
