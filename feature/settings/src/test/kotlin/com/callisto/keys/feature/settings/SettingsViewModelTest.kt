package com.callisto.keys.feature.settings

import com.callisto.keys.core.ai.cache.SuggestionCache
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.provider.DisabledAIProvider
import com.callisto.keys.core.ai.repository.DefaultSuggestionRepository
import com.callisto.keys.core.clipboard.datasource.ClipboardReadResult
import com.callisto.keys.core.clipboard.datasource.RawClipboardClip
import com.callisto.keys.core.clipboard.datasource.SystemClipboardDataSource
import com.callisto.keys.core.clipboard.history.ClipboardClock
import com.callisto.keys.core.clipboard.history.ClipboardHistoryManager
import com.callisto.keys.core.clipboard.manager.CallistoClipboardManager
import com.callisto.keys.core.clipboard.model.ClipboardItemType
import com.callisto.keys.core.clipboard.repository.InMemoryClipboardHistoryRepository
import com.callisto.keys.core.clipboard.repository.InMemoryTextSnippetRepository
import com.callisto.keys.core.clipboard.security.ClipboardSecurityManager
import com.callisto.keys.core.clipboard.validation.ClipboardValidator
import com.callisto.keys.core.common.NoOpCallistoLogger
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.media.cache.MediaCacheManager
import com.callisto.keys.core.media.common.MediaResult
import com.callisto.keys.core.media.gif.GifProvider
import com.callisto.keys.core.media.gif.GifProviderConfig
import com.callisto.keys.core.media.gif.HttpGifRemoteDataSource
import com.callisto.keys.core.media.gif.OriginalGifRenderer
import com.callisto.keys.core.media.manager.CallistoMediaManager
import com.callisto.keys.core.media.manager.MediaClock
import com.callisto.keys.core.media.model.GifPage
import com.callisto.keys.core.media.repository.InMemoryEmojiRepository
import com.callisto.keys.core.media.repository.InMemoryGifRepository
import com.callisto.keys.core.media.repository.InMemoryStickerRepository
import com.callisto.keys.core.media.sticker.OriginalStickerRenderer
import com.callisto.keys.core.testing.FakeBackgroundImageImporter
import com.callisto.keys.core.testing.FakeKeyboardPreferencesRepository
import com.callisto.keys.core.testing.FakeTimeProvider
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.core.voice.VoiceInputManager
import com.callisto.keys.core.voice.engine.VoiceInputEngine
import com.callisto.keys.core.voice.engine.VoiceSessionController
import com.callisto.keys.core.voice.engine.VoiceTextProcessor
import com.callisto.keys.core.voice.language.VoiceLanguageResolver
import com.callisto.keys.core.voice.model.VoiceProviderCapabilities
import com.callisto.keys.core.voice.model.VoiceSessionConfig
import com.callisto.keys.core.voice.permission.VoicePermissionManager
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import com.callisto.keys.core.voice.privacy.VoicePrivacyGuard
import com.callisto.keys.core.voice.provider.SpeechRecognitionCallback
import com.callisto.keys.core.voice.provider.SpeechRecognitionProvider
import com.callisto.keys.core.voice.repository.DefaultVoiceInputRepository
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.ClipboardViewDensity
import com.callisto.keys.domain.model.EmojiSkinTonePreference
import com.callisto.keys.domain.model.FontScalePreset
import com.callisto.keys.domain.model.GifProviderOption
import com.callisto.keys.domain.model.HapticStrength
import com.callisto.keys.domain.model.KeyShapePreset
import com.callisto.keys.domain.model.KeySizePreset
import com.callisto.keys.domain.model.KeySpacingPreset
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.model.SinhalaInputMethod
import com.callisto.keys.domain.model.SoundLevel
import com.callisto.keys.domain.model.VoiceLanguagePreference
import com.callisto.keys.domain.model.VoiceStopBehavior
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.ResetCustomizationToDefaultsUseCase
import com.callisto.keys.domain.usecase.SetAiAutocorrectionEnabledUseCase
import com.callisto.keys.domain.usecase.SetAiSuggestionsEnabledUseCase
import com.callisto.keys.domain.usecase.SetAllowRemoteAiProcessingUseCase
import com.callisto.keys.domain.usecase.SetAutocorrectionLevelUseCase
import com.callisto.keys.domain.usecase.SetDisableRemoteForSensitiveContextsUseCase
import com.callisto.keys.domain.usecase.SetGrammarAssistanceEnabledUseCase
import com.callisto.keys.domain.usecase.SetNextWordPredictionEnabledUseCase
import com.callisto.keys.domain.usecase.SetSentenceImprovementEnabledUseCase
import com.callisto.keys.domain.usecase.SetSuggestionCountUseCase
import com.callisto.keys.domain.usecase.SetVoiceAutoCapitalizationUseCase
import com.callisto.keys.domain.usecase.SetVoiceAutoInsertFinalUseCase
import com.callisto.keys.domain.usecase.SetVoiceAutoPunctuationUseCase
import com.callisto.keys.domain.usecase.SetVoiceLanguagePreferenceUseCase
import com.callisto.keys.domain.usecase.SetVoicePreferOfflineUseCase
import com.callisto.keys.domain.usecase.SetVoiceShowPartialResultsUseCase
import com.callisto.keys.domain.usecase.SetVoiceStopBehaviorUseCase
import com.callisto.keys.domain.usecase.SetVoiceTypingEnabledUseCase
import com.callisto.keys.domain.usecase.SetClipboardAutoCleanupDaysUseCase
import com.callisto.keys.domain.usecase.SetClipboardCapturePausedUseCase
import com.callisto.keys.domain.usecase.SetClipboardClearOnDisableUseCase
import com.callisto.keys.domain.usecase.SetClipboardExcludeSensitiveUseCase
import com.callisto.keys.domain.usecase.SetClipboardHistoryEnabledUseCase
import com.callisto.keys.domain.usecase.SetClipboardMaxHistoryItemsUseCase
import com.callisto.keys.domain.usecase.SetClipboardShowPinnedFirstUseCase
import com.callisto.keys.domain.usecase.SetClipboardShowTimestampsUseCase
import com.callisto.keys.domain.usecase.SetClipboardViewDensityUseCase
import com.callisto.keys.domain.usecase.SetDefaultEmojiSkinToneUseCase
import com.callisto.keys.domain.usecase.SetMediaDisabledStickerPackIdsUseCase
import com.callisto.keys.domain.usecase.SetMediaGifApiKeyUseCase
import com.callisto.keys.domain.usecase.SetMediaGifProviderUseCase
import com.callisto.keys.domain.usecase.SetMediaGifProxyBaseUrlUseCase
import com.callisto.keys.domain.usecase.SetMediaGifSearchEnabledUseCase
import com.callisto.keys.domain.usecase.SetMediaShowRecentEmojisUseCase
import com.callisto.keys.domain.usecase.UpdateCustomBackgroundImageUseCase
import com.callisto.keys.domain.usecase.UpdateCustomHeightDpUseCase
import com.callisto.keys.domain.usecase.UpdateDefaultLanguageModeUseCase
import com.callisto.keys.domain.usecase.UpdateDefaultLayoutUseCase
import com.callisto.keys.domain.usecase.UpdateDefaultSinhalaInputMethodUseCase
import com.callisto.keys.domain.usecase.UpdateFallingFlowersEnabledUseCase
import com.callisto.keys.domain.usecase.UpdateFallingHeartsEnabledUseCase
import com.callisto.keys.domain.usecase.UpdateFontScalePresetUseCase
import com.callisto.keys.domain.usecase.UpdateHapticFeedbackUseCase
import com.callisto.keys.domain.usecase.UpdateHapticStrengthUseCase
import com.callisto.keys.domain.usecase.UpdateKeyPressPreviewEnabledUseCase
import com.callisto.keys.domain.usecase.UpdateKeyShapePresetUseCase
import com.callisto.keys.domain.usecase.UpdateKeySizePresetUseCase
import com.callisto.keys.domain.usecase.UpdateKeySpacingPresetUseCase
import com.callisto.keys.domain.usecase.UpdateKeyboardHeightUseCase
import com.callisto.keys.domain.usecase.UpdateKeyboardWidthPercentUseCase
import com.callisto.keys.domain.usecase.UpdatePhoneticCommitTopSuggestionOnSpaceUseCase
import com.callisto.keys.domain.usecase.UpdateRememberLastLanguageUseCase
import com.callisto.keys.domain.usecase.UpdateRememberSelectedThemeUseCase
import com.callisto.keys.domain.usecase.UpdateSinhalaPhoneticEnabledUseCase
import com.callisto.keys.domain.usecase.UpdateSoundFeedbackUseCase
import com.callisto.keys.domain.usecase.UpdateSoundLevelUseCase
import com.callisto.keys.domain.usecase.UpdateSuggestionsEnabledUseCase
import com.callisto.keys.domain.usecase.UpdateThemeModeUseCase
import com.callisto.keys.keyboard.theme.manager.ThemeManager
import com.callisto.keys.keyboard.theme.repository.InMemoryThemeRepository
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `updates Phase 3 and Phase 4 customization preferences resets cleanly and reports failures`() = runTest {
        val prefsRepo = FakeKeyboardPreferencesRepository()
        val themeRepo = InMemoryThemeRepository()
        val themeManager = ThemeManager(themeRepo, FakeTimeProvider())
        val imageImporter = FakeBackgroundImageImporter()

        val suggestionRepo = DefaultSuggestionRepository(
            aiProvider = DisabledAIProvider(),
            cache = SuggestionCache(),
            privacyManager = AIPrivacyManager(),
        )
        val stubProvider = object : SpeechRecognitionProvider {
            override fun isAvailable(): Boolean = true
            override fun isOnDeviceAvailable(): Boolean = false
            override fun getSupportedLanguages(): Set<String> = setOf("en-US", "si-LK")
            override fun getCapabilities() = VoiceProviderCapabilities(true, false, setOf("en-US", "si-LK"), "Test")
            override fun refreshCapabilities(onUpdated: (VoiceProviderCapabilities) -> Unit) = onUpdated(getCapabilities())
            override fun startListening(sessionId: Long, config: VoiceSessionConfig, callback: SpeechRecognitionCallback) = Unit
            override fun stopListening(sessionId: Long) = Unit
            override fun cancel(sessionId: Long) = Unit
            override fun release() = Unit
        }
        val stubPerms = object : VoicePermissionManager {
            override fun checkStatus(): VoicePermissionStatus = VoicePermissionStatus.GRANTED
            override fun hasMicrophonePermission(): Boolean = true
            override fun recordPermissionResult(granted: Boolean, shouldShowRationale: Boolean) = Unit
            override fun resetDenialTracking() = Unit
        }
        val voiceResolver = VoiceLanguageResolver()
        val textProcessor = VoiceTextProcessor(SinhalaNormalizationService())
        val privacyGuard = VoicePrivacyGuard()
        val voiceManager = VoiceInputManager(
            engine = VoiceInputEngine(
                VoiceSessionController(stubProvider, voiceResolver, privacyGuard, textProcessor, NoOpCallistoLogger),
                stubPerms,
            ),
            repository = DefaultVoiceInputRepository(stubProvider, voiceResolver, stubPerms, prefsRepo),
            permissionManager = stubPerms,
            textProcessor = textProcessor,
            privacyGuard = privacyGuard,
        )
        val clipHistoryRepo = InMemoryClipboardHistoryRepository()
        val clipSecurity = ClipboardSecurityManager()
        val stubSysClip = object : SystemClipboardDataSource {
            override fun readPrimaryClip() = ClipboardReadResult.Available(RawClipboardClip("x", ClipboardItemType.PLAIN_TEXT))
            override fun writePlainText(label: String, text: String) = true
            override fun startObserving(onClipChanged: () -> Unit) = Unit
            override fun stopObserving() = Unit
        }
        val clipboardMgr = CallistoClipboardManager(
            systemClipboard = stubSysClip,
            historyRepository = clipHistoryRepo,
            snippetRepository = InMemoryTextSnippetRepository(),
            historyManager = ClipboardHistoryManager(clipHistoryRepo, ClipboardValidator(), clipSecurity, ClipboardClock { 1_000L }),
            securityManager = clipSecurity,
            dispatchers = mainDispatcherRule.dispatchers,
            logger = NoOpCallistoLogger,
        )
        val stickerRepo = InMemoryStickerRepository()
        val mediaCache = mockk<MediaCacheManager>(relaxed = true)
        val stickerRenderer = mockk<OriginalStickerRenderer>(relaxed = true)
        val fakeGifProvider = object : GifProvider {
            override val providerId: String = "fake"
            override val providerName: String = "Fake"
            override val attributionLabel: String = ""
            override fun isConfigured(config: GifProviderConfig): Boolean = false
            override suspend fun search(query: String, cursor: String?, limit: Int, config: GifProviderConfig) =
                MediaResult.Success(GifPage(emptyList()))
            override suspend fun trending(cursor: String?, limit: Int, config: GifProviderConfig) =
                MediaResult.Success(GifPage(emptyList()))
            override suspend fun suggestions(query: String, config: GifProviderConfig): List<String> = emptyList()
        }
        val mediaMgr = CallistoMediaManager(
            emojiRepository = InMemoryEmojiRepository(),
            gifRepository = InMemoryGifRepository(),
            stickerRepository = stickerRepo,
            gifProvider = fakeGifProvider,
            gifRemoteDataSource = mockk<HttpGifRemoteDataSource>(relaxed = true),
            originalGifRenderer = mockk<OriginalGifRenderer>(relaxed = true),
            stickerRenderer = stickerRenderer,
            cacheManager = mediaCache,
            clock = MediaClock { 1_000L },
            dispatchers = mainDispatcherRule.dispatchers,
            logger = NoOpCallistoLogger,
        )

        val viewModel = SettingsViewModel(
            observeKeyboardPreferences = ObserveKeyboardPreferencesUseCase(prefsRepo),
            themeManager = themeManager,
            backgroundImageImporter = imageImporter,
            updateSoundFeedback = UpdateSoundFeedbackUseCase(prefsRepo),
            updateHapticFeedback = UpdateHapticFeedbackUseCase(prefsRepo),
            updateKeyboardHeight = UpdateKeyboardHeightUseCase(prefsRepo),
            updateDefaultLayout = UpdateDefaultLayoutUseCase(prefsRepo),
            updateThemeMode = UpdateThemeModeUseCase(prefsRepo),
            updateDefaultLanguageMode = UpdateDefaultLanguageModeUseCase(prefsRepo),
            updateDefaultSinhalaInputMethod = UpdateDefaultSinhalaInputMethodUseCase(prefsRepo),
            updateSinhalaPhoneticEnabled = UpdateSinhalaPhoneticEnabledUseCase(prefsRepo),
            updateSuggestionsEnabled = UpdateSuggestionsEnabledUseCase(prefsRepo),
            updateRememberLastLanguage = UpdateRememberLastLanguageUseCase(prefsRepo),
            updatePhoneticCommitTopSuggestionOnSpace = UpdatePhoneticCommitTopSuggestionOnSpaceUseCase(prefsRepo),
            updateRememberSelectedTheme = UpdateRememberSelectedThemeUseCase(prefsRepo),
            updateCustomHeightDp = UpdateCustomHeightDpUseCase(prefsRepo),
            updateKeySizePreset = UpdateKeySizePresetUseCase(prefsRepo),
            updateKeySpacingPreset = UpdateKeySpacingPresetUseCase(prefsRepo),
            updateKeyboardWidthPercent = UpdateKeyboardWidthPercentUseCase(prefsRepo),
            updateKeyShapePreset = UpdateKeyShapePresetUseCase(prefsRepo),
            updateFontScalePreset = UpdateFontScalePresetUseCase(prefsRepo),
            updateKeyPressPreviewEnabled = UpdateKeyPressPreviewEnabledUseCase(prefsRepo),
            updateFallingFlowersEnabled = UpdateFallingFlowersEnabledUseCase(prefsRepo),
            updateFallingHeartsEnabled = UpdateFallingHeartsEnabledUseCase(prefsRepo),
            updateHapticStrength = UpdateHapticStrengthUseCase(prefsRepo),
            updateSoundLevel = UpdateSoundLevelUseCase(prefsRepo),
            updateCustomBackgroundImage = UpdateCustomBackgroundImageUseCase(prefsRepo),
            resetCustomizationToDefaults = ResetCustomizationToDefaultsUseCase(prefsRepo),
            setAiSuggestionsEnabled = SetAiSuggestionsEnabledUseCase(prefsRepo),
            setNextWordPredictionEnabled = SetNextWordPredictionEnabledUseCase(prefsRepo),
            setGrammarAssistanceEnabled = SetGrammarAssistanceEnabledUseCase(prefsRepo),
            setSentenceImprovementEnabled = SetSentenceImprovementEnabledUseCase(prefsRepo),
            setAiAutocorrectionEnabled = SetAiAutocorrectionEnabledUseCase(prefsRepo),
            setAutocorrectionLevel = SetAutocorrectionLevelUseCase(prefsRepo),
            setSuggestionCount = SetSuggestionCountUseCase(prefsRepo),
            setAllowRemoteAiProcessing = SetAllowRemoteAiProcessingUseCase(prefsRepo),
            setDisableRemoteForSensitiveContexts = SetDisableRemoteForSensitiveContextsUseCase(prefsRepo),
            setVoiceTypingEnabled = SetVoiceTypingEnabledUseCase(prefsRepo),
            setVoiceLanguagePreference = SetVoiceLanguagePreferenceUseCase(prefsRepo),
            setVoiceShowPartialResults = SetVoiceShowPartialResultsUseCase(prefsRepo),
            setVoiceAutoInsertFinal = SetVoiceAutoInsertFinalUseCase(prefsRepo),
            setVoiceStopBehavior = SetVoiceStopBehaviorUseCase(prefsRepo),
            setVoiceAutoCapitalization = SetVoiceAutoCapitalizationUseCase(prefsRepo),
            setVoiceAutoPunctuation = SetVoiceAutoPunctuationUseCase(prefsRepo),
            setVoicePreferOffline = SetVoicePreferOfflineUseCase(prefsRepo),
            setClipboardHistoryEnabled = SetClipboardHistoryEnabledUseCase(prefsRepo),
            setClipboardCapturePaused = SetClipboardCapturePausedUseCase(prefsRepo),
            setClipboardMaxHistoryItems = SetClipboardMaxHistoryItemsUseCase(prefsRepo),
            setClipboardAutoCleanupDays = SetClipboardAutoCleanupDaysUseCase(prefsRepo),
            setClipboardExcludeSensitive = SetClipboardExcludeSensitiveUseCase(prefsRepo),
            setClipboardClearOnDisable = SetClipboardClearOnDisableUseCase(prefsRepo),
            setClipboardViewDensity = SetClipboardViewDensityUseCase(prefsRepo),
            setClipboardShowTimestamps = SetClipboardShowTimestampsUseCase(prefsRepo),
            setClipboardShowPinnedFirst = SetClipboardShowPinnedFirstUseCase(prefsRepo),
            setDefaultEmojiSkinTone = SetDefaultEmojiSkinToneUseCase(prefsRepo),
            setMediaGifSearchEnabled = SetMediaGifSearchEnabledUseCase(prefsRepo),
            setMediaGifProvider = SetMediaGifProviderUseCase(prefsRepo),
            setMediaGifApiKey = SetMediaGifApiKeyUseCase(prefsRepo),
            setMediaGifProxyBaseUrl = SetMediaGifProxyBaseUrlUseCase(prefsRepo),
            setMediaShowRecentEmojis = SetMediaShowRecentEmojisUseCase(prefsRepo),
            setMediaDisabledStickerPackIds = SetMediaDisabledStickerPackIdsUseCase(prefsRepo),
            clipboardManager = clipboardMgr,
            mediaManager = mediaMgr,
            mediaCacheManager = mediaCache,
            stickerRepository = stickerRepo,
            stickerRenderer = stickerRenderer,
            suggestionRepository = suggestionRepo,
            voiceInputManager = voiceManager,
            voiceLanguageResolver = voiceResolver,
        )

        advanceUntilIdle()

        viewModel.onSoundLevelSelected(SoundLevel.HIGH)
        viewModel.onHapticStrengthSelected(HapticStrength.STRONG)
        viewModel.onCustomHeightChanged(270)
        viewModel.onKeySizeSelected(KeySizePreset.LARGE)
        viewModel.onKeySpacingSelected(KeySpacingPreset.WIDE)
        viewModel.onKeyboardWidthChanged(92)
        viewModel.onKeyShapeSelected(KeyShapePreset.SQUARED)
        viewModel.onFontScaleSelected(FontScalePreset.LARGE)
        viewModel.onKeyPressPreviewToggled(false)
        viewModel.onFallingFlowersToggled(false)
        viewModel.onFallingHeartsToggled(false)
        viewModel.onThemeSelected(KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST)
        viewModel.onDefaultLanguageSelected(LanguageMode.SINHALA_PHONETIC)
        viewModel.onDefaultSinhalaInputMethodSelected(SinhalaInputMethod.DIRECT)
        viewModel.onSinhalaPhoneticToggled(false)
        viewModel.onSuggestionsToggled(false)
        viewModel.onRememberLastLanguageToggled(false)
        viewModel.onPhoneticCommitTopSuggestionToggled(true)
        viewModel.onRememberSelectedThemeToggled(false)
        viewModel.onGlobalBackgroundImagePicked("content://picker/bg")
        viewModel.onAiSuggestionsToggled(false)
        viewModel.onNextWordPredictionToggled(false)
        viewModel.onGrammarAssistanceToggled(false)
        viewModel.onSentenceImprovementToggled(false)
        viewModel.onAiAutocorrectionToggled(true)
        viewModel.onAutocorrectionLevelSelected(AutocorrectionLevel.BALANCED)
        viewModel.onSuggestionCountChanged(5)
        viewModel.onAllowRemoteAiProcessingToggled(true)
        viewModel.onDisableRemoteForSensitiveContextsToggled(false)
        viewModel.onVoiceTypingToggled(false)
        viewModel.onVoiceLanguageSelected(VoiceLanguagePreference.SINHALA)
        viewModel.onVoicePartialResultsToggled(false)
        viewModel.onVoiceAutoInsertToggled(false)
        viewModel.onVoiceStopBehaviorSelected(VoiceStopBehavior.MANUAL_STOP)
        viewModel.onVoiceAutoCapitalizationToggled(false)
        viewModel.onVoiceAutoPunctuationToggled(false)
        viewModel.onVoicePreferOfflineToggled(true)
        viewModel.onClipboardHistoryToggled(false)
        viewModel.onClipboardCapturePausedToggled(true)
        viewModel.onClipboardMaxHistorySelected(150)
        viewModel.onClipboardAutoCleanupDaysSelected(30)
        viewModel.onClipboardExcludeSensitiveToggled(false)
        viewModel.onClipboardClearOnDisableToggled(true)
        viewModel.onClipboardViewDensitySelected(ClipboardViewDensity.COMPACT)
        viewModel.onClipboardShowTimestampsToggled(false)
        viewModel.onClipboardShowPinnedFirstToggled(false)
        viewModel.onDefaultEmojiSkinToneSelected(EmojiSkinTonePreference.LIGHT)
        viewModel.onMediaShowRecentEmojisToggled(false)
        viewModel.onMediaGifSearchToggled(false)
        viewModel.onMediaGifProviderSelected(GifProviderOption.CUSTOM_PROXY)
        viewModel.onMediaGifApiKeySaved("test-api-key")
        viewModel.onMediaGifProxyBaseUrlSaved("https://proxy.example.com")
        viewModel.onToggleStickerPackEnabled("callisto_lanka", false)
        advanceUntilIdle()

        val prefs = viewModel.uiState.value.preferences
        assertFalse(prefs.aiSuggestionsEnabled)
        assertFalse(prefs.nextWordPredictionEnabled)
        assertFalse(prefs.grammarAssistanceEnabled)
        assertFalse(prefs.sentenceImprovementEnabled)
        assertTrue(prefs.aiAutocorrectionEnabled)
        assertEquals(AutocorrectionLevel.BALANCED, prefs.autocorrectionLevel)
        assertEquals(5, prefs.suggestionCount)
        assertTrue(prefs.allowRemoteAiProcessing)
        assertFalse(prefs.disableRemoteForSensitiveContexts)
        assertFalse(prefs.voiceTypingEnabled)
        assertEquals(VoiceLanguagePreference.SINHALA, prefs.voiceLanguagePreference)
        assertFalse(prefs.voiceShowPartialResults)
        assertFalse(prefs.voiceAutoInsertFinal)
        assertEquals(VoiceStopBehavior.MANUAL_STOP, prefs.voiceStopBehavior)
        assertFalse(prefs.voiceAutoCapitalization)
        assertFalse(prefs.voiceAutoPunctuation)
        assertTrue(prefs.voicePreferOffline)
        assertFalse(prefs.clipboardHistoryEnabled)
        assertTrue(prefs.clipboardCapturePaused)
        assertEquals(150, prefs.clipboardMaxHistoryItems)
        assertEquals(30, prefs.clipboardAutoCleanupDays)
        assertFalse(prefs.clipboardExcludeSensitive)
        assertTrue(prefs.clipboardClearOnDisable)
        assertEquals(ClipboardViewDensity.COMPACT, prefs.clipboardViewDensity)
        assertFalse(prefs.clipboardShowTimestamps)
        assertFalse(prefs.clipboardShowPinnedFirst)
        assertEquals(EmojiSkinTonePreference.LIGHT, prefs.defaultEmojiSkinTone)
        assertFalse(prefs.mediaShowRecentEmojis)
        assertFalse(prefs.mediaGifSearchEnabled)
        assertEquals(GifProviderOption.CUSTOM_PROXY, prefs.mediaGifProvider)
        assertEquals("test-api-key", prefs.mediaGifApiKey)
        assertEquals("https://proxy.example.com", prefs.mediaGifProxyBaseUrl)
        assertEquals(setOf("callisto_lanka"), prefs.mediaDisabledStickerPackIds)
        viewModel.onClearClipboardHistory(includePinned = true)
        assertEquals("All clipboard history cleared", viewModel.uiState.value.statusMessage)
        viewModel.onClearRecentEmojis()
        assertEquals("Recent emojis cleared", viewModel.uiState.value.statusMessage)
        viewModel.onClearSuggestionCache()
        assertEquals("Suggestion cache cleared", viewModel.uiState.value.statusMessage)
        assertTrue(prefs.soundEnabled)
        assertEquals(SoundLevel.HIGH, prefs.soundLevel)
        assertEquals(HapticStrength.STRONG, prefs.hapticStrength)
        assertEquals(270, prefs.effectiveHeightDp)
        assertEquals(KeySizePreset.LARGE, prefs.keySizePreset)
        assertEquals(KeySpacingPreset.WIDE, prefs.keySpacingPreset)
        assertEquals(92, prefs.keyboardWidthPercent)
        assertEquals(KeyShapePreset.SQUARED, prefs.keyShapePreset)
        assertEquals(FontScalePreset.LARGE, prefs.fontScalePreset)
        assertFalse(prefs.keyPressPreviewEnabled)
        assertFalse(prefs.fallingFlowersEnabled)
        assertFalse(prefs.fallingHeartsEnabled)
        assertFalse(prefs.rememberSelectedTheme)
        assertNotNull(prefs.customBackgroundImagePath)
        assertNull(viewModel.uiState.value.errorMessage)

        viewModel.onRestoreAllDefaults()
        advanceUntilIdle()
        val resetPrefs = viewModel.uiState.value.preferences
        assertEquals(KeyboardHeightPreset.NORMAL, resetPrefs.heightPreset)
        assertTrue(resetPrefs.fallingFlowersEnabled)
        assertTrue(resetPrefs.fallingHeartsEnabled)
        assertNull(resetPrefs.customBackgroundImagePath)
        assertEquals(100, resetPrefs.keyboardWidthPercent)

        prefsRepo.failNextWrite = true
        viewModel.onSoundToggled(true)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessage)
        clipboardMgr.release()
        mediaMgr.release()
    }
}
