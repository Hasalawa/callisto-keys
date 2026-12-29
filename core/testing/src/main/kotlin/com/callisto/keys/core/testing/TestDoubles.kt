package com.callisto.keys.core.testing

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.ClipboardViewDensity
import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.EmojiSkinTonePreference
import com.callisto.keys.domain.model.FontScalePreset
import com.callisto.keys.domain.model.GifProviderOption
import com.callisto.keys.domain.model.HapticStrength
import com.callisto.keys.domain.model.ImeActivationState
import com.callisto.keys.domain.model.KeyShapePreset
import com.callisto.keys.domain.model.KeySizePreset
import com.callisto.keys.domain.model.KeySpacingPreset
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.model.SinhalaInputMethod
import com.callisto.keys.domain.model.SoundLevel
import com.callisto.keys.domain.model.SwipeSensitivity
import com.callisto.keys.domain.model.SwipeSmoothingLevel
import com.callisto.keys.domain.model.VoiceLanguagePreference
import com.callisto.keys.domain.model.VoiceStopBehavior
import com.callisto.keys.domain.repository.ImeStatusRepository
import com.callisto.keys.domain.repository.KeyboardPreferencesRepository
import com.callisto.keys.keyboard.theme.repository.BackgroundImageImporter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {

    val dispatchers: DispatcherProvider = object : DispatcherProvider {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

class FakeTimeProvider(
    private var nowMs: Long = 1_000L,
) : TimeProvider {
    override fun elapsedRealtimeMillis(): Long = nowMs

    fun advanceBy(millis: Long) {
        nowMs += millis
    }

    fun setNow(millis: Long) {
        nowMs = millis
    }
}

class FakeKeyboardPreferencesRepository(
    initial: KeyboardPreferences = KeyboardPreferences(),
) : KeyboardPreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<KeyboardPreferences> = state.asStateFlow()

    var failNextWrite: Boolean = false

    override suspend fun setSoundEnabled(enabled: Boolean): AppResult<Unit> =
        mutate {
            it.copy(
                soundEnabled = enabled,
                soundLevel = if (enabled && it.soundLevel == SoundLevel.OFF) {
                    SoundLevel.MEDIUM
                } else if (!enabled) {
                    SoundLevel.OFF
                } else {
                    it.soundLevel
                },
            )
        }

    override suspend fun setHapticEnabled(enabled: Boolean): AppResult<Unit> =
        mutate {
            it.copy(
                hapticEnabled = enabled,
                hapticStrength = if (enabled && it.hapticStrength == HapticStrength.OFF) {
                    HapticStrength.MEDIUM
                } else if (!enabled) {
                    HapticStrength.OFF
                } else {
                    it.hapticStrength
                },
            )
        }

    override suspend fun setHeightPreset(preset: KeyboardHeightPreset): AppResult<Unit> =
        mutate { it.copy(heightPreset = preset, customHeightDp = null) }

    override suspend fun setDefaultLayout(layout: DefaultKeyboardLayout): AppResult<Unit> =
        mutate { it.copy(defaultLayout = layout) }

    override suspend fun setThemeMode(mode: KeyboardThemeMode): AppResult<Unit> =
        mutate { it.copy(themeMode = mode) }

    override suspend fun setOnboardingCompleted(completed: Boolean): AppResult<Unit> =
        mutate { it.copy(onboardingCompleted = completed) }

    override suspend fun setDefaultLanguageMode(mode: LanguageMode): AppResult<Unit> =
        mutate { it.copy(defaultLanguageMode = mode) }

    override suspend fun setDefaultSinhalaInputMethod(method: SinhalaInputMethod): AppResult<Unit> =
        mutate { it.copy(defaultSinhalaInputMethod = method) }

    override suspend fun setSinhalaPhoneticEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(sinhalaPhoneticEnabled = enabled) }

    override suspend fun setSuggestionsEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(suggestionsEnabled = enabled) }

    override suspend fun setRememberLastLanguage(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(rememberLastLanguage = enabled) }

    override suspend fun setLastUsedLanguageMode(mode: LanguageMode): AppResult<Unit> =
        mutate { it.copy(lastUsedLanguageMode = mode) }

    override suspend fun setPhoneticCommitTopSuggestionOnSpace(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(phoneticCommitTopSuggestionOnSpace = enabled) }

    override suspend fun setSelectedThemeId(themeId: String): AppResult<Unit> =
        mutate { it.copy(selectedThemeId = themeId) }

    override suspend fun setRememberSelectedTheme(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(rememberSelectedTheme = enabled) }

    override suspend fun setCustomHeightDp(heightDp: Int?): AppResult<Unit> =
        mutate { it.copy(customHeightDp = heightDp?.coerceIn(180, 320)) }

    override suspend fun setKeySizePreset(preset: KeySizePreset): AppResult<Unit> =
        mutate { it.copy(keySizePreset = preset) }

    override suspend fun setKeySpacingPreset(preset: KeySpacingPreset): AppResult<Unit> =
        mutate { it.copy(keySpacingPreset = preset) }

    override suspend fun setKeyboardWidthPercent(widthPercent: Int): AppResult<Unit> =
        mutate { it.copy(keyboardWidthPercent = widthPercent.coerceIn(85, 100)) }

    override suspend fun setKeyShapePreset(preset: KeyShapePreset): AppResult<Unit> =
        mutate { it.copy(keyShapePreset = preset) }

    override suspend fun setFontScalePreset(preset: FontScalePreset): AppResult<Unit> =
        mutate { it.copy(fontScalePreset = preset) }

    override suspend fun setKeyPressPreviewEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(keyPressPreviewEnabled = enabled) }

    override suspend fun setFallingFlowersEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(fallingFlowersEnabled = enabled) }

    override suspend fun setFallingHeartsEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(fallingHeartsEnabled = enabled) }

    override suspend fun setHapticStrength(strength: HapticStrength): AppResult<Unit> =
        mutate { it.copy(hapticStrength = strength, hapticEnabled = strength != HapticStrength.OFF) }

    override suspend fun setSoundLevel(level: SoundLevel): AppResult<Unit> =
        mutate { it.copy(soundLevel = level, soundEnabled = level != SoundLevel.OFF) }

    override suspend fun setCustomBackgroundImage(path: String?, overlayAlpha: Float): AppResult<Unit> =
        mutate {
            it.copy(
                customBackgroundImagePath = path,
                customBackgroundOverlayAlpha = overlayAlpha.coerceIn(0.10f, 0.90f),
            )
        }

    override suspend fun resetCustomizationToDefaults(): AppResult<Unit> =
        mutate { prev -> KeyboardPreferences(onboardingCompleted = prev.onboardingCompleted) }

    override suspend fun setAiSuggestionsEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(aiSuggestionsEnabled = enabled) }

    override suspend fun setNextWordPredictionEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(nextWordPredictionEnabled = enabled) }

    override suspend fun setGrammarAssistanceEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(grammarAssistanceEnabled = enabled) }

    override suspend fun setSentenceImprovementEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(sentenceImprovementEnabled = enabled) }

    override suspend fun setAiAutocorrectionEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(aiAutocorrectionEnabled = enabled) }

    override suspend fun setAutocorrectionLevel(level: AutocorrectionLevel): AppResult<Unit> =
        mutate { it.copy(autocorrectionLevel = level) }

    override suspend fun setSuggestionCount(count: Int): AppResult<Unit> =
        mutate { it.copy(suggestionCount = count.coerceIn(1, 5)) }

    override suspend fun setAllowRemoteAiProcessing(allowed: Boolean): AppResult<Unit> =
        mutate { it.copy(allowRemoteAiProcessing = allowed) }

    override suspend fun setDisableRemoteForSensitiveContexts(disabled: Boolean): AppResult<Unit> =
        mutate { it.copy(disableRemoteForSensitiveContexts = disabled) }

    override suspend fun setVoiceTypingEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(voiceTypingEnabled = enabled) }

    override suspend fun setVoiceLanguagePreference(preference: VoiceLanguagePreference): AppResult<Unit> =
        mutate { it.copy(voiceLanguagePreference = preference) }

    override suspend fun setVoiceShowPartialResults(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(voiceShowPartialResults = enabled) }

    override suspend fun setVoiceAutoInsertFinal(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(voiceAutoInsertFinal = enabled) }

    override suspend fun setVoiceStopBehavior(behavior: VoiceStopBehavior): AppResult<Unit> =
        mutate { it.copy(voiceStopBehavior = behavior) }

    override suspend fun setVoiceAutoCapitalization(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(voiceAutoCapitalization = enabled) }

    override suspend fun setVoiceAutoPunctuation(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(voiceAutoPunctuation = enabled) }

    override suspend fun setVoicePreferOffline(preferOffline: Boolean): AppResult<Unit> =
        mutate { it.copy(voicePreferOffline = preferOffline) }

    override suspend fun setClipboardHistoryEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(clipboardHistoryEnabled = enabled) }

    override suspend fun setClipboardCapturePaused(paused: Boolean): AppResult<Unit> =
        mutate { it.copy(clipboardCapturePaused = paused) }

    override suspend fun setClipboardMaxHistoryItems(maxItems: Int): AppResult<Unit> =
        mutate { it.copy(clipboardMaxHistoryItems = maxItems.coerceIn(20, 200)) }

    override suspend fun setClipboardAutoCleanupDays(days: Int): AppResult<Unit> =
        mutate { it.copy(clipboardAutoCleanupDays = days.coerceIn(0, 365)) }

    override suspend fun setClipboardExcludeSensitive(exclude: Boolean): AppResult<Unit> =
        mutate { it.copy(clipboardExcludeSensitive = exclude) }

    override suspend fun setClipboardClearOnDisable(clearOnDisable: Boolean): AppResult<Unit> =
        mutate { it.copy(clipboardClearOnDisable = clearOnDisable) }

    override suspend fun setClipboardViewDensity(density: ClipboardViewDensity): AppResult<Unit> =
        mutate { it.copy(clipboardViewDensity = density) }

    override suspend fun setClipboardShowTimestamps(show: Boolean): AppResult<Unit> =
        mutate { it.copy(clipboardShowTimestamps = show) }

    override suspend fun setClipboardShowPinnedFirst(showPinnedFirst: Boolean): AppResult<Unit> =
        mutate { it.copy(clipboardShowPinnedFirst = showPinnedFirst) }

    override suspend fun setDefaultEmojiSkinTone(skinTone: EmojiSkinTonePreference): AppResult<Unit> =
        mutate { it.copy(defaultEmojiSkinTone = skinTone) }

    override suspend fun setMediaGifSearchEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(mediaGifSearchEnabled = enabled) }

    override suspend fun setMediaGifProvider(provider: GifProviderOption): AppResult<Unit> =
        mutate { it.copy(mediaGifProvider = provider) }

    override suspend fun setMediaGifApiKey(apiKey: String): AppResult<Unit> =
        mutate { it.copy(mediaGifApiKey = apiKey.trim()) }

    override suspend fun setMediaGifProxyBaseUrl(url: String): AppResult<Unit> =
        mutate { it.copy(mediaGifProxyBaseUrl = url.trim()) }

    override suspend fun setMediaShowRecentEmojis(show: Boolean): AppResult<Unit> =
        mutate { it.copy(mediaShowRecentEmojis = show) }

    override suspend fun setMediaDisabledStickerPackIds(packIds: Set<String>): AppResult<Unit> =
        mutate { it.copy(mediaDisabledStickerPackIds = packIds) }

    override suspend fun setSwipeTypingEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(swipeTypingEnabled = enabled) }

    override suspend fun setSwipeTrailEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(swipeTrailEnabled = enabled) }

    override suspend fun setSwipeSensitivity(sensitivity: SwipeSensitivity): AppResult<Unit> =
        mutate { it.copy(swipeSensitivity = sensitivity) }

    override suspend fun setSwipeMinDistanceDp(distanceDp: Int): AppResult<Unit> =
        mutate { it.copy(swipeMinDistanceDp = distanceDp.coerceIn(20, 64)) }

    override suspend fun setSwipeSmoothingLevel(level: SwipeSmoothingLevel): AppResult<Unit> =
        mutate { it.copy(swipeSmoothingLevel = level) }

    override suspend fun setSwipeCandidateCount(count: Int): AppResult<Unit> =
        mutate { it.copy(swipeCandidateCount = count.coerceIn(1, 5)) }

    override suspend fun setSwipeAutoInsertEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(swipeAutoInsertEnabled = enabled) }

    override suspend fun setSwipeEnglishEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(swipeEnglishEnabled = enabled) }

    override suspend fun setSwipeSinhalaExperimentalEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(swipeSinhalaExperimentalEnabled = enabled) }

    override suspend fun setPersonalizationEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(personalizationEnabled = enabled) }

    override suspend fun setPersonalizedSuggestionsEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(personalizedSuggestionsEnabled = enabled) }

    override suspend fun setLearnAcceptedSuggestions(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(learnAcceptedSuggestions = enabled) }

    override suspend fun setLearnFromCorrections(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(learnFromCorrections = enabled) }

    override suspend fun setLanguagePreferenceAssistanceEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(languagePreferenceAssistanceEnabled = enabled) }

    override suspend fun setAdaptiveRecommendationsEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(adaptiveRecommendationsEnabled = enabled) }

    override suspend fun setPersonalizedEmojiOrderingEnabled(enabled: Boolean): AppResult<Unit> =
        mutate { it.copy(personalizedEmojiOrderingEnabled = enabled) }

    override suspend fun setPreferredEmojiCategory(category: String): AppResult<Unit> =
        mutate { it.copy(preferredEmojiCategory = category.ifBlank { "SMILEYS_EMOTION" }) }

    private fun mutate(transform: (KeyboardPreferences) -> KeyboardPreferences): AppResult<Unit> {
        if (failNextWrite) {
            failNextWrite = false
            return AppResult.Failure("Simulated write failure")
        }
        state.update(transform)
        return AppResult.Success(Unit)
    }
}

class FakeImeStatusRepository(
    initial: ImeActivationState = ImeActivationState(isEnabled = false, isSelected = false),
) : ImeStatusRepository {
    private val state = MutableStateFlow(initial)

    override fun getActivationState(): ImeActivationState = state.value

    override fun observeActivationState(): Flow<ImeActivationState> = state.asStateFlow()

    fun setState(enabled: Boolean, selected: Boolean) {
        state.value = ImeActivationState(isEnabled = enabled, isSelected = selected)
    }
}

class FakeBackgroundImageImporter : BackgroundImageImporter {
    var failNextImport: Boolean = false
    val deletedPaths = mutableListOf<String?>()

    override suspend fun importFromUri(uriString: String): AppResult<String> {
        if (failNextImport) {
            failNextImport = false
            return AppResult.Failure("Simulated image import failure")
        }
        return AppResult.Success("/data/user/0/com.callisto.keys/files/backgrounds/mock_bg.jpg")
    }

    override suspend fun deleteImportedImage(path: String?): AppResult<Unit> {
        deletedPaths.add(path)
        return AppResult.Success(Unit)
    }
}
