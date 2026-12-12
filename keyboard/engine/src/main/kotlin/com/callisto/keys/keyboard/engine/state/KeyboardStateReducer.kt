package com.callisto.keys.keyboard.engine.state

import com.callisto.keys.core.language.dictionary.OfflineWordCandidateProvider
import com.callisto.keys.core.language.dictionary.WordCandidateProvider
import com.callisto.keys.core.language.engine.RuleBasedSinhalaTransliterationEngine
import com.callisto.keys.core.language.engine.TransliterationEngine
import com.callisto.keys.core.language.model.TransliterationContext
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.InMemorySinhalaDictionaryRepository
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.layout.KeyboardLayoutEngine
import javax.inject.Inject
import javax.inject.Singleton

data class ReductionResult(
    val state: KeyboardState,
    val actions: List<KeyAction> = emptyList(),
)

/**
 * Bundles pure-Kotlin language services required for Sinhala phonetic transliteration and
 * offline candidate generation without tying the reducer to Android or Hilt.
 */
@Singleton
class KeyboardLanguageServices @Inject constructor(
    val transliterationEngine: TransliterationEngine,
    val candidateProvider: WordCandidateProvider,
    val normalizationService: SinhalaNormalizationService,
) {
    companion object {
        val Default: KeyboardLanguageServices by lazy {
            val repository = InMemorySinhalaDictionaryRepository()
            val normalization = SinhalaNormalizationService()
            val engine = RuleBasedSinhalaTransliterationEngine(repository, normalization)
            val provider = OfflineWordCandidateProvider(engine, repository, normalization)
            KeyboardLanguageServices(
                transliterationEngine = engine,
                candidateProvider = provider,
                normalizationService = normalization,
            )
        }
    }
}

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
        languageServices: KeyboardLanguageServices = KeyboardLanguageServices.Default,
    ): ReductionResult {
        return when (event) {
            is KeyboardEvent.KeyPress -> reduceKeyAction(
                state = state,
                action = event.action,
                nowMillis = nowMillis,
                layoutEngine = layoutEngine,
                languageServices = languageServices,
            )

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
                    key.longPressAction != null -> reduceKeyAction(
                        state = state,
                        action = key.longPressAction,
                        nowMillis = nowMillis,
                        layoutEngine = layoutEngine,
                        languageServices = languageServices,
                    )
                    else -> ReductionResult(state)
                }
            }

            is KeyboardEvent.KeyRepeat -> {
                if (!event.key.isRepeatable) {
                    ReductionResult(state)
                } else {
                    val result = reduceKeyAction(
                        state = state,
                        action = event.key.primaryAction,
                        nowMillis = nowMillis,
                        layoutEngine = layoutEngine,
                        languageServices = languageServices,
                    )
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
                    reduceCommitText(
                        state = cleared,
                        rawText = chosenText,
                        isPunctuation = false,
                        layoutEngine = layoutEngine,
                        languageServices = languageServices,
                    )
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
                    val prefixActions = if (state.composingState.isComposing) {
                        listOf(KeyAction.FinishComposingText)
                    } else {
                        emptyList()
                    }
                    val moveActions = List(count) { KeyAction.MoveCursor(event.direction) }
                    ReductionResult(
                        state = state.copy(
                            composingState = ComposingState(),
                            cursorState = state.cursorState.copy(isCursorControlActive = true),
                        ),
                        actions = prefixActions + moveActions,
                    )
                }
            }

            KeyboardEvent.SpacebarCursorEnd -> ReductionResult(
                state = state.copy(
                    cursorState = state.cursorState.copy(isCursorControlActive = false),
                ),
            )

            is KeyboardEvent.CursorMove -> {
                val actions = if (state.composingState.isComposing) {
                    listOf(KeyAction.FinishComposingText, KeyAction.MoveCursor(event.direction))
                } else {
                    listOf(KeyAction.MoveCursor(event.direction))
                }
                ReductionResult(
                    state = state.copy(composingState = ComposingState()),
                    actions = actions,
                )
            }

            is KeyboardEvent.SelectText -> {
                val actions = if (state.composingState.isComposing) {
                    listOf(KeyAction.FinishComposingText, KeyAction.ExtendSelection(event.direction))
                } else {
                    listOf(KeyAction.ExtendSelection(event.direction))
                }
                ReductionResult(
                    state = state.copy(composingState = ComposingState()),
                    actions = actions,
                )
            }

            KeyboardEvent.CycleLanguageMode -> reduceLanguageChange(
                state = state,
                requestedLanguage = nextCycleLanguage(state),
                layoutEngine = layoutEngine,
            )

            is KeyboardEvent.SetLanguageMode -> reduceLanguageChange(
                state = state,
                requestedLanguage = event.languageMode,
                layoutEngine = layoutEngine,
            )

            is KeyboardEvent.CandidateSelected -> {
                val cleaned = clearPopup(state).copy(composingState = ComposingState())
                ReductionResult(
                    state = cleaned,
                    actions = listOf(KeyAction.CommitText(event.candidate.text)),
                )
            }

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

            KeyboardEvent.SessionFinished -> {
                val finishActions = if (state.composingState.isComposing) {
                    listOf(KeyAction.FinishComposingText)
                } else {
                    emptyList()
                }
                ReductionResult(
                    state = state.copy(
                        composingState = ComposingState(),
                        cursorState = state.cursorState.copy(isCursorControlActive = false),
                        interactionState = state.interactionState.copy(
                            activePopupKeyId = null,
                            popupOptions = emptyList(),
                            highlightedPopupIndex = 0,
                            isRepeatingDelete = false,
                            isVisible = false,
                        ),
                    ),
                    actions = finishActions,
                )
            }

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
                val updated = state.copy(
                    configuration = validated,
                    composingState = if (!validated.suggestionsEnabled) {
                        state.composingState.copy(candidates = emptyList())
                    } else {
                        state.composingState
                    },
                )
                if (!validated.sinhalaPhoneticEnabled && state.languageMode == LanguageMode.SINHALA_PHONETIC) {
                    reduceLanguageChange(
                        state = updated,
                        requestedLanguage = LanguageMode.SINHALA_DIRECT,
                        layoutEngine = layoutEngine,
                    )
                } else {
                    ReductionResult(state = updated)
                }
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
        languageServices: KeyboardLanguageServices,
    ): ReductionResult {
        return when (action) {
            is KeyAction.CommitText -> reduceCommitText(
                state = state,
                rawText = action.text,
                isPunctuation = false,
                layoutEngine = layoutEngine,
                languageServices = languageServices,
            )

            is KeyAction.CommitPunctuation -> reduceCommitText(
                state = state,
                rawText = action.text,
                isPunctuation = true,
                layoutEngine = layoutEngine,
                languageServices = languageServices,
            )

            KeyAction.DeleteBackward -> reduceDeleteBackward(state, languageServices)

            KeyAction.Shift -> reduceShiftTap(state, nowMillis, layoutEngine)

            KeyAction.CapsLockToggle -> reduceCapsLockToggle(state, layoutEngine)

            is KeyAction.SwitchMode -> reduceSwitchMode(state, action.targetMode, layoutEngine)

            KeyAction.CycleLanguageMode -> reduceLanguageChange(
                state = state,
                requestedLanguage = nextCycleLanguage(state),
                layoutEngine = layoutEngine,
            )

            is KeyAction.SetLanguageMode -> reduceLanguageChange(
                state = state,
                requestedLanguage = action.languageMode,
                layoutEngine = layoutEngine,
            )

            KeyAction.InsertSpace,
            KeyAction.InsertNewLine,
            KeyAction.PerformEditorAction,
            -> reduceBoundaryAction(state, action)

            is KeyAction.SetComposingText,
            KeyAction.FinishComposingText,
            KeyAction.DeleteSelection,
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
        languageServices: KeyboardLanguageServices,
    ): ReductionResult {
        val textToCommit = if (
            !isPunctuation &&
            state.mode == KeyboardMode.ALPHABET &&
            state.languageMode != LanguageMode.SINHALA_DIRECT &&
            state.shiftState != ShiftState.OFF &&
            rawText.length == 1 &&
            rawText[0].isLetter()
        ) {
            rawText.uppercase()
        } else {
            rawText
        }

        val shouldAutoResetOneShot = !isPunctuation &&
            state.shiftState == ShiftState.ONESHOT &&
            (state.languageMode == LanguageMode.SINHALA_DIRECT || rawText.any { it.isLetter() })

        val cleanedState = clearPopup(state)
        val postShiftState = if (shouldAutoResetOneShot) {
            withLayoutConfig(
                state = cleanedState,
                nextMode = cleanedState.mode,
                nextShift = ShiftState.OFF,
                nextLanguage = cleanedState.languageMode,
                layoutEngine = layoutEngine,
            )
        } else {
            cleanedState
        }

        val shouldComposePhonetic = !isPunctuation &&
            postShiftState.mode == KeyboardMode.ALPHABET &&
            postShiftState.languageMode == LanguageMode.SINHALA_PHONETIC &&
            !postShiftState.editorConfiguration.isSensitive &&
            textToCommit.length == 1 &&
            textToCommit[0].isLetter()

        val shouldBufferDirect = !isPunctuation &&
            postShiftState.mode == KeyboardMode.ALPHABET &&
            postShiftState.languageMode == LanguageMode.SINHALA_DIRECT &&
            !postShiftState.editorConfiguration.isSensitive &&
            postShiftState.configuration.suggestionsEnabled

        return when {
            isPunctuation -> {
                val actions = buildList {
                    if (postShiftState.composingState.isComposing) {
                        add(KeyAction.CommitText(postShiftState.composingState.activeComposingText))
                    }
                    add(KeyAction.CommitPunctuation(textToCommit))
                }
                ReductionResult(
                    state = postShiftState.copy(composingState = ComposingState()),
                    actions = actions,
                )
            }

            shouldComposePhonetic -> {
                val nextLatin = postShiftState.composingState.latinBuffer + textToCommit
                val result = languageServices.transliterationEngine.transliterate(
                    latinInput = nextLatin,
                    context = TransliterationContext(
                        languageMode = LanguageMode.SINHALA_PHONETIC,
                        suggestionsEnabled = postShiftState.configuration.suggestionsEnabled,
                    ),
                )
                val nextComposing = ComposingState(
                    latinBuffer = nextLatin,
                    directBuffer = "",
                    activeComposingText = result.primaryOutput,
                    candidates = if (postShiftState.configuration.suggestionsEnabled) {
                        result.candidates
                    } else {
                        emptyList()
                    },
                )
                ReductionResult(
                    state = postShiftState.copy(composingState = nextComposing),
                    actions = listOf(KeyAction.SetComposingText(result.primaryOutput)),
                )
            }

            shouldBufferDirect -> {
                val nextDirect = languageServices.normalizationService.normalize(
                    postShiftState.composingState.directBuffer + textToCommit,
                )
                val candidates = languageServices.candidateProvider.getCandidates(
                    composingText = nextDirect,
                    languageMode = LanguageMode.SINHALA_DIRECT,
                    suggestionsEnabled = postShiftState.configuration.suggestionsEnabled,
                )
                val nextComposing = ComposingState(
                    latinBuffer = "",
                    directBuffer = nextDirect,
                    activeComposingText = nextDirect,
                    candidates = candidates,
                )
                ReductionResult(
                    state = postShiftState.copy(composingState = nextComposing),
                    actions = listOf(KeyAction.SetComposingText(nextDirect)),
                )
            }

            else -> {
                val actions = buildList {
                    if (postShiftState.composingState.isComposing) {
                        add(KeyAction.CommitText(postShiftState.composingState.activeComposingText))
                    }
                    add(KeyAction.CommitText(textToCommit))
                }
                ReductionResult(
                    state = postShiftState.copy(composingState = ComposingState()),
                    actions = actions,
                )
            }
        }
    }

    private fun reduceDeleteBackward(
        state: KeyboardState,
        languageServices: KeyboardLanguageServices,
    ): ReductionResult {
        val cleaned = clearPopup(state)
        val composing = cleaned.composingState

        if (composing.latinBuffer.isNotEmpty()) {
            val nextLatin = composing.latinBuffer.dropLast(1)
            return if (nextLatin.isEmpty()) {
                ReductionResult(
                    state = cleaned.copy(composingState = ComposingState()),
                    actions = listOf(KeyAction.SetComposingText(""), KeyAction.FinishComposingText),
                )
            } else {
                val result = languageServices.transliterationEngine.transliterate(
                    latinInput = nextLatin,
                    context = TransliterationContext(
                        languageMode = LanguageMode.SINHALA_PHONETIC,
                        suggestionsEnabled = cleaned.configuration.suggestionsEnabled,
                    ),
                )
                ReductionResult(
                    state = cleaned.copy(
                        composingState = ComposingState(
                            latinBuffer = nextLatin,
                            activeComposingText = result.primaryOutput,
                            candidates = if (cleaned.configuration.suggestionsEnabled) {
                                result.candidates
                            } else {
                                emptyList()
                            },
                        ),
                    ),
                    actions = listOf(KeyAction.SetComposingText(result.primaryOutput)),
                )
            }
        }

        if (composing.directBuffer.isNotEmpty()) {
            val lastCp = Character.codePointBefore(composing.directBuffer, composing.directBuffer.length)
            val nextDirect = composing.directBuffer.substring(
                0,
                composing.directBuffer.length - Character.charCount(lastCp),
            )
            return if (nextDirect.isEmpty()) {
                ReductionResult(
                    state = cleaned.copy(composingState = ComposingState()),
                    actions = listOf(KeyAction.SetComposingText(""), KeyAction.FinishComposingText),
                )
            } else {
                val candidates = languageServices.candidateProvider.getCandidates(
                    composingText = nextDirect,
                    languageMode = LanguageMode.SINHALA_DIRECT,
                    suggestionsEnabled = cleaned.configuration.suggestionsEnabled,
                )
                ReductionResult(
                    state = cleaned.copy(
                        composingState = ComposingState(
                            directBuffer = nextDirect,
                            activeComposingText = nextDirect,
                            candidates = candidates,
                        ),
                    ),
                    actions = listOf(KeyAction.SetComposingText(nextDirect)),
                )
            }
        }

        return ReductionResult(
            state = cleaned,
            actions = listOf(KeyAction.DeleteBackward),
        )
    }

    private fun reduceBoundaryAction(
        state: KeyboardState,
        action: KeyAction,
    ): ReductionResult {
        val cleaned = clearPopup(state)
        if (!cleaned.composingState.isComposing) {
            return ReductionResult(state = cleaned, actions = listOf(action))
        }

        val finalText = if (
            action == KeyAction.InsertSpace &&
            cleaned.languageMode == LanguageMode.SINHALA_PHONETIC &&
            cleaned.configuration.phoneticCommitTopSuggestionOnSpace &&
            cleaned.composingState.candidates.isNotEmpty()
        ) {
            cleaned.composingState.candidates.first().text
        } else {
            cleaned.composingState.activeComposingText
        }

        return ReductionResult(
            state = cleaned.copy(composingState = ComposingState()),
            actions = listOf(KeyAction.CommitText(finalText), action),
        )
    }

    private fun nextCycleLanguage(state: KeyboardState): LanguageMode {
        val phoneticEnabled = state.configuration.sinhalaPhoneticEnabled
        return when (state.languageMode) {
            LanguageMode.ENGLISH -> {
                val preferred = state.configuration.defaultSinhalaInputMethod.toLanguageMode()
                if (!phoneticEnabled && preferred == LanguageMode.SINHALA_PHONETIC) {
                    LanguageMode.SINHALA_DIRECT
                } else {
                    preferred
                }
            }
            LanguageMode.SINHALA_PHONETIC -> {
                if (state.configuration.defaultSinhalaInputMethod == com.callisto.keys.domain.model.SinhalaInputMethod.PHONETIC) {
                    LanguageMode.SINHALA_DIRECT
                } else {
                    LanguageMode.ENGLISH
                }
            }
            LanguageMode.SINHALA_DIRECT -> {
                if (phoneticEnabled &&
                    state.configuration.defaultSinhalaInputMethod == com.callisto.keys.domain.model.SinhalaInputMethod.DIRECT
                ) {
                    LanguageMode.SINHALA_PHONETIC
                } else {
                    LanguageMode.ENGLISH
                }
            }
        }
    }

    private fun reduceLanguageChange(
        state: KeyboardState,
        requestedLanguage: LanguageMode,
        layoutEngine: KeyboardLayoutEngine,
    ): ReductionResult {
        val cleaned = clearPopup(state)
        val resolvedLanguage = when {
            cleaned.editorConfiguration.isSensitive -> LanguageMode.ENGLISH
            !cleaned.configuration.sinhalaPhoneticEnabled &&
                requestedLanguage == LanguageMode.SINHALA_PHONETIC -> LanguageMode.SINHALA_DIRECT
            else -> requestedLanguage
        }

        val finishActions = if (cleaned.composingState.isComposing) {
            listOf(KeyAction.FinishComposingText)
        } else {
            emptyList()
        }

        val nextMode = KeyboardMode.ALPHABET
        val nextShift = ShiftState.OFF
        val base = cleaned.copy(composingState = ComposingState())

        return ReductionResult(
            state = withLayoutConfig(
                state = base,
                nextMode = nextMode,
                nextShift = nextShift,
                nextLanguage = resolvedLanguage,
                layoutEngine = layoutEngine,
            ),
            actions = finishActions,
        )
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
            state = withLayoutConfig(base, base.mode, nextShift, base.languageMode, layoutEngine),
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
            state = withLayoutConfig(base, base.mode, nextShift, base.languageMode, layoutEngine),
        )
    }

    private fun reduceSwitchMode(
        state: KeyboardState,
        targetMode: KeyboardMode,
        layoutEngine: KeyboardLayoutEngine,
    ): ReductionResult {
        val cleaned = clearPopup(state)
        val finishActions = if (cleaned.composingState.isComposing) {
            listOf(KeyAction.FinishComposingText)
        } else {
            emptyList()
        }
        val resetComposing = cleaned.copy(composingState = ComposingState())
        return ReductionResult(
            state = withLayoutConfig(
                state = resetComposing,
                nextMode = targetMode,
                nextShift = resetComposing.shiftState,
                nextLanguage = resetComposing.languageMode,
                layoutEngine = layoutEngine,
            ),
            actions = finishActions,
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

        val targetLanguage = when {
            editorConfig.isSensitive -> LanguageMode.ENGLISH
            restarting -> {
                if (!state.configuration.sinhalaPhoneticEnabled &&
                    state.languageMode == LanguageMode.SINHALA_PHONETIC
                ) {
                    LanguageMode.SINHALA_DIRECT
                } else {
                    state.languageMode
                }
            }
            else -> state.configuration.resolveInitialLanguageMode()
        }

        val targetShift = if (editorConfig.isSensitive) {
            ShiftState.OFF
        } else if (restarting) {
            state.shiftState
        } else if (targetLanguage == LanguageMode.SINHALA_DIRECT) {
            ShiftState.OFF
        } else {
            editorConfig.initialShiftState
        }

        val shouldRebuildLayout = !restarting ||
            state.mode != targetMode ||
            state.shiftState != targetShift ||
            state.languageMode != targetLanguage ||
            state.editorConfiguration != editorConfig

        val nextLayout = if (shouldRebuildLayout) {
            layoutEngine.buildLayout(
                mode = targetMode,
                shiftState = targetShift,
                languageTag = targetLanguage.languageTag,
                editorConfiguration = editorConfig,
                languageMode = targetLanguage,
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
                languageMode = targetLanguage,
                languageTag = targetLanguage.languageTag,
                editorConfiguration = editorConfig,
                cursorState = resetCursor,
                composingState = ComposingState(),
                interactionState = KeyboardInteractionState(isVisible = state.interactionState.isVisible),
                layout = nextLayout,
            ),
        )
    }

    private fun withLayoutConfig(
        state: KeyboardState,
        nextMode: KeyboardMode,
        nextShift: ShiftState,
        nextLanguage: LanguageMode,
        layoutEngine: KeyboardLayoutEngine,
    ): KeyboardState {
        if (
            state.mode == nextMode &&
            state.shiftState == nextShift &&
            state.languageMode == nextLanguage
        ) {
            return state
        }
        val nextTag = nextLanguage.languageTag
        return state.copy(
            mode = nextMode,
            shiftState = nextShift,
            languageMode = nextLanguage,
            languageTag = nextTag,
            layout = layoutEngine.buildLayout(
                mode = nextMode,
                shiftState = nextShift,
                languageTag = nextTag,
                editorConfiguration = state.editorConfiguration,
                languageMode = nextLanguage,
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
