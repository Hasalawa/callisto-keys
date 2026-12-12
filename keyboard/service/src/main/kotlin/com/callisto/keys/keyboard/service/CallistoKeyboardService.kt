package com.callisto.keys.keyboard.service

import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import com.callisto.keys.core.ai.engine.SuggestionEngine
import com.callisto.keys.core.ai.engine.SuggestionTrigger
import com.callisto.keys.core.ai.privacy.AIPrivacyPolicy
import com.callisto.keys.core.ai.repository.PersonalDictionaryRepository
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.language.dictionary.WordCandidateProvider
import com.callisto.keys.core.language.engine.TransliterationEngine
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.SinhalaDictionaryRepository
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.UpdateLastUsedLanguageModeUseCase
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.editing.TextEditingController
import com.callisto.keys.keyboard.engine.event.HardwareKeyHandler
import com.callisto.keys.keyboard.engine.event.HardwareKeyInput
import com.callisto.keys.keyboard.engine.event.HardwareKeyResult
import com.callisto.keys.keyboard.engine.event.KeyActionDispatcher
import com.callisto.keys.keyboard.engine.event.KeyEventProcessor
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.layout.KeyboardLayoutEngine
import com.callisto.keys.keyboard.engine.state.KeyboardLanguageServices
import com.callisto.keys.keyboard.presentation.CallistoKeyboardView
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.KeyboardTheme
import com.callisto.keys.keyboard.theme.repository.ThemeRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val TAG = "CallistoKeyboardService"

/**
 * Genuine Android Input Method Editor service for Callisto Keys.
 * Orchestrates lifecycle, editor awareness, preference synchronization, hardware key routing,
 * and low-latency custom View rendering.
 */
@AndroidEntryPoint
class CallistoKeyboardService : InputMethodService() {

    @Inject
    lateinit var observeKeyboardPreferences: ObserveKeyboardPreferencesUseCase

    @Inject
    lateinit var updateLastUsedLanguageMode: UpdateLastUsedLanguageModeUseCase

    @Inject
    lateinit var transliterationEngine: TransliterationEngine

    @Inject
    lateinit var wordCandidateProvider: WordCandidateProvider

    @Inject
    lateinit var normalizationService: SinhalaNormalizationService

    @Inject
    lateinit var dictionaryRepository: SinhalaDictionaryRepository

    @Inject
    lateinit var themeRepository: ThemeRepository

    @Inject
    lateinit var suggestionEngine: SuggestionEngine

    @Inject
    lateinit var personalDictionaryRepository: PersonalDictionaryRepository

    @Inject
    lateinit var dispatcherProvider: DispatcherProvider

    @Inject
    lateinit var timeProvider: TimeProvider

    @Inject
    lateinit var logger: CallistoLogger

    private lateinit var serviceScope: CoroutineScope
    private lateinit var inputConnectionBridge: AndroidInputConnectionBridge
    private lateinit var eventProcessor: KeyEventProcessor
    private val hardwareKeyHandler = HardwareKeyHandler()

    private var keyboardView: CallistoKeyboardView? = null
    private val insetLocation = IntArray(2)
    private var latestPreferences: KeyboardPreferences = KeyboardPreferences()
    private var latestTheme: KeyboardTheme = BuiltInThemes.CallistoMidnight
    private var lastObservedNonSensitiveLanguage: LanguageMode = LanguageMode.ENGLISH
    private val aiTriggerFlow = MutableSharedFlow<SuggestionTrigger>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    override fun onCreate() {
        super.onCreate()
        serviceScope = CoroutineScope(SupervisorJob() + dispatcherProvider.main)
        serviceScope.launch(dispatcherProvider.io) {
            dictionaryRepository.ensureSeeded()
            personalDictionaryRepository.warmSnapshot()
        }

        inputConnectionBridge = AndroidInputConnectionBridge(
            inputConnectionProvider = { currentInputConnection },
            logger = logger,
        )
        val editingController = TextEditingController(inputConnectionBridge)
        val actionDispatcher = KeyActionDispatcher(editingController)
        eventProcessor = KeyEventProcessor(
            dispatcher = actionDispatcher,
            timeProvider = timeProvider,
            layoutEngine = KeyboardLayoutEngine,
            languageServices = KeyboardLanguageServices(
                transliterationEngine = transliterationEngine,
                candidateProvider = wordCandidateProvider,
                normalizationService = normalizationService,
                suggestionEngine = suggestionEngine,
            ),
        )

        serviceScope.launch {
            suggestionEngine.observeEnhancedSuggestions(aiTriggerFlow)
                .collect { enhanced ->
                    if (enhanced.isAiLoading || enhanced.suggestions.any { it.isAiGenerated }) {
                        eventProcessor.process(
                            KeyboardEvent.SmartSuggestionsUpdated(
                                suggestions = enhanced.suggestions,
                                isAiLoading = enhanced.isAiLoading,
                                currentWordSnapshot = enhanced.requestId,
                            ),
                        )
                    }
                }
        }

        serviceScope.launch {
            combine(
                observeKeyboardPreferences(),
                themeRepository.observeActiveTheme(),
            ) { prefs, theme -> prefs to theme }
                .distinctUntilChanged()
                .collectLatest { (prefs, theme) ->
                    latestPreferences = prefs
                    latestTheme = theme
                    lastObservedNonSensitiveLanguage = prefs.lastUsedLanguageMode
                    val config = KeyboardConfiguration(
                        heightPreset = prefs.heightPreset,
                        defaultLayout = prefs.defaultLayout,
                        soundEnabled = prefs.soundEnabled,
                        hapticEnabled = prefs.hapticEnabled,
                        defaultLanguageMode = prefs.defaultLanguageMode,
                        defaultSinhalaInputMethod = prefs.defaultSinhalaInputMethod,
                        sinhalaPhoneticEnabled = prefs.sinhalaPhoneticEnabled,
                        suggestionsEnabled = prefs.suggestionsEnabled,
                        rememberLastLanguage = prefs.rememberLastLanguage,
                        lastUsedLanguageMode = prefs.lastUsedLanguageMode,
                        phoneticCommitTopSuggestionOnSpace = prefs.phoneticCommitTopSuggestionOnSpace,
                        customHeightDp = prefs.customHeightDp,
                        keySizePreset = prefs.keySizePreset,
                        keySpacingPreset = prefs.keySpacingPreset,
                        keyboardWidthPercent = prefs.keyboardWidthPercent,
                        keyShapePreset = prefs.keyShapePreset,
                        fontScalePreset = prefs.fontScalePreset,
                        keyPressPreviewEnabled = prefs.keyPressPreviewEnabled,
                        fallingFlowersEnabled = prefs.fallingFlowersEnabled,
                        fallingHeartsEnabled = prefs.fallingHeartsEnabled,
                        hapticStrength = prefs.hapticStrength,
                        soundLevel = prefs.soundLevel,
                        aiSuggestionsEnabled = prefs.aiSuggestionsEnabled,
                        nextWordPredictionEnabled = prefs.nextWordPredictionEnabled,
                        grammarAssistanceEnabled = prefs.grammarAssistanceEnabled,
                        sentenceImprovementEnabled = prefs.sentenceImprovementEnabled,
                        aiAutocorrectionEnabled = prefs.aiAutocorrectionEnabled,
                        autocorrectionLevel = prefs.autocorrectionLevel,
                        suggestionCount = prefs.suggestionCount,
                        allowRemoteAiProcessing = prefs.allowRemoteAiProcessing,
                        disableRemoteForSensitiveContexts = prefs.disableRemoteForSensitiveContexts,
                    )
                    eventProcessor.process(KeyboardEvent.ConfigurationUpdated(config))
                    keyboardView?.applyKeyboardTheme(theme, prefs)
                    keyboardView?.updateConfiguration(config)
                }
        }

        serviceScope.launch {
            eventProcessor.state.collect { state ->
                keyboardView?.renderState(state)
                if (
                    latestPreferences.rememberLastLanguage &&
                    !state.editorConfiguration.isSensitive &&
                    state.languageMode != lastObservedNonSensitiveLanguage
                ) {
                    lastObservedNonSensitiveLanguage = state.languageMode
                    launch {
                        updateLastUsedLanguageMode(state.languageMode)
                    }
                }
                if (
                    latestPreferences.allowRemoteAiProcessing &&
                    state.interactionState.isVisible &&
                    !state.editorConfiguration.isSensitive &&
                    !state.editorConfiguration.noPersonalizedLearning &&
                    !state.editorConfiguration.noSuggestions &&
                    !state.composingState.suggestionsDismissed
                ) {
                    val activeWord = state.composingState.latinBuffer.ifEmpty {
                        state.composingState.directBuffer.ifEmpty { state.composingState.englishBuffer }
                    }
                    val ctx = suggestionEngine.buildContext(
                        textBeforeCursor = state.composingState.textBeforeCursorWindow,
                        currentWord = activeWord,
                        languageMode = state.languageMode,
                    )
                    val policy = AIPrivacyPolicy.from(
                        preferences = latestPreferences,
                        isSensitiveField = state.editorConfiguration.isSensitive,
                        noPersonalizedLearning = state.editorConfiguration.noPersonalizedLearning,
                        noSuggestions = state.editorConfiguration.noSuggestions,
                        isPasswordOrPin = state.editorConfiguration.isSensitive,
                        isEmailOrUri = state.editorConfiguration.fieldType == EditorFieldType.EMAIL ||
                            state.editorConfiguration.fieldType == EditorFieldType.URI,
                    )
                    aiTriggerFlow.tryEmit(
                        SuggestionTrigger(
                            requestId = activeWord,
                            context = ctx,
                            preferences = latestPreferences,
                            policy = policy,
                            localBaseline = state.composingState.smartSuggestions,
                        ),
                    )
                }
            }
        }

        logger.debug(TAG, "IME service created")
    }

    override fun onCreateInputView(): View {
        window?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        val view = CallistoKeyboardView(
            context = this,
            externalScope = serviceScope,
            fullScreenOverlaySupported = true,
        ).apply {
            onKeyboardEvent = { event ->
                eventProcessor.process(event)
                if (event is KeyboardEvent.RequestSentenceAssist && latestPreferences.allowRemoteAiProcessing) {
                    val curState = eventProcessor.state.value
                    val selected = curState.composingState.selectedTextPreview
                    if (selected.isNotEmpty()) {
                        val policy = AIPrivacyPolicy.from(
                            preferences = latestPreferences,
                            isSensitiveField = curState.editorConfiguration.isSensitive,
                            noPersonalizedLearning = curState.editorConfiguration.noPersonalizedLearning,
                            noSuggestions = curState.editorConfiguration.noSuggestions,
                        )
                        serviceScope.launch {
                            val enhanced = suggestionEngine.requestSentenceAssist(
                                originalText = selected,
                                style = event.style,
                                languageMode = curState.languageMode,
                                policy = policy,
                            )
                            if (enhanced.isNotEmpty()) {
                                eventProcessor.process(
                                    KeyboardEvent.SentenceAssistUpdated(
                                        originalText = selected,
                                        style = event.style,
                                        suggestions = enhanced,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
            applyKeyboardTheme(latestTheme, latestPreferences)
            renderState(eventProcessor.state.value)
        }
        keyboardView = view
        return view
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        keyboardView?.cancelActiveTouches()
        val editorConfig = EditorInfoMapper.map(attribute)
        eventProcessor.process(
            KeyboardEvent.SessionStarted(
                editorConfiguration = editorConfig,
                restarting = restarting,
            ),
        )
        logger.debug(
            TAG,
            "onStartInput field=${editorConfig.fieldType} action=${editorConfig.imeAction} sensitive=${editorConfig.isSensitive} restarting=$restarting",
        )
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val editorConfig = EditorInfoMapper.map(info)
        eventProcessor.process(
            KeyboardEvent.SessionStarted(
                editorConfiguration = editorConfig,
                restarting = restarting,
            ),
        )
        eventProcessor.process(KeyboardEvent.SessionVisible)
        keyboardView?.applyKeyboardTheme(latestTheme, latestPreferences)
        keyboardView?.renderState(eventProcessor.state.value)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        keyboardView?.cancelActiveTouches()
        eventProcessor.process(KeyboardEvent.SessionFinished)
        super.onFinishInputView(finishingInput)
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        super.onUpdateSelection(
            oldSelStart,
            oldSelEnd,
            newSelStart,
            newSelEnd,
            candidatesStart,
            candidatesEnd,
        )
        val curState = eventProcessor.state.value
        val editor = curState.editorConfiguration
        val hasSelection = newSelStart >= 0 && newSelEnd > newSelStart
        val safeSelected = if (
            hasSelection &&
            !editor.isSensitive &&
            !editor.noPersonalizedLearning &&
            !editor.noSuggestions &&
            latestPreferences.sentenceImprovementEnabled
        ) {
            inputConnectionBridge.getSelectedText()?.toString().orEmpty().take(240)
        } else {
            ""
        }
        val safeContext = if (
            !editor.isSensitive &&
            !editor.noPersonalizedLearning &&
            !editor.noSuggestions &&
            !curState.composingState.isComposing &&
            curState.composingState.englishBuffer.isEmpty()
        ) {
            inputConnectionBridge.getTextBeforeCursor(96)?.toString().orEmpty()
        } else {
            ""
        }
        eventProcessor.process(
            KeyboardEvent.SelectionChanged(
                selectionStart = newSelStart,
                selectionEnd = newSelEnd,
                selectedText = safeSelected,
                textBeforeCursor = safeContext,
            ),
        )
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val result = hardwareKeyHandler.handle(event.toHardwareKeyInput(isDown = true))
        if (result is HardwareKeyResult.Consumed) {
            keyboardView?.cancelActiveTouches()
            result.events.forEach { eventProcessor.process(it) }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val result = hardwareKeyHandler.handle(event.toHardwareKeyInput(isDown = false))
        if (result is HardwareKeyResult.Consumed) {
            result.events.forEach { eventProcessor.process(it) }
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val bodyView = keyboardView?.keyboardBodyView ?: return
        if (bodyView.height > 0 && bodyView.isShown) {
            bodyView.getLocationInWindow(insetLocation)
            val bodyTop = insetLocation[1].coerceAtLeast(0)
            outInsets.contentTopInsets = bodyTop
            outInsets.visibleTopInsets = bodyTop
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_VISIBLE
        }
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        keyboardView?.cancelActiveTouches()
        keyboardView?.requestLayout()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_BACKGROUND) {
            keyboardView?.releaseCachedResources()
        }
    }

    override fun onDestroy() {
        keyboardView?.cancelActiveTouches()
        keyboardView?.releaseCachedResources()
        keyboardView = null
        if (::serviceScope.isInitialized) {
            serviceScope.cancel()
        }
        logger.debug(TAG, "IME service destroyed")
        super.onDestroy()
    }

    private fun KeyEvent.toHardwareKeyInput(isDown: Boolean): HardwareKeyInput {
        val isSoft = (flags and KeyEvent.FLAG_SOFT_KEYBOARD) != 0
        return HardwareKeyInput(
            keyCode = keyCode,
            isDown = isDown,
            unicodeChar = unicodeChar,
            isShiftPressed = isShiftPressed,
            isCapsLockOn = isCapsLockOn,
            isCtrlOrMetaPressed = isCtrlPressed || isMetaPressed || isAltPressed,
            isSoftKeyboardFlag = isSoft,
            interceptPrintableKeys = false,
        )
    }
}
