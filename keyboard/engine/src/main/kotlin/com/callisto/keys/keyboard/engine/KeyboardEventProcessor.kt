package com.callisto.keys.keyboard.engine

import com.callisto.keys.core.common.TimeProvider
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Abstracts text commitment and editor actions so the keyboard engine stays independent of Android
 * InputConnection classes and is straightforward to unit test.
 */
interface InputConnectionHandler {
    fun insertText(text: String): Boolean
    fun deleteBeforeCursor(count: Int = 1): Boolean
    fun insertSpace(): Boolean
    fun insertNewLine(): Boolean
    fun performEditorAction(action: ImeActionType): Boolean
}

/**
 * Pure Kotlin state machine managing keyboard layouts, Shift/Caps Lock transitions,
 * editor context updates, and key dispatch to [InputConnectionHandler].
 */
class KeyboardEventProcessor @Inject constructor(
    private val inputConnectionHandler: InputConnectionHandler,
    private val timeProvider: TimeProvider,
) {
    private val _state = MutableStateFlow(KeyboardState())
    val state: StateFlow<KeyboardState> = _state.asStateFlow()

    private var lastShiftTapMillis: Long = Long.MIN_VALUE

    fun updateConfiguration(configuration: KeyboardConfiguration) {
        val validated = configuration.validate().getOrElse { KeyboardConfiguration() }
        _state.update { current ->
            current.copy(configuration = validated)
        }
    }

    fun onStartInput(editorContext: EditorContext, restarting: Boolean = false) {
        val targetMode = when (editorContext.fieldType) {
            EditorFieldType.NUMBER -> KeyboardMode.NUMBER_PAD
            EditorFieldType.PHONE -> KeyboardMode.PHONE_PAD
            else -> if (restarting && _state.value.mode in setOf(KeyboardMode.ALPHABET, KeyboardMode.NUMBER, KeyboardMode.SYMBOL)) {
                _state.value.mode
            } else {
                KeyboardMode.ALPHABET
            }
        }

        val targetShift = if (editorContext.isSensitive) {
            ShiftState.UNSHIFTED
        } else {
            editorContext.initialShiftState
        }

        lastShiftTapMillis = Long.MIN_VALUE
        _state.update { current ->
            current.copy(
                mode = targetMode,
                shiftState = targetShift,
                editorContext = editorContext,
                layout = KeyboardLayoutFactory.buildLayout(
                    mode = targetMode,
                    shiftState = targetShift,
                    editorContext = editorContext,
                ),
            )
        }
    }

    fun onKeyPress(action: KeyAction) {
        when (action) {
            is KeyAction.CommitText -> handleCommitText(action.text)
            KeyAction.Shift -> handleShiftTap()
            KeyAction.CapsLockToggle -> handleCapsLockToggle()
            KeyAction.Backspace -> inputConnectionHandler.deleteBeforeCursor(1)
            KeyAction.Space -> inputConnectionHandler.insertSpace()
            KeyAction.Enter -> handleEnter()
            is KeyAction.SwitchMode -> switchMode(action.targetMode)
            KeyAction.NoOp -> Unit
        }
    }

    fun onKeyLongPress(key: KeyDefinition): Boolean {
        val longAction = key.longPressAction ?: return false
        onKeyPress(longAction)
        return true
    }

    fun onKeyRepeat(key: KeyDefinition): Boolean {
        if (!key.isRepeatable) return false
        onKeyPress(key.primaryAction)
        return true
    }

    private fun handleCommitText(rawText: String) {
        val current = _state.value
        val textToCommit = if (
            current.mode == KeyboardMode.ALPHABET &&
            current.shiftState != ShiftState.UNSHIFTED &&
            rawText.length == 1 &&
            rawText[0].isLetter()
        ) {
            rawText.uppercase()
        } else {
            rawText
        }

        inputConnectionHandler.insertText(textToCommit)

        if (current.shiftState == ShiftState.SHIFTED) {
            updateShiftState(ShiftState.UNSHIFTED)
        }
    }

    private fun handleShiftTap() {
        val now = timeProvider.elapsedRealtimeMillis()
        val current = _state.value
        val withinDoubleTapWindow = (now - lastShiftTapMillis) <= current.configuration.doubleTapShiftWindowMs

        val nextShift = when (current.shiftState) {
            ShiftState.UNSHIFTED -> ShiftState.SHIFTED
            ShiftState.SHIFTED -> if (withinDoubleTapWindow) ShiftState.CAPS_LOCK else ShiftState.UNSHIFTED
            ShiftState.CAPS_LOCK -> ShiftState.UNSHIFTED
        }

        lastShiftTapMillis = if (nextShift == ShiftState.SHIFTED) now else Long.MIN_VALUE
        updateShiftState(nextShift)
    }

    private fun handleCapsLockToggle() {
        lastShiftTapMillis = Long.MIN_VALUE
        val nextShift = if (_state.value.shiftState == ShiftState.CAPS_LOCK) {
            ShiftState.UNSHIFTED
        } else {
            ShiftState.CAPS_LOCK
        }
        updateShiftState(nextShift)
    }

    private fun handleEnter() {
        val imeAction = _state.value.editorContext.imeAction
        if (imeAction == ImeActionType.NEWLINE || imeAction == ImeActionType.NONE) {
            inputConnectionHandler.insertNewLine()
        } else {
            val handled = inputConnectionHandler.performEditorAction(imeAction)
            if (!handled) {
                inputConnectionHandler.insertNewLine()
            }
        }
    }

    private fun switchMode(targetMode: KeyboardMode) {
        _state.update { current ->
            current.copy(
                mode = targetMode,
                layout = KeyboardLayoutFactory.buildLayout(
                    mode = targetMode,
                    shiftState = current.shiftState,
                    editorContext = current.editorContext,
                ),
            )
        }
    }

    private fun updateShiftState(nextShift: ShiftState) {
        _state.update { current ->
            if (current.shiftState == nextShift) return@update current
            current.copy(
                shiftState = nextShift,
                layout = KeyboardLayoutFactory.buildLayout(
                    mode = current.mode,
                    shiftState = nextShift,
                    editorContext = current.editorContext,
                ),
            )
        }
    }
}
