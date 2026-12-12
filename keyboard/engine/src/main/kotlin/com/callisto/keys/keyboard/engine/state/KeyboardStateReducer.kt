package com.callisto.keys.keyboard.engine.state

import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.layout.KeyboardLayoutEngine

data class ReductionResult(
    val state: KeyboardState,
    val actions: List<KeyAction> = emptyList(),
)

/**
 * Pure deterministic reducer for [KeyboardState].
 * Layout regeneration occurs strictly when `(mode, shiftState, languageTag, editorConfiguration)` changes.
 */
object KeyboardStateReducer {

    fun reduce(
        state: KeyboardState,
        event: KeyboardEvent,
        nowMillis: Long,
        layoutEngine: KeyboardLayoutEngine = KeyboardLayoutEngine,
    ): ReductionResult {
        return when (event) {
            is KeyboardEvent.KeyPress -> reduceKeyAction(state, event.action, nowMillis, layoutEngine)

            is KeyboardEvent.KeyLongPress -> {
                val key = event.key
                when {
                    key.supportsCursorDrag -> ReductionResult(
                        state = state.copy(
                            cursorState = state.cursorState.copy(isCursorControlActive = true),
                            interactionState = state.interactionState.copy(
                                activePopupKeyId = null,
                                popupOptions = emptyList(),
                            ),
                        ),
                    )
                    key.longPressOptions.isNotEmpty() -> ReductionResult(
                        state = state.copy(
                            interactionState = state.interactionState.copy(
                                activePopupKeyId = key.id,
                                popupAnchorCenterXNorm = event.anchorCenterXNorm.coerceIn(0.05f, 0.95f),
                                popupAnchorTopNorm = event.anchorTopNorm.coerceIn(0f, 1f),
                                popupOptions = key.longPressOptions,
                                highlightedPopupIndex = 0,
                            ),
                        ),
                    )
                    key.longPressAction != null ->
                        reduceKeyAction(state, key.longPressAction, nowMillis, layoutEngine)
                    else -> ReductionResult(state)
                }
            }

            is KeyboardEvent.KeyRepeat -> {
                if (!event.key.isRepeatable) {
                    ReductionResult(state)
                } else {
                    val result = reduceKeyAction(state, event.key.primaryAction, nowMillis, layoutEngine)
                    ReductionResult(
                        state = result.state.copy(
                            interactionState = result.state.interactionState.copy(
                                isRepeatingDelete = event.key.primaryAction == KeyAction.DeleteBackward,
                            ),
                        ),
                        actions = result.actions,
                    )
                }
            }

            is KeyboardEvent.PopupOptionHover -> {
                val options = state.interactionState.popupOptions
                if (options.isEmpty()) {
                    ReductionResult(state)
                } else {
                    val clamped = event.index.coerceIn(0, options.lastIndex)
                    ReductionResult(
                        state = state.copy(
                            interactionState = state.interactionState.copy(highlightedPopupIndex = clamped),
                        ),
                    )
                }
            }

            is KeyboardEvent.PopupOptionCommit -> {
                val options = state.interactionState.popupOptions
                if (options.isEmpty()) {
                    ReductionResult(state)
                } else {
                    val idx = event.index.coerceIn(0, options.lastIndex)
                    val chosenText = options[idx].text
                    val cleared = state.copy(
                        interactionState = state.interactionState.copy(
                            activePopupKeyId = null,
                            popupOptions = emptyList(),
                            highlightedPopupIndex = 0,
                        ),
                    )
                    reduceCommitText(cleared, chosenText, isPunctuation = false, layoutEngine = layoutEngine)
                }
            }

            KeyboardEvent.PopupDismiss -> ReductionResult(
                state = state.copy(
                    interactionState = state.interactionState.copy(
                        activePopupKeyId = null,
                        popupOptions = emptyList(),
                        highlightedPopupIndex = 0,
                    ),
                ),
            )

            KeyboardEvent.SpacebarCursorStart -> ReductionResult(
                state = state.copy(
                    cursorState = state.cursorState.copy(isCursorControlActive = true),
                ),
            )

            is KeyboardEvent.SpacebarCursorMove -> {
                val count = event.steps.coerceIn(0, 12)
                if (count == 0) {
                    ReductionResult(state)
                } else {
                    val actions = List(count) { KeyAction.MoveCursor(event.direction) }
                    ReductionResult(
                        state = state.copy(
                            cursorState = state.cursorState.copy(isCursorControlActive = true),
                        ),
                        actions = actions,
                    )
                }
            }

            KeyboardEvent.SpacebarCursorEnd -> ReductionResult(
                state = state.copy(
                    cursorState = state.cursorState.copy(isCursorControlActive = false),
                ),
            )

            is KeyboardEvent.CursorMove -> ReductionResult(
                state = state,
                actions = listOf(KeyAction.MoveCursor(event.direction)),
            )

            is KeyboardEvent.SelectText -> ReductionResult(
                state = state,
                actions = listOf(KeyAction.ExtendSelection(event.direction)),
            )

            is KeyboardEvent.SessionStarted -> reduceSessionStarted(
                state = state,
                editorConfig = event.editorConfiguration,
                restarting = event.restarting,
                layoutEngine = layoutEngine,
            )

            KeyboardEvent.SessionVisible -> ReductionResult(
                state = state.copy(
                    interactionState = state.interactionState.copy(isVisible = true),
                ),
            )

            KeyboardEvent.SessionFinished -> ReductionResult(
                state = state.copy(
                    cursorState = state.cursorState.copy(isCursorControlActive = false),
                    interactionState = state.interactionState.copy(
                        activePopupKeyId = null,
                        popupOptions = emptyList(),
                        highlightedPopupIndex = 0,
                        isRepeatingDelete = false,
                        isVisible = false,
                    ),
                ),
            )

            is KeyboardEvent.SelectionChanged -> ReductionResult(
                state = state.copy(
                    cursorState = state.cursorState.copy(
                        selectionStart = event.selectionStart,
                        selectionEnd = event.selectionEnd,
                    ),
                ),
            )

            is KeyboardEvent.ConfigurationUpdated -> {
                val validated = event.configuration.validate().getOrElse { KeyboardConfiguration() }
                ReductionResult(
                    state = state.copy(configuration = validated),
                )
            }

            KeyboardEvent.CancelInteractions -> ReductionResult(
                state = state.copy(
                    cursorState = state.cursorState.copy(isCursorControlActive = false),
                    interactionState = state.interactionState.copy(
                        activePopupKeyId = null,
                        popupOptions = emptyList(),
                        highlightedPopupIndex = 0,
                        isRepeatingDelete = false,
                    ),
                ),
            )
        }
    }

    private fun reduceKeyAction(
        state: KeyboardState,
        action: KeyAction,
        nowMillis: Long,
        layoutEngine: KeyboardLayoutEngine,
    ): ReductionResult {
        return when (action) {
            is KeyAction.CommitText -> reduceCommitText(
                state = state,
                rawText = action.text,
                isPunctuation = false,
                layoutEngine = layoutEngine,
            )

            is KeyAction.CommitPunctuation -> reduceCommitText(
                state = state,
                rawText = action.text,
                isPunctuation = true,
                layoutEngine = layoutEngine,
            )

            KeyAction.Shift -> reduceShiftTap(state, nowMillis, layoutEngine)

            KeyAction.CapsLockToggle -> reduceCapsLockToggle(state, layoutEngine)

            is KeyAction.SwitchMode -> reduceSwitchMode(state, action.targetMode, layoutEngine)

            KeyAction.DeleteBackward,
            KeyAction.DeleteSelection,
            KeyAction.InsertSpace,
            KeyAction.InsertNewLine,
            KeyAction.PerformEditorAction,
            is KeyAction.MoveCursor,
            is KeyAction.ExtendSelection,
            -> ReductionResult(state = clearPopup(state), actions = listOf(action))

            KeyAction.NoOp -> ReductionResult(state)
        }
    }

    private fun reduceCommitText(
        state: KeyboardState,
        rawText: String,
        isPunctuation: Boolean,
        layoutEngine: KeyboardLayoutEngine,
    ): ReductionResult {
        val textToCommit = if (
            !isPunctuation &&
            state.mode == KeyboardMode.ALPHABET &&
            state.shiftState != ShiftState.OFF &&
            rawText.length == 1 &&
            rawText[0].isLetter()
        ) {
            rawText.uppercase()
        } else {
            rawText
        }

        val action = if (isPunctuation) {
            KeyAction.CommitPunctuation(textToCommit)
        } else {
            KeyAction.CommitText(textToCommit)
        }

        val shouldAutoResetOneShot = !isPunctuation &&
            state.shiftState == ShiftState.ONESHOT &&
            rawText.any { it.isLetter() }

        val cleanedState = clearPopup(state)
        val nextState = if (shouldAutoResetOneShot) {
            withModeOrShift(
                state = cleanedState,
                nextMode = cleanedState.mode,
                nextShift = ShiftState.OFF,
                layoutEngine = layoutEngine,
            )
        } else {
            cleanedState
        }

        return ReductionResult(state = nextState, actions = listOf(action))
    }

    private fun reduceShiftTap(
        state: KeyboardState,
        nowMillis: Long,
        layoutEngine: KeyboardLayoutEngine,
    ): ReductionResult {
        val prevTap = state.interactionState.lastShiftTapMillis
        val withinWindow = prevTap != Long.MIN_VALUE &&
            (nowMillis - prevTap) in 0L..state.configuration.doubleTapShiftWindowMs

        val nextShift = when (state.shiftState) {
            ShiftState.OFF -> ShiftState.ONESHOT
            ShiftState.ONESHOT -> if (withinWindow) ShiftState.CAPS_LOCK else ShiftState.OFF
            ShiftState.CAPS_LOCK -> ShiftState.OFF
        }

        val updatedTapTime = if (nextShift == ShiftState.ONESHOT) nowMillis else Long.MIN_VALUE
        val base = clearPopup(state).copy(
            interactionState = state.interactionState.copy(
                activePopupKeyId = null,
                popupOptions = emptyList(),
                highlightedPopupIndex = 0,
                lastShiftTapMillis = updatedTapTime,
            ),
        )

        return ReductionResult(
            state = withModeOrShift(base, base.mode, nextShift, layoutEngine),
        )
    }

    private fun reduceCapsLockToggle(
        state: KeyboardState,
        layoutEngine: KeyboardLayoutEngine,
    ): ReductionResult {
        val nextShift = if (state.shiftState == ShiftState.CAPS_LOCK) {
            ShiftState.OFF
        } else {
            ShiftState.CAPS_LOCK
        }
        val base = clearPopup(state).copy(
            interactionState = state.interactionState.copy(
                activePopupKeyId = null,
                popupOptions = emptyList(),
                highlightedPopupIndex = 0,
                lastShiftTapMillis = Long.MIN_VALUE,
            ),
        )
        return ReductionResult(
            state = withModeOrShift(base, base.mode, nextShift, layoutEngine),
        )
    }

    private fun reduceSwitchMode(
        state: KeyboardState,
        targetMode: KeyboardMode,
        layoutEngine: KeyboardLayoutEngine,
    ): ReductionResult {
        val cleaned = clearPopup(state)
        return ReductionResult(
            state = withModeOrShift(cleaned, targetMode, cleaned.shiftState, layoutEngine),
        )
    }

    private fun reduceSessionStarted(
        state: KeyboardState,
        editorConfig: EditorConfiguration,
        restarting: Boolean,
        layoutEngine: KeyboardLayoutEngine,
    ): ReductionResult {
        val targetMode = when (editorConfig.fieldType) {
            EditorFieldType.NUMBER -> KeyboardMode.NUMBER_PAD
            EditorFieldType.PHONE -> KeyboardMode.PHONE_PAD
            else -> if (restarting && state.mode in setOf(KeyboardMode.ALPHABET, KeyboardMode.NUMBER, KeyboardMode.SYMBOL)) {
                state.mode
            } else {
                KeyboardMode.ALPHABET
            }
        }

        val targetShift = if (editorConfig.isSensitive) {
            ShiftState.OFF
        } else if (restarting) {
            state.shiftState
        } else {
            editorConfig.initialShiftState
        }

        val shouldRebuildLayout = !restarting ||
            state.mode != targetMode ||
            state.shiftState != targetShift ||
            state.editorConfiguration != editorConfig

        val nextLayout = if (shouldRebuildLayout) {
            layoutEngine.buildLayout(
                mode = targetMode,
                shiftState = targetShift,
                languageTag = state.languageTag,
                editorConfiguration = editorConfig,
            )
        } else {
            state.layout
        }

        val resetCursor = if (restarting) {
            state.cursorState.copy(isCursorControlActive = false)
        } else {
            CursorState()
        }

        return ReductionResult(
            state = state.copy(
                mode = targetMode,
                shiftState = targetShift,
                editorConfiguration = editorConfig,
                cursorState = resetCursor,
                interactionState = KeyboardInteractionState(isVisible = state.interactionState.isVisible),
                layout = nextLayout,
            ),
        )
    }

    private fun withModeOrShift(
        state: KeyboardState,
        nextMode: KeyboardMode,
        nextShift: ShiftState,
        layoutEngine: KeyboardLayoutEngine,
    ): KeyboardState {
        if (state.mode == nextMode && state.shiftState == nextShift) return state
        return state.copy(
            mode = nextMode,
            shiftState = nextShift,
            layout = layoutEngine.buildLayout(
                mode = nextMode,
                shiftState = nextShift,
                languageTag = state.languageTag,
                editorConfiguration = state.editorConfiguration,
            ),
        )
    }

    private fun clearPopup(state: KeyboardState): KeyboardState {
        val interaction = state.interactionState
        if (!interaction.hasActivePopup) return state
        return state.copy(
            interactionState = interaction.copy(
                activePopupKeyId = null,
                popupOptions = emptyList(),
                highlightedPopupIndex = 0,
            ),
        )
    }
}
