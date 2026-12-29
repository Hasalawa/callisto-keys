package com.callisto.keys.core.personalization

import com.callisto.keys.core.ai.repository.InMemoryPersonalDictionaryRepository
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.personalization.domain.engine.AdaptiveSettingsManager
import com.callisto.keys.core.personalization.domain.engine.PersonalizationEngine
import com.callisto.keys.core.personalization.domain.engine.PersonalizationEventProcessor
import com.callisto.keys.core.personalization.domain.engine.PersonalizationPolicy
import com.callisto.keys.core.personalization.domain.engine.SuggestionRankingPersonalizer
import com.callisto.keys.core.personalization.domain.model.PersonalizationResetScope
import com.callisto.keys.core.personalization.domain.model.RecommendationStatus
import com.callisto.keys.core.personalization.domain.model.RecommendationType
import com.callisto.keys.core.personalization.domain.model.ResettablePreference
import com.callisto.keys.core.personalization.domain.model.TypingBehaviorStats
import com.callisto.keys.core.personalization.domain.repository.InMemoryTypingBehaviorRepository
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.FontScalePreset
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
import com.callisto.keys.domain.model.ClipboardViewDensity
import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.EmojiSkinTonePreference
import com.callisto.keys.domain.model.GifProviderOption
import com.callisto.keys.domain.model.HapticStrength
import com.callisto.keys.domain.repository.KeyboardPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class SimplePrefsRepo : KeyboardPreferencesRepository {
    val flow = MutableStateFlow(KeyboardPreferences())
    override val preferences: Flow<KeyboardPreferences> = flow.asStateFlow()
    private fun set(f: (KeyboardPreferences) -> KeyboardPreferences): AppResult<Unit> { flow.update(f); return AppResult.Success(Unit) }
    override suspend fun setSoundEnabled(enabled: Boolean) = set { it.copy(soundEnabled = enabled) }
    override suspend fun setHapticEnabled(enabled: Boolean) = set { it.copy(hapticEnabled = enabled) }
    override suspend fun setHeightPreset(preset: KeyboardHeightPreset) = set { it.copy(heightPreset = preset) }
    override suspend fun setDefaultLayout(layout: DefaultKeyboardLayout) = set { it.copy(defaultLayout = layout) }
    override suspend fun setThemeMode(mode: KeyboardThemeMode) = set { it.copy(themeMode = mode) }
    override suspend fun setOnboardingCompleted(completed: Boolean) = set { it.copy(onboardingCompleted = completed) }
    override suspend fun setDefaultLanguageMode(mode: LanguageMode) = set { it.copy(defaultLanguageMode = mode) }
    override suspend fun setDefaultSinhalaInputMethod(method: SinhalaInputMethod) = set { it.copy(defaultSinhalaInputMethod = method) }
    override suspend fun setSinhalaPhoneticEnabled(enabled: Boolean) = set { it.copy(sinhalaPhoneticEnabled = enabled) }
    override suspend fun setSuggestionsEnabled(enabled: Boolean) = set { it.copy(suggestionsEnabled = enabled) }
    override suspend fun setRememberLastLanguage(enabled: Boolean) = set { it.copy(rememberLastLanguage = enabled) }
    override suspend fun setLastUsedLanguageMode(mode: LanguageMode) = set { it.copy(lastUsedLanguageMode = mode) }
    override suspend fun setPhoneticCommitTopSuggestionOnSpace(enabled: Boolean) = set { it.copy(phoneticCommitTopSuggestionOnSpace = enabled) }
    override suspend fun setSelectedThemeId(themeId: String) = set { it.copy(selectedThemeId = themeId) }
    override suspend fun setRememberSelectedTheme(enabled: Boolean) = set { it.copy(rememberSelectedTheme = enabled) }
    override suspend fun setCustomHeightDp(heightDp: Int?) = set { it.copy(customHeightDp = heightDp) }
    override suspend fun setKeySizePreset(preset: KeySizePreset) = set { it.copy(keySizePreset = preset) }
    override suspend fun setKeySpacingPreset(preset: KeySpacingPreset) = set { it.copy(keySpacingPreset = preset) }
    override suspend fun setKeyboardWidthPercent(widthPercent: Int) = set { it.copy(keyboardWidthPercent = widthPercent) }
    override suspend fun setKeyShapePreset(preset: KeyShapePreset) = set { it.copy(keyShapePreset = preset) }
    override suspend fun setFontScalePreset(preset: FontScalePreset) = set { it.copy(fontScalePreset = preset) }
    override suspend fun setKeyPressPreviewEnabled(enabled: Boolean) = set { it.copy(keyPressPreviewEnabled = enabled) }
    override suspend fun setFallingFlowersEnabled(enabled: Boolean) = set { it.copy(fallingFlowersEnabled = enabled) }
    override suspend fun setFallingHeartsEnabled(enabled: Boolean) = set { it.copy(fallingHeartsEnabled = enabled) }
    override suspend fun setHapticStrength(strength: HapticStrength) = set { it.copy(hapticStrength = strength) }
    override suspend fun setSoundLevel(level: SoundLevel) = set { it.copy(soundLevel = level) }
    override suspend fun setCustomBackgroundImage(path: String?, overlayAlpha: Float) = set { it.copy(customBackgroundImagePath = path, customBackgroundOverlayAlpha = overlayAlpha) }
    override suspend fun resetCustomizationToDefaults() = set { KeyboardPreferences(onboardingCompleted = it.onboardingCompleted) }
    override suspend fun setAiSuggestionsEnabled(enabled: Boolean) = set { it.copy(aiSuggestionsEnabled = enabled) }
    override suspend fun setNextWordPredictionEnabled(enabled: Boolean) = set { it.copy(nextWordPredictionEnabled = enabled) }
    override suspend fun setGrammarAssistanceEnabled(enabled: Boolean) = set { it.copy(grammarAssistanceEnabled = enabled) }
    override suspend fun setSentenceImprovementEnabled(enabled: Boolean) = set { it.copy(sentenceImprovementEnabled = enabled) }
    override suspend fun setAiAutocorrectionEnabled(enabled: Boolean) = set { it.copy(aiAutocorrectionEnabled = enabled) }
    override suspend fun setAutocorrectionLevel(level: AutocorrectionLevel) = set { it.copy(autocorrectionLevel = level) }
    override suspend fun setSuggestionCount(count: Int) = set { it.copy(suggestionCount = count) }
    override suspend fun setAllowRemoteAiProcessing(allowed: Boolean) = set { it.copy(allowRemoteAiProcessing = allowed) }
    override suspend fun setDisableRemoteForSensitiveContexts(disabled: Boolean) = set { it.copy(disableRemoteForSensitiveContexts = disabled) }
    override suspend fun setVoiceTypingEnabled(enabled: Boolean) = set { it.copy(voiceTypingEnabled = enabled) }
    override suspend fun setVoiceLanguagePreference(preference: VoiceLanguagePreference) = set { it.copy(voiceLanguagePreference = preference) }
    override suspend fun setVoiceShowPartialResults(enabled: Boolean) = set { it.copy(voiceShowPartialResults = enabled) }
    override suspend fun setVoiceAutoInsertFinal(enabled: Boolean) = set { it.copy(voiceAutoInsertFinal = enabled) }
    override suspend fun setVoiceStopBehavior(behavior: VoiceStopBehavior) = set { it.copy(voiceStopBehavior = behavior) }
    override suspend fun setVoiceAutoCapitalization(enabled: Boolean) = set { it.copy(voiceAutoCapitalization = enabled) }
    override suspend fun setVoiceAutoPunctuation(enabled: Boolean) = set { it.copy(voiceAutoPunctuation = enabled) }
    override suspend fun setVoicePreferOffline(preferOffline: Boolean) = set { it.copy(voicePreferOffline = preferOffline) }
    override suspend fun setClipboardHistoryEnabled(enabled: Boolean) = set { it.copy(clipboardHistoryEnabled = enabled) }
    override suspend fun setClipboardCapturePaused(paused: Boolean) = set { it.copy(clipboardCapturePaused = paused) }
    override suspend fun setClipboardMaxHistoryItems(maxItems: Int) = set { it.copy(clipboardMaxHistoryItems = maxItems) }
    override suspend fun setClipboardAutoCleanupDays(days: Int) = set { it.copy(clipboardAutoCleanupDays = days) }
    override suspend fun setClipboardExcludeSensitive(exclude: Boolean) = set { it.copy(clipboardExcludeSensitive = exclude) }
    override suspend fun setClipboardClearOnDisable(clearOnDisable: Boolean) = set { it.copy(clipboardClearOnDisable = clearOnDisable) }
    override suspend fun setClipboardViewDensity(density: ClipboardViewDensity) = set { it.copy(clipboardViewDensity = density) }
    override suspend fun setClipboardShowTimestamps(show: Boolean) = set { it.copy(clipboardShowTimestamps = show) }
    override suspend fun setClipboardShowPinnedFirst(showPinnedFirst: Boolean) = set { it.copy(clipboardShowPinnedFirst = showPinnedFirst) }
    override suspend fun setDefaultEmojiSkinTone(skinTone: EmojiSkinTonePreference) = set { it.copy(defaultEmojiSkinTone = skinTone) }
    override suspend fun setMediaGifSearchEnabled(enabled: Boolean) = set { it.copy(mediaGifSearchEnabled = enabled) }
    override suspend fun setMediaGifProvider(provider: GifProviderOption) = set { it.copy(mediaGifProvider = provider) }
    override suspend fun setMediaGifApiKey(apiKey: String) = set { it.copy(mediaGifApiKey = apiKey) }
    override suspend fun setMediaGifProxyBaseUrl(url: String) = set { it.copy(mediaGifProxyBaseUrl = url) }
    override suspend fun setMediaShowRecentEmojis(show: Boolean) = set { it.copy(mediaShowRecentEmojis = show) }
    override suspend fun setMediaDisabledStickerPackIds(packIds: Set<String>) = set { it.copy(mediaDisabledStickerPackIds = packIds) }
    override suspend fun setSwipeTypingEnabled(enabled: Boolean) = set { it.copy(swipeTypingEnabled = enabled) }
    override suspend fun setSwipeTrailEnabled(enabled: Boolean) = set { it.copy(swipeTrailEnabled = enabled) }
    override suspend fun setSwipeSensitivity(sensitivity: SwipeSensitivity) = set { it.copy(swipeSensitivity = sensitivity) }
    override suspend fun setSwipeMinDistanceDp(distanceDp: Int) = set { it.copy(swipeMinDistanceDp = distanceDp) }
    override suspend fun setSwipeSmoothingLevel(level: SwipeSmoothingLevel) = set { it.copy(swipeSmoothingLevel = level) }
    override suspend fun setSwipeCandidateCount(count: Int) = set { it.copy(swipeCandidateCount = count) }
    override suspend fun setSwipeAutoInsertEnabled(enabled: Boolean) = set { it.copy(swipeAutoInsertEnabled = enabled) }
    override suspend fun setSwipeEnglishEnabled(enabled: Boolean) = set { it.copy(swipeEnglishEnabled = enabled) }
    override suspend fun setSwipeSinhalaExperimentalEnabled(enabled: Boolean) = set { it.copy(swipeSinhalaExperimentalEnabled = enabled) }
    override suspend fun setPersonalizationEnabled(enabled: Boolean) = set { it.copy(personalizationEnabled = enabled) }
    override suspend fun setPersonalizedSuggestionsEnabled(enabled: Boolean) = set { it.copy(personalizedSuggestionsEnabled = enabled) }
    override suspend fun setLearnAcceptedSuggestions(enabled: Boolean) = set { it.copy(learnAcceptedSuggestions = enabled) }
    override suspend fun setLearnFromCorrections(enabled: Boolean) = set { it.copy(learnFromCorrections = enabled) }
    override suspend fun setLanguagePreferenceAssistanceEnabled(enabled: Boolean) = set { it.copy(languagePreferenceAssistanceEnabled = enabled) }
    override suspend fun setAdaptiveRecommendationsEnabled(enabled: Boolean) = set { it.copy(adaptiveRecommendationsEnabled = enabled) }
    override suspend fun setPersonalizedEmojiOrderingEnabled(enabled: Boolean) = set { it.copy(personalizedEmojiOrderingEnabled = enabled) }
    override suspend fun setPreferredEmojiCategory(category: String) = set { it.copy(preferredEmojiCategory = category) }
}

class AdaptiveAndEngineResetTest {

    @Test
    fun recommendationsRequireApprovalCanBeDismissedAndRevertCleanly() = runBlocking {
        val now = 1_700_000_000_000L
        val time = object : TimeProvider {
            override fun currentTimeMillis(): Long = now
            override fun elapsedRealtimeMillis(): Long = now
        }
        val prefsRepo = SimplePrefsRepo()
        val behaviorRepo = InMemoryTypingBehaviorRepository()
        val dictRepo = InMemoryPersonalDictionaryRepository()
        val norm = SinhalaNormalizationService()
        val manager = AdaptiveSettingsManager(time)
        val engine = PersonalizationEngine(
            eventProcessor = PersonalizationEventProcessor(behaviorRepo, PersonalizationPolicy(norm), time),
            rankingPersonalizer = SuggestionRankingPersonalizer(behaviorRepo, norm, time),
            adaptiveSettingsManager = manager,
            behaviorRepository = behaviorRepo,
            preferencesRepository = prefsRepo,
            personalDictionaryRepository = dictRepo,
            timeProvider = time,
        )

        repeat(9) {
            behaviorRepo.incrementCounter(TypingBehaviorStats.BUCKET_LANGUAGE, LanguageMode.SINHALA_PHONETIC.name, now)
        }
        val recs = manager.evaluateRecommendations(
            preferences = prefsRepo.flow.value,
            stats = behaviorRepo.getBehaviorStatsSnapshot(),
            storedRecords = emptyList(),
        )
        val langRec = recs.first { it.type == RecommendationType.DEFAULT_LANGUAGE }
        assertEquals(RecommendationStatus.PENDING, langRec.status)
        // Setting MUST NOT change silently before approval
        assertEquals(LanguageMode.ENGLISH, prefsRepo.flow.value.defaultLanguageMode)

        // Approving applies new value and records previousValue
        engine.approveRecommendation(langRec, prefsRepo.flow.value)
        assertEquals(LanguageMode.SINHALA_PHONETIC, prefsRepo.flow.value.defaultLanguageMode)

        // Reverting restores exact previous setting
        val approvedRec = manager.evaluateRecommendations(
            prefsRepo.flow.value,
            behaviorRepo.getBehaviorStatsSnapshot(),
            behaviorRepo.getRecommendationsSnapshot(),
        ).first { it.id == langRec.id }
        engine.revertRecommendation(approvedRec)
        assertEquals(LanguageMode.ENGLISH, prefsRepo.flow.value.defaultLanguageMode)

        // Dismissing suppresses re-nagging
        engine.dismissRecommendation(langRec)
        val afterDismiss = manager.evaluateRecommendations(
            prefsRepo.flow.value,
            behaviorRepo.getBehaviorStatsSnapshot(),
            behaviorRepo.getRecommendationsSnapshot(),
        )
        assertTrue(afterDismiss.none { it.id == langRec.id })
    }

    @Test
    fun granularResetClearsOnlySelectedScopeAndIndividualPreferenceResetWorks() = runBlocking {
        val time = FakeTimeProvider()
        val prefsRepo = SimplePrefsRepo()
        val behaviorRepo = InMemoryTypingBehaviorRepository()
        val dictRepo = InMemoryPersonalDictionaryRepository()
        val norm = SinhalaNormalizationService()
        val engine = PersonalizationEngine(
            eventProcessor = PersonalizationEventProcessor(behaviorRepo, PersonalizationPolicy(norm), time),
            rankingPersonalizer = SuggestionRankingPersonalizer(behaviorRepo, norm, time),
            adaptiveSettingsManager = AdaptiveSettingsManager(time),
            behaviorRepository = behaviorRepo,
            preferencesRepository = prefsRepo,
            personalDictionaryRepository = dictRepo,
            timeProvider = time,
        )

        dictRepo.addWord("CallistoCustom", "en")
        prefsRepo.setSelectedThemeId("obsidian")
        prefsRepo.setHeightPreset(KeyboardHeightPreset.TALL)
        behaviorRepo.recordFeedbackIncrement("hello", "en", acceptedDelta = 3, timestampMs = time.now)
        behaviorRepo.incrementCounter(TypingBehaviorStats.BUCKET_LANGUAGE, "ENGLISH", time.now)

        // Reset ranking only: dictionary, theme, and stats stay intact
        engine.reset(PersonalizationResetScope.RANKING_ONLY)
        assertTrue(behaviorRepo.getFeedbackSnapshot().isEmpty())
        assertEquals(1, dictRepo.getSnapshot().size)
        assertEquals("obsidian", prefsRepo.flow.value.selectedThemeId)
        assertEquals(1, behaviorRepo.getBehaviorStatsSnapshot().languageUsageCounts["ENGLISH"])

        // Reset individual keyboard height preference without resetting theme
        engine.resetPreference(ResettablePreference.KEYBOARD_HEIGHT)
        assertEquals(KeyboardHeightPreset.NORMAL, prefsRepo.flow.value.heightPreset)
        assertEquals("obsidian", prefsRepo.flow.value.selectedThemeId)

        // Reset all personalization keeps personal dictionary and theme intact
        engine.reset(PersonalizationResetScope.ALL_PERSONALIZATION)
        assertTrue(behaviorRepo.getBehaviorStatsSnapshot().languageUsageCounts.isEmpty())
        assertEquals(1, dictRepo.observeEntries().first().size)
        assertEquals("obsidian", prefsRepo.flow.value.selectedThemeId)
    }
}
