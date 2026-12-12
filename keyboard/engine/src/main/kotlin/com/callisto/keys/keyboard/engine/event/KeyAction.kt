package com.callisto.keys.keyboard.engine.event

import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.editing.CursorDirection
import com.callisto.keys.keyboard.engine.state.KeyboardMode

/**
 * Pure engine action produced by [com.callisto.keys.keyboard.engine.state.KeyboardStateReducer]
 * and executed by [KeyActionDispatcher].
 */
sealed interface KeyAction {
    data class CommitText(val text: String) : KeyAction
    data class SetComposingText(val text: String) : KeyAction
    data object FinishComposingText : KeyAction
    data class CommitPunctuation(val text: String) : KeyAction
    data class ReplaceBeforeCursor(val deleteChars: Int, val replacement: String) : KeyAction
    data object DeleteBackward : KeyAction
    data object DeleteSelection : KeyAction
    data object InsertSpace : KeyAction
    data object InsertNewLine : KeyAction
    data object PerformEditorAction : KeyAction
    data class MoveCursor(val direction: CursorDirection) : KeyAction
    data class ExtendSelection(val direction: CursorDirection) : KeyAction
    data class SwitchMode(val targetMode: KeyboardMode) : KeyAction
    data object CycleLanguageMode : KeyAction
    data class SetLanguageMode(val languageMode: LanguageMode) : KeyAction
    data object Shift : KeyAction
    data object CapsLockToggle : KeyAction
    data object NoOp : KeyAction
}
