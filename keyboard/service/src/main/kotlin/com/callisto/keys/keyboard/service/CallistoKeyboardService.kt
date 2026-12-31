package com.callisto.keys.keyboard.service

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import java.io.File
import com.callisto.keys.core.ai.cache.SuggestionCache
import com.callisto.keys.core.ai.engine.SuggestionEngine
import com.callisto.keys.core.ai.engine.SuggestionTrigger
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.ai.privacy.AIPrivacyPolicy
import com.callisto.keys.core.ai.repository.PersonalDictionaryRepository
import com.callisto.keys.core.clipboard.manager.CallistoClipboardManager
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.common.performance.CachePolicy
import com.callisto.keys.core.common.performance.KeyboardStartupMetrics
import com.callisto.keys.core.common.performance.MetricKind
import com.callisto.keys.core.common.performance.PerformanceMonitor
import com.callisto.keys.core.common.security.SecureConfigurationValidator
import com.callisto.keys.core.language.dictionary.WordCandidateProvider
import com.callisto.keys.core.language.engine.TransliterationEngine
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.SinhalaDictionaryRepository
import com.callisto.keys.core.media.insertion.ContentUriValidator
import com.callisto.keys.core.media.insertion.MediaContentInserter
import com.callisto.keys.core.media.insertion.RichContentSupportChecker
import com.callisto.keys.core.media.manager.CallistoMediaManager
import com.callisto.keys.core.media.model.MediaInsertEvent
import com.callisto.keys.core.media.model.RichContentInsertResult
import com.callisto.keys.core.personalization.domain.engine.PersonalizationEngine
import com.callisto.keys.core.personalization.domain.model.PersonalizationEvent
import com.callisto.keys.core.personalization.domain.repository.TypingBehaviorRepository
import com.callisto.keys.core.voice.VoiceInputManager
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import com.callisto.keys.core.voice.state.VoiceInputState
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.model.VoiceLanguagePreference
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.SetClipboardCapturePausedUseCase
import com.callisto.keys.domain.usecase.SetDefaultEmojiSkinToneUseCase
import com.callisto.keys.domain.usecase.SetPreferredEmojiCategoryUseCase
import com.callisto.keys.domain.usecase.UpdateLastUsedLanguageModeUseCase
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.editing.TextEditingController
import com.callisto.keys.keyboard.engine.event.HardwareKeyHandler
import com.callisto.keys.keyboard.engine.event.HardwareKeyInput
import com.callisto.keys.keyboard.engine.event.HardwareKeyResult
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.event.KeyActionDispatcher
import com.callisto.keys.keyboard.engine.event.KeyEventProcessor
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.layout.KeyboardLayoutEngine
import com.callisto.keys.keyboard.engine.state.KeyboardLanguageServices
import com.callisto.keys.keyboard.presentation.CallistoKeyboardView
import com.callisto.keys.keyboard.swipe.domain.repository.SwipeDictionaryRepository
import com.callisto.keys.keyboard.swipe.domain.usecase.DecodeSwipeGestureUseCase
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.KeyboardTheme
import com.callisto.keys.keyboard.theme.repository.ThemeRepository
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.atomic.AtomicLong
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

    @Inject
    lateinit var voiceInputManager: VoiceInputManager

    @Inject
    lateinit var clipboardManager: CallistoClipboardManager

    @Inject
    lateinit var updateClipboardCapturePaused: SetClipboardCapturePausedUseCase

    @Inject
    lateinit var mediaManager: CallistoMediaManager

    @Inject
    lateinit var mediaContentInserter: MediaContentInserter

    @Inject
    lateinit var updateDefaultEmojiSkinTone: SetDefaultEmojiSkinToneUseCase

    @Inject
    lateinit var decodeSwipeGestureUseCase: DecodeSwipeGestureUseCase

    @Inject
    lateinit var swipeDictionaryRepository: SwipeDictionaryRepository

    @Inject
    lateinit var personalizationEngine: PersonalizationEngine

    @Inject
    lateinit var typingBehaviorRepository: TypingBehaviorRepository

    @Inject
    lateinit var setPreferredEmojiCategory: SetPreferredEmojiCategoryUseCase

    @Inject
    lateinit var suggestionCache: SuggestionCache

    @Inject
    lateinit var startupMetrics: KeyboardStartupMetrics

    @Inject
    lateinit var performanceMonitor: PerformanceMonitor

    @Inject
    lateinit var contentUriValidator: ContentUriValidator

    private var serviceCreateStartNs: Long = 0L

    private lateinit var serviceScope: CoroutineScope
    private lateinit var swipeCandidateController: SwipeCandidateController
    private lateinit var inputConnectionBridge: AndroidInputConnectionBridge
    private lateinit var eventProcessor: KeyEventProcessor
    private val hardwareKeyHandler = HardwareKeyHandler()
    private val inputSessionTokenCounter = AtomicLong(1L)

    @Volatile
    private var currentInputSessionToken: Long = 1L

    private var keyboardView: CallistoKeyboardView? = null
    private var latestEditorInfo: EditorInfo? = null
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
        val createStartNs = System.nanoTime()
        serviceCreateStartNs = createStartNs
        super.onCreate()
        serviceScope = CoroutineScope(SupervisorJob() + dispatcherProvider.main)
        swipeCandidateController = SwipeCandidateController(
            scope = serviceScope,
            dispatcherProvider = dispatcherProvider,
            decodeSwipeGestureUseCase = decodeSwipeGestureUseCase,
        )
        serviceScope.launch(dispatcherProvider.io) {
            runCatching { dictionaryRepository.ensureSeeded() }
                .onFailure { logger.warn(TAG, "Sinhala dictionary warmup failed", it) }
            runCatching { personalDictionaryRepository.warmSnapshot() }
                .onFailure { logger.warn(TAG, "Personal dictionary warmup failed", it) }
            runCatching { swipeDictionaryRepository.ensureIndexed() }
                .onFailure { logger.warn(TAG, "Swipe dictionary index warmup failed", it) }
            runCatching { typingBehaviorRepository.warmSnapshot() }
                .onFailure { logger.warn(TAG, "Personalization snapshot warmup failed", it) }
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
            voiceInputManager.snapshot.collect { voiceSnapshot ->
                val state = eventProcessor.state.value
                keyboardView?.renderVoiceState(
                    snapshot = voiceSnapshot,
                    voiceTypingEnabled = latestPreferences.voiceTypingEnabled,
                    sensitive = state.editorConfiguration.isSensitive,
                )
            }
        }

        serviceScope.launch {
            voiceInputManager.commitEvents.collect { commitEvent ->
                val state = eventProcessor.state.value
                if (
                    !voiceInputManager.privacyGuard.canCommitTranscript(
                        expectedInputToken = commitEvent.inputSessionToken,
                        currentInputToken = currentInputSessionToken,
                        isSensitiveField = state.editorConfiguration.isSensitive,
                    )
                ) {
                    return@collect
                }
                inputConnectionBridge.finishComposingText()
                val selected = inputConnectionBridge.getSelectedText()
                val textBefore = inputConnectionBridge.getTextBeforeCursor(8)
                val formatted = voiceInputManager.textProcessor.formatForInsertion(
                    rawText = commitEvent.rawText,
                    textBeforeCursor = textBefore,
                    hasSelection = !selected.isNullOrEmpty(),
                    autoCapitalization = commitEvent.autoCapitalization,
                    autoPunctuation = commitEvent.autoPunctuation,
                    isSinhalaContext = commitEvent.languageTag?.startsWith("si") == true,
                )
                if (formatted.isNotEmpty()) {
                    inputConnectionBridge.commitText(formatted, 1)
                }
            }
        }

        serviceScope.launch {
            clipboardManager.state.collect { clipState ->
                val state = eventProcessor.state.value
                keyboardView?.renderClipboardState(
                    clipboardState = clipState,
                    sensitive = state.editorConfiguration.isSensitive,
                )
            }
        }

        serviceScope.launch {
            clipboardManager.pasteEvents.collect { pasteReq ->
                val state = eventProcessor.state.value
                if (
                    clipboardManager.securityManager.canPaste(
                        expectedSessionToken = pasteReq.inputSessionToken,
                        currentSessionToken = currentInputSessionToken,
                        isSensitiveField = state.editorConfiguration.isSensitive,
                    )
                ) {
                    inputConnectionBridge.finishComposingText()
                    inputConnectionBridge.commitText(pasteReq.text, 1)
                }
            }
        }

        serviceScope.launch {
            mediaManager.state.collect { mediaState ->
                val state = eventProcessor.state.value
                keyboardView?.renderMediaState(
                    mediaState = mediaState,
                    sensitive = state.editorConfiguration.isSensitive,
                )
            }
        }

        serviceScope.launch {
            mediaManager.insertEvents.collect { mediaEvent ->
                val state = eventProcessor.state.value
                when (mediaEvent) {
                    is MediaInsertEvent.CommitEmoji -> {
                        if (!state.editorConfiguration.isSensitive) {
                            inputConnectionBridge.finishComposingText()
                            inputConnectionBridge.commitText(mediaEvent.text, 1)
                        }
                    }

                    is MediaInsertEvent.InsertRichContent -> {
                        val resolvedEditorInfo = latestEditorInfo ?: currentInputEditorInfo
                        val primaryFile = File(mediaEvent.filePath)
                        var result = mediaContentInserter.insertMedia(
                            inputConnection = currentInputConnection,
                            editorInfo = resolvedEditorInfo,
                            editorConfiguration = state.editorConfiguration,
                            expectedSessionToken = mediaEvent.inputSessionToken,
                            currentSessionToken = currentInputSessionToken,
                            localFile = primaryFile,
                            mimeType = mediaEvent.mimeType,
                            description = mediaEvent.description,
                            linkUrl = mediaEvent.linkUrl,
                        )
                        if (
                            result is RichContentInsertResult.UnsupportedByEditor &&
                            contentUriValidator.isValidStickerId(mediaEvent.stickerId) &&
                            mediaEvent.mimeType == "image/webp" &&
                            RichContentSupportChecker.supportsMimeType(
                                state.editorConfiguration.supportedContentMimeTypes,
                                "image/png",
                            )
                        ) {
                            val pngSibling = File(primaryFile.parentFile, "${mediaEvent.stickerId}.png")
                            if (contentUriValidator.isValidLocalMediaFile(pngSibling, "image/png")) {
                                result = mediaContentInserter.insertMedia(
                                    inputConnection = currentInputConnection,
                                    editorInfo = resolvedEditorInfo,
                                    editorConfiguration = state.editorConfiguration,
                                    expectedSessionToken = mediaEvent.inputSessionToken,
                                    currentSessionToken = currentInputSessionToken,
                                    localFile = pngSibling,
                                    mimeType = "image/png",
                                    description = mediaEvent.description,
                                    linkUrl = mediaEvent.linkUrl,
                                )
                            }
                        }
                        mediaManager.onRichContentResult(result)
                    }

                    is MediaInsertEvent.ShareExternalUri -> {
                        val shareUri = Uri.parse(mediaEvent.uriString)
                        if (
                            !contentUriValidator.isOwnedFileProviderUri(shareUri, mediaContentInserter.fileProviderAuthority) ||
                            !SecureConfigurationValidator.isAllowedMediaMimeType(mediaEvent.mimeType)
                        ) {
                            logger.warn(TAG, "Blocked invalid external media share URI")
                            return@collect
                        }
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = mediaEvent.mimeType
                            putExtra(Intent.EXTRA_STREAM, shareUri)
                            clipData = ClipData.newRawUri(mediaEvent.title, shareUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        val chooser = Intent.createChooser(shareIntent, mediaEvent.title).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching { startActivity(chooser) }
                            .onFailure { logger.warn(TAG, "Unable to open media share chooser", it) }
                    }

                    is MediaInsertEvent.CopyLinkFallback -> {
                        runCatching {
                            val systemClipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            systemClipboard?.setPrimaryClip(
                                ClipData.newPlainText(mediaEvent.label, mediaEvent.url),
                            )
                        }.onFailure { logger.warn(TAG, "Unable to copy fallback link", it) }
                    }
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
                        voiceTypingEnabled = prefs.voiceTypingEnabled,
                        voiceLanguagePreference = prefs.voiceLanguagePreference,
                        clipboardHistoryEnabled = prefs.clipboardHistoryEnabled,
                        swipeTypingEnabled = prefs.swipeTypingEnabled,
                        swipeTrailEnabled = prefs.swipeTrailEnabled,
                        swipeSensitivity = prefs.swipeSensitivity,
                        swipeMinDistanceDp = prefs.swipeMinDistanceDp,
                        swipeSmoothingLevel = prefs.swipeSmoothingLevel,
                        swipeCandidateCount = prefs.swipeCandidateCount,
                        swipeAutoInsertEnabled = prefs.swipeAutoInsertEnabled,
                        swipeEnglishEnabled = prefs.swipeEnglishEnabled,
                        swipeSinhalaExperimentalEnabled = prefs.swipeSinhalaExperimentalEnabled,
                        personalizationEnabled = prefs.personalizationEnabled,
                        personalizedSuggestionsEnabled = prefs.personalizedSuggestionsEnabled,
                        learnAcceptedSuggestions = prefs.learnAcceptedSuggestions,
                        learnFromCorrections = prefs.learnFromCorrections,
                        languagePreferenceAssistanceEnabled = prefs.languagePreferenceAssistanceEnabled,
                        adaptiveRecommendationsEnabled = prefs.adaptiveRecommendationsEnabled,
                        personalizedEmojiOrderingEnabled = prefs.personalizedEmojiOrderingEnabled,
                        preferredEmojiCategory = prefs.preferredEmojiCategory,
                    )
                    clipboardManager.onPreferencesChanged(prefs)
                    mediaManager.onPreferencesChanged(prefs)
                    voiceInputManager.updateContext(
                        inputSessionToken = currentInputSessionToken,
                        isSensitiveField = eventProcessor.state.value.editorConfiguration.isSensitive,
                        preferences = resolveEffectiveVoicePreferences(prefs),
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
                    !state.editorConfiguration.noPersonalizedLearning &&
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
                    !state.editorConfiguration.isPaymentField &&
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
                        isPaymentField = state.editorConfiguration.isPaymentField,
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

        startupMetrics.recordServiceCreate((System.nanoTime() - createStartNs) / 1_000_000L)
        logger.debug(TAG, "IME service created")
    }

    override fun onCreateInputView(): View {
        val inputViewStartNs = System.nanoTime()
        window?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        val view = CallistoKeyboardView(
            context = this,
            externalScope = serviceScope,
            fullScreenOverlaySupported = true,
        ).apply {
            onKeyboardEvent = { event ->
                val eventStartNs = System.nanoTime()
                val stateBefore = eventProcessor.state.value
                recordPersonalizationEvent(event, stateBefore)
                if (event is KeyboardEvent.SuggestionSelected &&
                    event.suggestion.suggestionType == SuggestionType.SWIPE_CANDIDATE &&
                    !stateBefore.editorConfiguration.isSensitive &&
                    !stateBefore.editorConfiguration.noPersonalizedLearning &&
                    latestPreferences.personalizationEnabled
                ) {
                    swipeDictionaryRepository.recordAcceptedWord(
                        word = event.suggestion.text,
                        languageTag = event.suggestion.language,
                    )
                }
                if (!handleClipboardSearchEvent(event) && !handleMediaSearchEvent(event)) {
                    eventProcessor.process(event)
                }
                performanceMonitor.recordNanos(MetricKind.KEY_PRESS, System.nanoTime() - eventStartNs)
                if (event is KeyboardEvent.CycleLanguageMode || event is KeyboardEvent.SetLanguageMode) {
                    val stateAfter = eventProcessor.state.value
                    emitPersonalizationSignal(
                        PersonalizationEvent.LanguageModeUsed(stateAfter.languageMode),
                        stateAfter,
                    )
                }
                if (event is KeyboardEvent.RequestSentenceAssist && latestPreferences.allowRemoteAiProcessing) {
                    val curState = eventProcessor.state.value
                    val selected = curState.composingState.selectedTextPreview
                    if (selected.isNotEmpty()) {
                        val policy = AIPrivacyPolicy.from(
                            preferences = latestPreferences,
                            isSensitiveField = curState.editorConfiguration.isSensitive,
                            noPersonalizedLearning = curState.editorConfiguration.noPersonalizedLearning,
                            noSuggestions = curState.editorConfiguration.noSuggestions,
                            isPasswordOrPin = curState.editorConfiguration.isSensitive,
                            isPaymentField = curState.editorConfiguration.isPaymentField,
                            isEmailOrUri = curState.editorConfiguration.fieldType == EditorFieldType.EMAIL ||
                                curState.editorConfiguration.fieldType == EditorFieldType.URI,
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
            onVoiceMicClick = {
                swipeCandidateController.cancelPending()
                handleVoiceMicAction()
            }
            onVoiceStopClick = {
                voiceInputManager.stopListening()
            }
            onVoiceCancelClick = {
                voiceInputManager.cancel()
            }
            onVoiceConfirmClick = {
                voiceInputManager.confirmPendingTranscript()
            }
            onVoiceCycleLanguageClick = {
                serviceScope.launch {
                    val currentLang = voiceInputManager.snapshot.value.activeLanguage
                    val currentVoiceState = voiceInputManager.snapshot.value.state
                    val nextLang = voiceInputManager.cycleVoiceLanguage(currentLang)
                    val updatedPrefs = latestPreferences.copy(voiceLanguagePreference = nextLang)
                    latestPreferences = updatedPrefs
                    if (currentVoiceState != VoiceInputState.IDLE && currentVoiceState != VoiceInputState.STOPPED) {
                        voiceInputManager.cancel()
                        handleVoiceMicAction(overridePreferences = updatedPrefs)
                    } else {
                        voiceInputManager.updateContext(
                            inputSessionToken = currentInputSessionToken,
                            isSensitiveField = eventProcessor.state.value.editorConfiguration.isSensitive,
                            preferences = updatedPrefs,
                        )
                    }
                }
            }
            onVoiceRetryOrPermissionClick = {
                handleVoicePermissionOrRetry()
            }
            onClipboardToggleClick = {
                swipeCandidateController.cancelPending()
                mediaManager.closePanel()
                clipboardManager.togglePanel()
            }
            onClipboardSearchDoneClick = {
                clipboardManager.toggleSearchMode()
            }
            onClipboardSearchClearClick = {
                clipboardManager.clearSearch()
            }
            onClipboardSearchQuickPasteClick = { item ->
                clipboardManager.pasteItem(item)
            }
            onClipboardSearchQuickSnippetClick = { snippet ->
                clipboardManager.pasteSnippet(snippet)
            }
            onClipboardTabSelected = { tab ->
                clipboardManager.selectTab(tab)
            }
            onClipboardSearchToggleClick = {
                clipboardManager.toggleSearchMode()
            }
            onClipboardManualCaptureClick = {
                clipboardManager.captureCurrentClipboard(manualTrigger = true)
            }
            onClipboardTogglePauseClick = {
                serviceScope.launch {
                    updateClipboardCapturePaused(!latestPreferences.clipboardCapturePaused)
                }
            }
            onClipboardClearRequestedClick = {
                clipboardManager.requestClearConfirmation()
            }
            onClipboardClearConfirmedClick = { preservePinned ->
                clipboardManager.confirmClearHistory(preservePinned)
            }
            onClipboardClearCancelledClick = {
                clipboardManager.cancelClearConfirmation()
            }
            onClipboardCloseClick = {
                clipboardManager.closePanel()
            }
            onClipboardPasteItemClick = { item ->
                clipboardManager.pasteItem(item)
            }
            onClipboardPasteSnippetClick = { snippet ->
                clipboardManager.pasteSnippet(snippet)
            }
            onClipboardPinToggleClick = { item ->
                clipboardManager.togglePin(item)
            }
            onClipboardFavoriteToggleClick = { item ->
                clipboardManager.toggleFavorite(item)
            }
            onClipboardDeleteItemClick = { item ->
                clipboardManager.deleteItem(item)
            }
            onClipboardUndoDeleteClick = {
                clipboardManager.undoDelete()
            }
            onMediaToggleClick = {
                swipeCandidateController.cancelPending()
                clipboardManager.closePanel()
                mediaManager.togglePanel()
            }
            onMediaSearchDoneClick = {
                mediaManager.toggleSearchMode()
            }
            onMediaSearchClearClick = {
                mediaManager.clearSearch()
            }
            onMediaSearchQuickEmojiClick = { emoji ->
                mediaManager.onEmojiSelected(emoji)
            }
            onMediaTabSelected = { tab ->
                mediaManager.selectTab(tab)
            }
            onMediaSearchToggleClick = {
                mediaManager.toggleSearchMode()
            }
            onMediaBackspaceClick = {
                eventProcessor.process(KeyboardEvent.KeyPress(KeyAction.DeleteBackward))
            }
            onMediaCloseClick = {
                mediaManager.closePanel()
            }
            onMediaEmojiCategorySelected = { category ->
                mediaManager.selectEmojiCategory(category)
                val curState = eventProcessor.state.value
                emitPersonalizationSignal(
                    PersonalizationEvent.EmojiCategoryUsed(category.name),
                    curState,
                )
                if (
                    latestPreferences.personalizationEnabled &&
                    latestPreferences.personalizedEmojiOrderingEnabled &&
                    !curState.editorConfiguration.isSensitive &&
                    !curState.editorConfiguration.noPersonalizedLearning
                ) {
                    serviceScope.launch(dispatcherProvider.io) {
                        setPreferredEmojiCategory(category.name)
                    }
                }
            }
            onMediaSkinToneSelected = { tone ->
                mediaManager.selectSkinTone(tone)
                serviceScope.launch {
                    updateDefaultEmojiSkinTone(tone)
                }
            }
            onMediaEmojiClick = { emoji ->
                mediaManager.onEmojiSelected(emoji)
            }
            onMediaEmojiFavoriteToggleClick = { emoji ->
                mediaManager.toggleEmojiFavorite(emoji)
            }
            onMediaRemoveRecentEmojiClick = { emoji ->
                mediaManager.removeRecentEmoji(emoji)
            }
            onMediaClearRecentEmojisClick = {
                mediaManager.clearRecentEmojis()
            }
            onMediaGifCategoryClick = { query ->
                mediaManager.searchGifCategory(query)
            }
            onMediaGifSelectForPreview = { gif ->
                mediaManager.selectGifForPreview(gif)
            }
            onMediaGifInsertClick = { gif ->
                mediaManager.insertGif(gif)
            }
            onMediaGifFavoriteToggleClick = { gif ->
                mediaManager.toggleGifFavorite(gif)
            }
            onMediaGifDismissPreview = {
                mediaManager.dismissGifPreview()
            }
            onMediaGifLoadMoreClick = {
                mediaManager.loadMoreGifs()
            }
            onMediaGifRetryClick = {
                mediaManager.retryGifSearch()
            }
            onMediaStickerPackSelected = { packId ->
                mediaManager.selectStickerPack(packId)
            }
            onMediaStickerSelectForPreview = { sticker ->
                mediaManager.selectStickerForPreview(sticker)
            }
            onMediaStickerInsertClick = { sticker ->
                mediaManager.insertSticker(sticker)
            }
            onMediaStickerFavoriteToggleClick = { sticker ->
                mediaManager.toggleStickerFavorite(sticker)
            }
            onMediaStickerDismissPreview = {
                mediaManager.dismissStickerPreview()
            }
            onMediaShareFallbackClick = {
                mediaManager.triggerShareFallback()
            }
            onMediaCopyLinkFallbackClick = {
                mediaManager.triggerCopyLinkFallback()
            }
            onMediaDismissFallbackClick = {
                mediaManager.dismissFallbackPrompt()
            }
            onMediaLoadGifThumbnail = { url ->
                mediaManager.loadGifThumbnail(url)
            }
            onMediaLoadGifPreviewFile = { gif ->
                mediaManager.loadGifPreviewFile(gif)
            }
            onMediaLoadStickerThumbnail = { sticker ->
                mediaManager.loadStickerThumbnail(sticker)
            }
            onSwipeCompleted = { path, geometry ->
                val curState = eventProcessor.state.value
                val voiceState = voiceInputManager.snapshot.value.state
                val overlayActive = mediaManager.state.value.isPanelOpen ||
                    clipboardManager.state.value.isPanelOpen ||
                    (voiceState != VoiceInputState.IDLE && voiceState != VoiceInputState.STOPPED)
                if (!overlayActive && !curState.editorConfiguration.isSensitive) {
                    swipeCandidateController.onSwipeCompleted(
                        path = path,
                        geometry = geometry,
                        state = curState,
                        preferences = latestPreferences,
                        inputSessionToken = currentInputSessionToken,
                        currentSessionTokenProvider = { currentInputSessionToken },
                        textBeforeCursorProvider = {
                            inputConnectionBridge.getTextBeforeCursor(64)?.toString().orEmpty()
                        },
                        onResultEvent = { swipeEvent ->
                            eventProcessor.process(swipeEvent)
                            if (
                                swipeEvent is KeyboardEvent.SwipeWordCommitted &&
                                !curState.editorConfiguration.isSensitive &&
                                !curState.editorConfiguration.noPersonalizedLearning &&
                                latestPreferences.personalizationEnabled
                            ) {
                                val normalizedTag = if (swipeEvent.languageMode == LanguageMode.ENGLISH) "en" else "si"
                                swipeDictionaryRepository.recordAcceptedWord(
                                    word = swipeEvent.word,
                                    languageTag = normalizedTag,
                                )
                            }
                        },
                    )
                }
            }
            onSwipeCancelled = {
                swipeCandidateController.cancelPending()
            }
            renderState(eventProcessor.state.value)
            renderVoiceState(
                snapshot = voiceInputManager.snapshot.value,
                voiceTypingEnabled = latestPreferences.voiceTypingEnabled,
                sensitive = eventProcessor.state.value.editorConfiguration.isSensitive,
            )
            renderClipboardState(
                clipboardState = clipboardManager.state.value,
                sensitive = eventProcessor.state.value.editorConfiguration.isSensitive,
            )
            renderMediaState(
                mediaState = mediaManager.state.value,
                sensitive = eventProcessor.state.value.editorConfiguration.isSensitive,
            )
        }
        keyboardView = view
        startupMetrics.recordInputViewCreate((System.nanoTime() - inputViewStartNs) / 1_000_000L)
        return view
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        swipeCandidateController.cancelPending()
        keyboardView?.cancelActiveTouches()
        latestEditorInfo = attribute
        val editorConfig = EditorInfoMapper.map(attribute)
        val token = if (!restarting) {
            inputSessionTokenCounter.incrementAndGet()
        } else {
            currentInputSessionToken
        }
        currentInputSessionToken = token
        clipboardManager.onInputSessionUpdated(
            inputSessionToken = token,
            isSensitiveField = editorConfig.isSensitive,
            noPersonalizedLearning = editorConfig.noPersonalizedLearning,
        )
        mediaManager.onInputSessionUpdated(
            inputSessionToken = token,
            isSensitiveField = editorConfig.isSensitive,
            supportedContentMimeTypes = editorConfig.supportedContentMimeTypes,
            targetPackageName = attribute?.packageName,
            noPersonalizedLearning = editorConfig.noPersonalizedLearning,
        )
        voiceInputManager.updateContext(
            inputSessionToken = token,
            isSensitiveField = editorConfig.isSensitive,
            preferences = resolveEffectiveVoicePreferences(),
        )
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
        latestEditorInfo = info
        val editorConfig = EditorInfoMapper.map(info)
        eventProcessor.process(
            KeyboardEvent.SessionStarted(
                editorConfiguration = editorConfig,
                restarting = restarting,
            ),
        )
        eventProcessor.process(KeyboardEvent.SessionVisible)
        keyboardView?.applyKeyboardTheme(latestTheme, latestPreferences)
        clipboardManager.onInputViewStarted(
            inputSessionToken = currentInputSessionToken,
            isSensitiveField = editorConfig.isSensitive,
            preferences = latestPreferences,
            noPersonalizedLearning = editorConfig.noPersonalizedLearning,
        )
        mediaManager.onInputSessionUpdated(
            inputSessionToken = currentInputSessionToken,
            isSensitiveField = editorConfig.isSensitive,
            supportedContentMimeTypes = editorConfig.supportedContentMimeTypes,
            targetPackageName = info?.packageName,
            noPersonalizedLearning = editorConfig.noPersonalizedLearning,
        )
        voiceInputManager.refreshAfterPermissionReturn()
        voiceInputManager.onPermissionRevoked()
        keyboardView?.renderState(eventProcessor.state.value)
        keyboardView?.renderVoiceState(
            snapshot = voiceInputManager.snapshot.value,
            voiceTypingEnabled = latestPreferences.voiceTypingEnabled,
            sensitive = editorConfig.isSensitive,
        )
        keyboardView?.renderClipboardState(
            clipboardState = clipboardManager.state.value,
            sensitive = editorConfig.isSensitive,
        )
        keyboardView?.renderMediaState(
            mediaState = mediaManager.state.value,
            sensitive = editorConfig.isSensitive,
        )
        if (serviceCreateStartNs > 0L) {
            startupMetrics.recordFirstRender((System.nanoTime() - serviceCreateStartNs) / 1_000_000L)
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        swipeCandidateController.cancelPending()
        clipboardManager.onInputViewFinished()
        mediaManager.onInputViewFinished()
        voiceInputManager.cancel()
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
        swipeCandidateController.cancelPending()
        keyboardView?.cancelActiveTouches()
        keyboardView?.requestLayout()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (CachePolicy.shouldTrimMemoryCache(level)) {
            mediaManager.onTrimMemory(level)
        }
        if (CachePolicy.shouldTrimAllCaches(level)) {
            suggestionCache.clear()
            keyboardView?.releaseCachedResources()
        }
    }

    override fun onDestroy() {
        if (::swipeCandidateController.isInitialized) {
            swipeCandidateController.cancelPending()
        }
        clipboardManager.onServiceDestroyed()
        mediaManager.onServiceDestroyed()
        voiceInputManager.cancel()
        latestEditorInfo = null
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

    private fun recordPersonalizationEvent(
        event: KeyboardEvent,
        stateBefore: com.callisto.keys.keyboard.engine.state.KeyboardState,
    ) {
        when (event) {
            is KeyboardEvent.SuggestionSelected -> {
                val sug = event.suggestion
                emitPersonalizationSignal(
                    PersonalizationEvent.SuggestionAccepted(
                        candidateText = sug.text,
                        languageTag = sug.language,
                        isSwipe = sug.suggestionType == SuggestionType.SWIPE_CANDIDATE,
                    ),
                    stateBefore,
                )
                if (
                    sug.suggestionType == SuggestionType.PERSONAL_DICTIONARY &&
                    !stateBefore.editorConfiguration.isSensitive &&
                    !stateBefore.editorConfiguration.noPersonalizedLearning &&
                    latestPreferences.personalizationEnabled
                ) {
                    serviceScope.launch(dispatcherProvider.io) {
                        personalDictionaryRepository.recordUsage(sug.text, sug.language)
                    }
                }
            }

            is KeyboardEvent.CandidateSelected -> {
                emitPersonalizationSignal(
                    PersonalizationEvent.SuggestionAccepted(
                        candidateText = event.candidate.text,
                        languageTag = "si",
                        isSwipe = false,
                    ),
                    stateBefore,
                )
            }

            KeyboardEvent.DismissSuggestions -> {
                val top = stateBefore.composingState.smartSuggestions.firstOrNull()
                if (top != null && top.suggestionType != SuggestionType.EXACT_INPUT) {
                    emitPersonalizationSignal(
                        PersonalizationEvent.SuggestionRejected(
                            candidateText = top.text,
                            languageTag = top.language,
                        ),
                        stateBefore,
                    )
                }
            }

            is KeyboardEvent.KeyPress -> when (val action = event.action) {
                KeyAction.DeleteBackward -> {
                    val undo = stateBefore.composingState.lastAutocorrectUndo
                    if (undo != null) {
                        emitPersonalizationSignal(
                            PersonalizationEvent.AutocorrectReverted(
                                rejectedCorrection = undo.correctedWord,
                                languageTag = "en",
                            ),
                            stateBefore,
                        )
                    }
                }

                is KeyAction.SwitchMode -> {
                    emitPersonalizationSignal(
                        PersonalizationEvent.LayoutModeUsed(action.targetMode.name),
                        stateBefore,
                    )
                }

                is KeyAction.CommitPunctuation -> {
                    emitPersonalizationSignal(
                        PersonalizationEvent.SymbolUsed(action.text),
                        stateBefore,
                    )
                }

                else -> Unit
            }

            else -> Unit
        }
    }

    private fun emitPersonalizationSignal(
        event: PersonalizationEvent,
        state: com.callisto.keys.keyboard.engine.state.KeyboardState,
    ) {
        val editor = state.editorConfiguration
        if (editor.isSensitive || editor.noPersonalizedLearning || !latestPreferences.personalizationEnabled) {
            return
        }
        val prefsSnapshot = latestPreferences
        serviceScope.launch(dispatcherProvider.default) {
            personalizationEngine.processEvent(
                event = event,
                preferences = prefsSnapshot,
                isSensitiveField = editor.isSensitive,
                noPersonalizedLearning = editor.noPersonalizedLearning,
            )
        }
    }

    private fun handleClipboardSearchEvent(event: KeyboardEvent): Boolean {
        val clipState = clipboardManager.state.value
        if (!clipState.isPanelOpen || !clipState.isSearchActive) return false
        val currentQuery = clipState.searchQuery
        return when (event) {
            is KeyboardEvent.KeyPress -> when (val action = event.action) {
                is KeyAction.CommitText -> {
                    clipboardManager.updateSearchQuery(currentQuery + action.text)
                    true
                }
                is KeyAction.CommitPunctuation -> {
                    clipboardManager.updateSearchQuery(currentQuery + action.text)
                    true
                }
                KeyAction.InsertSpace -> {
                    clipboardManager.updateSearchQuery("$currentQuery ")
                    true
                }
                KeyAction.DeleteBackward -> {
                    if (currentQuery.isNotEmpty()) {
                        val trimEnd = currentQuery.offsetByCodePoints(currentQuery.length, -1)
                        clipboardManager.updateSearchQuery(currentQuery.substring(0, trimEnd))
                    }
                    true
                }
                KeyAction.InsertNewLine,
                KeyAction.PerformEditorAction,
                -> {
                    clipboardManager.toggleSearchMode()
                    true
                }
                else -> false
            }

            is KeyboardEvent.KeyRepeat -> {
                if (event.key.primaryAction == KeyAction.DeleteBackward) {
                    if (currentQuery.isNotEmpty()) {
                        val trimEnd = currentQuery.offsetByCodePoints(currentQuery.length, -1)
                        clipboardManager.updateSearchQuery(currentQuery.substring(0, trimEnd))
                    }
                    true
                } else {
                    false
                }
            }

            is KeyboardEvent.PopupOptionCommit -> {
                val chosen = eventProcessor.state.value.interactionState.popupOptions
                    .getOrNull(event.index)?.text
                if (!chosen.isNullOrEmpty()) {
                    clipboardManager.updateSearchQuery(currentQuery + chosen)
                }
                eventProcessor.process(KeyboardEvent.PopupDismiss)
                true
            }

            else -> false
        }
    }

    private fun handleMediaSearchEvent(event: KeyboardEvent): Boolean {
        val mediaState = mediaManager.state.value
        if (!mediaState.isPanelOpen || !mediaState.isSearchActive) return false
        val currentQuery = mediaState.searchQuery
        return when (event) {
            is KeyboardEvent.KeyPress -> when (val action = event.action) {
                is KeyAction.CommitText -> {
                    mediaManager.updateSearchQuery(currentQuery + action.text)
                    true
                }
                is KeyAction.CommitPunctuation -> {
                    mediaManager.updateSearchQuery(currentQuery + action.text)
                    true
                }
                KeyAction.InsertSpace -> {
                    mediaManager.updateSearchQuery("$currentQuery ")
                    true
                }
                KeyAction.DeleteBackward -> {
                    if (currentQuery.isNotEmpty()) {
                        val trimEnd = currentQuery.offsetByCodePoints(currentQuery.length, -1)
                        mediaManager.updateSearchQuery(currentQuery.substring(0, trimEnd))
                    }
                    true
                }
                KeyAction.InsertNewLine,
                KeyAction.PerformEditorAction,
                -> {
                    mediaManager.toggleSearchMode()
                    true
                }
                else -> false
            }

            is KeyboardEvent.KeyRepeat -> {
                if (event.key.primaryAction == KeyAction.DeleteBackward) {
                    if (currentQuery.isNotEmpty()) {
                        val trimEnd = currentQuery.offsetByCodePoints(currentQuery.length, -1)
                        mediaManager.updateSearchQuery(currentQuery.substring(0, trimEnd))
                    }
                    true
                } else {
                    false
                }
            }

            is KeyboardEvent.PopupOptionCommit -> {
                val chosen = eventProcessor.state.value.interactionState.popupOptions
                    .getOrNull(event.index)?.text
                if (!chosen.isNullOrEmpty()) {
                    mediaManager.updateSearchQuery(currentQuery + chosen)
                }
                eventProcessor.process(KeyboardEvent.PopupDismiss)
                true
            }

            else -> false
        }
    }

    private fun resolveEffectiveVoicePreferences(
        base: KeyboardPreferences = latestPreferences,
    ): KeyboardPreferences {
        val currentTypingLang = eventProcessor.state.value.languageMode
        val isSinhalaTyping = currentTypingLang == LanguageMode.SINHALA_DIRECT ||
            currentTypingLang == LanguageMode.SINHALA_PHONETIC
        return if (
            isSinhalaTyping &&
            (base.voiceLanguagePreference == VoiceLanguagePreference.DEVICE_DEFAULT ||
                base.voiceLanguagePreference == VoiceLanguagePreference.AUTO)
        ) {
            base.copy(voiceLanguagePreference = VoiceLanguagePreference.SINHALA)
        } else {
            base
        }
    }

    private fun handleVoiceMicAction(overridePreferences: KeyboardPreferences? = null) {
        val state = eventProcessor.state.value
        val effectivePrefs = overridePreferences ?: resolveEffectiveVoicePreferences()
        val voiceBlocked = state.editorConfiguration.isSensitive || state.editorConfiguration.noMicrophone
        val needsPermission = voiceInputManager.onMicrophoneClicked(
            preferences = effectivePrefs,
            isSensitiveField = voiceBlocked,
            inputSessionToken = currentInputSessionToken,
        )
        if (needsPermission) {
            launchVoicePermissionActivity()
        }
    }

    private fun handleVoicePermissionOrRetry() {
        when (voiceInputManager.getPermissionStatus()) {
            VoicePermissionStatus.GRANTED -> handleVoiceMicAction()
            VoicePermissionStatus.DENIED -> launchVoicePermissionActivity()
            VoicePermissionStatus.PERMANENTLY_DENIED -> {
                val appSettingsIntent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { startActivity(appSettingsIntent) }
            }
        }
    }

    private fun launchVoicePermissionActivity() {
        val intent = Intent(ACTION_REQUEST_VOICE_PERMISSION)
            .setPackage(packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent) }
            .onFailure { logger.warn(TAG, "Unable to launch VoicePermissionActivity", it) }
    }

    private companion object {
        const val ACTION_REQUEST_VOICE_PERMISSION = "com.callisto.keys.action.REQUEST_VOICE_PERMISSION"
    }
}
