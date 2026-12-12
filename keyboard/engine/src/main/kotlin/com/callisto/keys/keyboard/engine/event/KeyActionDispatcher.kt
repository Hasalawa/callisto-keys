package com.callisto.keys.keyboard.engine.event

import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.editing.TextEditingController
import com.callisto.keys.keyboard.engine.state.CursorState

/**
 * Executes reduced [KeyAction] commands against [TextEditingController].
 */
class KeyActionDispatcher(
    private val editingController: TextEditingController,
) {
    fun dispatch(
        actions: List<KeyAction>,
        editorConfiguration: EditorConfiguration,
        cursorState: CursorState,
    ) {
        for (action in actions) {
            when (action) {
                is KeyAction.CommitText -> editingController.insertText(action.text)
                is KeyAction.SetComposingText -> editingController.setComposingText(action.text)
                KeyAction.FinishComposingText -> editingController.finishComposingText()
                is KeyAction.CommitPunctuation -> editingController.insertPunctuation(action.text)
                is KeyAction.ReplaceBeforeCursor ->
                    editingController.replaceBeforeCursor(action.deleteChars, action.replacement)
                KeyAction.DeleteBackward -> editingController.deleteBackward(editorConfiguration)
                KeyAction.DeleteSelection -> editingController.deleteSelection()
                KeyAction.InsertSpace -> editingController.insertSpace()
                KeyAction.InsertNewLine -> editingController.insertNewLine(editorConfiguration)
                KeyAction.PerformEditorAction -> editingController.performEditorAction(editorConfiguration)
                is KeyAction.MoveCursor -> editingController.moveCursor(
                    direction = action.direction,
                    cursorState = cursorState,
                    editor = editorConfiguration,
                )
                is KeyAction.ExtendSelection -> editingController.extendSelection(
                    direction = action.direction,
                    cursorState = cursorState,
                    editor = editorConfiguration,
                )
                is KeyAction.SwitchMode,
                KeyAction.CycleLanguageMode,
                is KeyAction.SetLanguageMode,
                KeyAction.Shift,
                KeyAction.CapsLockToggle,
                KeyAction.NoOp,
                -> Unit
            }
        }
    }
}
