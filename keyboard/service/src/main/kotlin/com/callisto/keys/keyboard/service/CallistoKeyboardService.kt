package com.callisto.keys.keyboard.service

import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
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
    private var latestPreferences: KeyboardPreferences = KeyboardPreferences()
    private var latestTheme: KeyboardTheme = BuiltInThemes.CallistoMidnight
    private var lastObservedNonSensitiveLanguage: LanguageMode = LanguageMode.ENGLISH

    override fun onCreate() {
        super.onCreate()
        serviceScope = CoroutineScope(SupervisorJob() + dispatcherProvider.main)
        serviceScope.launch(dispatcherProvider.io) {
            dictionaryRepository.ensureSeeded()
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
            ),
        )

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
                        hapticStrength = prefs.hapticStrength,
                        soundLevel = prefs.soundLevel,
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
            }
        }

        logger.debug(TAG, "IME service created")
    }

    override fun onCreateInputView(): View {
        val view = CallistoKeyboardView(
            context = this,
            externalScope = serviceScope,
        ).apply {
            onKeyboardEvent = { event -> eventProcessor.process(event) }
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
        eventProcessor.process(
            KeyboardEvent.SelectionChanged(
                selectionStart = newSelStart,
                selectionEnd = newSelEnd,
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
