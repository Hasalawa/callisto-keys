package com.callisto.keys.data.repository

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.preferences.CallistoPreferencesDataSource
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.ClipboardViewDensity
import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.EmojiSkinTonePreference
import com.callisto.keys.domain.model.FontScalePreset
import com.callisto.keys.domain.model.GifProviderOption
import com.callisto.keys.domain.model.HapticStrength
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
import com.callisto.keys.domain.repository.KeyboardPreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

private const val TAG = "PreferencesRepo"

@Singleton
class KeyboardPreferencesRepositoryImpl @Inject constructor(
    private val dataSource: CallistoPreferencesDataSource,
    private val dispatchers: DispatcherProvider,
    private val logger: CallistoLogger,
) : KeyboardPreferencesRepository {

    override val preferences: Flow<KeyboardPreferences> = dataSource.preferences

    override suspend fun setSoundEnabled(enabled: Boolean): AppResult<Unit> = runSafe("sound") {
        dataSource.setSoundEnabled(enabled)
    }

    override suspend fun setHapticEnabled(enabled: Boolean): AppResult<Unit> = runSafe("haptic") {
        dataSource.setHapticEnabled(enabled)
    }

    override suspend fun setHeightPreset(preset: KeyboardHeightPreset): AppResult<Unit> =
        runSafe("height") {
            dataSource.setHeightPreset(preset)
        }

    override suspend fun setDefaultLayout(layout: DefaultKeyboardLayout): AppResult<Unit> =
        runSafe("default_layout") {
            dataSource.setDefaultLayout(layout)
        }

    override suspend fun setThemeMode(mode: KeyboardThemeMode): AppResult<Unit> = runSafe("theme") {
        dataSource.setThemeMode(mode)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean): AppResult<Unit> =
        runSafe("onboarding") {
            dataSource.setOnboardingCompleted(completed)
        }

    override suspend fun setDefaultLanguageMode(mode: LanguageMode): AppResult<Unit> =
        runSafe("default_language_mode") {
            dataSource.setDefaultLanguageMode(mode)
        }

    override suspend fun setDefaultSinhalaInputMethod(method: SinhalaInputMethod): AppResult<Unit> =
        runSafe("default_sinhala_input_method") {
            dataSource.setDefaultSinhalaInputMethod(method)
        }

    override suspend fun setSinhalaPhoneticEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("sinhala_phonetic_enabled") {
            dataSource.setSinhalaPhoneticEnabled(enabled)
        }

    override suspend fun setSuggestionsEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("suggestions_enabled") {
            dataSource.setSuggestionsEnabled(enabled)
        }

    override suspend fun setRememberLastLanguage(enabled: Boolean): AppResult<Unit> =
        runSafe("remember_last_language") {
            dataSource.setRememberLastLanguage(enabled)
        }

    override suspend fun setLastUsedLanguageMode(mode: LanguageMode): AppResult<Unit> =
        runSafe("last_used_language_mode") {
            dataSource.setLastUsedLanguageMode(mode)
        }

    override suspend fun setPhoneticCommitTopSuggestionOnSpace(enabled: Boolean): AppResult<Unit> =
        runSafe("phonetic_commit_top_suggestion_on_space") {
            dataSource.setPhoneticCommitTopSuggestionOnSpace(enabled)
        }

    override suspend fun setSelectedThemeId(themeId: String): AppResult<Unit> =
        runSafe("selected_theme_id") {
            dataSource.setSelectedThemeId(themeId)
        }

    override suspend fun setRememberSelectedTheme(enabled: Boolean): AppResult<Unit> =
        runSafe("remember_selected_theme") {
            dataSource.setRememberSelectedTheme(enabled)
        }

    override suspend fun setCustomHeightDp(heightDp: Int?): AppResult<Unit> =
        runSafe("custom_height_dp") {
            dataSource.setCustomHeightDp(heightDp)
        }

    override suspend fun setKeySizePreset(preset: KeySizePreset): AppResult<Unit> =
        runSafe("key_size_preset") {
            dataSource.setKeySizePreset(preset)
        }

    override suspend fun setKeySpacingPreset(preset: KeySpacingPreset): AppResult<Unit> =
        runSafe("key_spacing_preset") {
            dataSource.setKeySpacingPreset(preset)
        }

    override suspend fun setKeyboardWidthPercent(widthPercent: Int): AppResult<Unit> =
        runSafe("keyboard_width_percent") {
            dataSource.setKeyboardWidthPercent(widthPercent)
        }

    override suspend fun setKeyShapePreset(preset: KeyShapePreset): AppResult<Unit> =
        runSafe("key_shape_preset") {
            dataSource.setKeyShapePreset(preset)
        }

    override suspend fun setFontScalePreset(preset: FontScalePreset): AppResult<Unit> =
        runSafe("font_scale_preset") {
            dataSource.setFontScalePreset(preset)
        }

    override suspend fun setKeyPressPreviewEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("key_press_preview_enabled") {
            dataSource.setKeyPressPreviewEnabled(enabled)
        }

    override suspend fun setFallingFlowersEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("falling_flowers_enabled") {
            dataSource.setFallingFlowersEnabled(enabled)
        }

    override suspend fun setFallingHeartsEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("falling_hearts_enabled") {
            dataSource.setFallingHeartsEnabled(enabled)
        }

    override suspend fun setHapticStrength(strength: HapticStrength): AppResult<Unit> =
        runSafe("haptic_strength") {
            dataSource.setHapticStrength(strength)
        }

    override suspend fun setSoundLevel(level: SoundLevel): AppResult<Unit> =
        runSafe("sound_level") {
            dataSource.setSoundLevel(level)
        }

    override suspend fun setCustomBackgroundImage(path: String?, overlayAlpha: Float): AppResult<Unit> =
        runSafe("custom_background_image") {
            dataSource.setCustomBackgroundImage(path, overlayAlpha)
        }

    override suspend fun resetCustomizationToDefaults(): AppResult<Unit> =
        runSafe("reset_defaults") {
            dataSource.resetCustomizationToDefaults()
        }

    override suspend fun setAiSuggestionsEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("ai_suggestions_enabled") { dataSource.setAiSuggestionsEnabled(enabled) }

    override suspend fun setNextWordPredictionEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("next_word_prediction_enabled") { dataSource.setNextWordPredictionEnabled(enabled) }

    override suspend fun setGrammarAssistanceEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("grammar_assistance_enabled") { dataSource.setGrammarAssistanceEnabled(enabled) }

    override suspend fun setSentenceImprovementEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("sentence_improvement_enabled") { dataSource.setSentenceImprovementEnabled(enabled) }

    override suspend fun setAiAutocorrectionEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("ai_autocorrection_enabled") { dataSource.setAiAutocorrectionEnabled(enabled) }

    override suspend fun setAutocorrectionLevel(level: AutocorrectionLevel): AppResult<Unit> =
        runSafe("autocorrection_level") { dataSource.setAutocorrectionLevel(level) }

    override suspend fun setSuggestionCount(count: Int): AppResult<Unit> =
        runSafe("suggestion_count") { dataSource.setSuggestionCount(count) }

    override suspend fun setAllowRemoteAiProcessing(allowed: Boolean): AppResult<Unit> =
        runSafe("allow_remote_ai_processing") { dataSource.setAllowRemoteAiProcessing(allowed) }

    override suspend fun setDisableRemoteForSensitiveContexts(disabled: Boolean): AppResult<Unit> =
        runSafe("disable_remote_for_sensitive_contexts") {
            dataSource.setDisableRemoteForSensitiveContexts(disabled)
        }

    override suspend fun setVoiceTypingEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("voice_typing_enabled") { dataSource.setVoiceTypingEnabled(enabled) }

    override suspend fun setVoiceLanguagePreference(preference: VoiceLanguagePreference): AppResult<Unit> =
        runSafe("voice_language_preference") { dataSource.setVoiceLanguagePreference(preference) }

    override suspend fun setVoiceShowPartialResults(enabled: Boolean): AppResult<Unit> =
        runSafe("voice_show_partial_results") { dataSource.setVoiceShowPartialResults(enabled) }

    override suspend fun setVoiceAutoInsertFinal(enabled: Boolean): AppResult<Unit> =
        runSafe("voice_auto_insert_final") { dataSource.setVoiceAutoInsertFinal(enabled) }

    override suspend fun setVoiceStopBehavior(behavior: VoiceStopBehavior): AppResult<Unit> =
        runSafe("voice_stop_behavior") { dataSource.setVoiceStopBehavior(behavior) }

    override suspend fun setVoiceAutoCapitalization(enabled: Boolean): AppResult<Unit> =
        runSafe("voice_auto_capitalization") { dataSource.setVoiceAutoCapitalization(enabled) }

    override suspend fun setVoiceAutoPunctuation(enabled: Boolean): AppResult<Unit> =
        runSafe("voice_auto_punctuation") { dataSource.setVoiceAutoPunctuation(enabled) }

    override suspend fun setVoicePreferOffline(preferOffline: Boolean): AppResult<Unit> =
        runSafe("voice_prefer_offline") { dataSource.setVoicePreferOffline(preferOffline) }

    override suspend fun setClipboardHistoryEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("clipboard_history_enabled") { dataSource.setClipboardHistoryEnabled(enabled) }

    override suspend fun setClipboardCapturePaused(paused: Boolean): AppResult<Unit> =
        runSafe("clipboard_capture_paused") { dataSource.setClipboardCapturePaused(paused) }

    override suspend fun setClipboardMaxHistoryItems(maxItems: Int): AppResult<Unit> =
        runSafe("clipboard_max_history_items") { dataSource.setClipboardMaxHistoryItems(maxItems) }

    override suspend fun setClipboardAutoCleanupDays(days: Int): AppResult<Unit> =
        runSafe("clipboard_auto_cleanup_days") { dataSource.setClipboardAutoCleanupDays(days) }

    override suspend fun setClipboardExcludeSensitive(exclude: Boolean): AppResult<Unit> =
        runSafe("clipboard_exclude_sensitive") { dataSource.setClipboardExcludeSensitive(exclude) }

    override suspend fun setClipboardClearOnDisable(clearOnDisable: Boolean): AppResult<Unit> =
        runSafe("clipboard_clear_on_disable") { dataSource.setClipboardClearOnDisable(clearOnDisable) }

    override suspend fun setClipboardViewDensity(density: ClipboardViewDensity): AppResult<Unit> =
        runSafe("clipboard_view_density") { dataSource.setClipboardViewDensity(density) }

    override suspend fun setClipboardShowTimestamps(show: Boolean): AppResult<Unit> =
        runSafe("clipboard_show_timestamps") { dataSource.setClipboardShowTimestamps(show) }

    override suspend fun setClipboardShowPinnedFirst(showPinnedFirst: Boolean): AppResult<Unit> =
        runSafe("clipboard_show_pinned_first") { dataSource.setClipboardShowPinnedFirst(showPinnedFirst) }

    override suspend fun setDefaultEmojiSkinTone(skinTone: EmojiSkinTonePreference): AppResult<Unit> =
        runSafe("default_emoji_skin_tone") { dataSource.setDefaultEmojiSkinTone(skinTone) }

    override suspend fun setMediaGifSearchEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("media_gif_search_enabled") { dataSource.setMediaGifSearchEnabled(enabled) }

    override suspend fun setMediaGifProvider(provider: GifProviderOption): AppResult<Unit> =
        runSafe("media_gif_provider") { dataSource.setMediaGifProvider(provider) }

    override suspend fun setMediaGifApiKey(apiKey: String): AppResult<Unit> =
        runSafe("media_gif_api_key") { dataSource.setMediaGifApiKey(apiKey) }

    override suspend fun setMediaGifProxyBaseUrl(url: String): AppResult<Unit> =
        runSafe("media_gif_proxy_base_url") { dataSource.setMediaGifProxyBaseUrl(url) }

    override suspend fun setMediaShowRecentEmojis(show: Boolean): AppResult<Unit> =
        runSafe("media_show_recent_emojis") { dataSource.setMediaShowRecentEmojis(show) }

    override suspend fun setMediaDisabledStickerPackIds(packIds: Set<String>): AppResult<Unit> =
        runSafe("media_disabled_sticker_pack_ids") { dataSource.setMediaDisabledStickerPackIds(packIds) }

    override suspend fun setSwipeTypingEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("swipe_typing_enabled") { dataSource.setSwipeTypingEnabled(enabled) }

    override suspend fun setSwipeTrailEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("swipe_trail_enabled") { dataSource.setSwipeTrailEnabled(enabled) }

    override suspend fun setSwipeSensitivity(sensitivity: SwipeSensitivity): AppResult<Unit> =
        runSafe("swipe_sensitivity") { dataSource.setSwipeSensitivity(sensitivity) }

    override suspend fun setSwipeMinDistanceDp(distanceDp: Int): AppResult<Unit> =
        runSafe("swipe_min_distance_dp") { dataSource.setSwipeMinDistanceDp(distanceDp) }

    override suspend fun setSwipeSmoothingLevel(level: SwipeSmoothingLevel): AppResult<Unit> =
        runSafe("swipe_smoothing_level") { dataSource.setSwipeSmoothingLevel(level) }

    override suspend fun setSwipeCandidateCount(count: Int): AppResult<Unit> =
        runSafe("swipe_candidate_count") { dataSource.setSwipeCandidateCount(count) }

    override suspend fun setSwipeAutoInsertEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("swipe_auto_insert_enabled") { dataSource.setSwipeAutoInsertEnabled(enabled) }

    override suspend fun setSwipeEnglishEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("swipe_english_enabled") { dataSource.setSwipeEnglishEnabled(enabled) }

    override suspend fun setSwipeSinhalaExperimentalEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("swipe_sinhala_experimental_enabled") { dataSource.setSwipeSinhalaExperimentalEnabled(enabled) }

    override suspend fun setPersonalizationEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("personalization_enabled") { dataSource.setPersonalizationEnabled(enabled) }

    override suspend fun setPersonalizedSuggestionsEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("personalized_suggestions_enabled") { dataSource.setPersonalizedSuggestionsEnabled(enabled) }

    override suspend fun setLearnAcceptedSuggestions(enabled: Boolean): AppResult<Unit> =
        runSafe("learn_accepted_suggestions") { dataSource.setLearnAcceptedSuggestions(enabled) }

    override suspend fun setLearnFromCorrections(enabled: Boolean): AppResult<Unit> =
        runSafe("learn_from_corrections") { dataSource.setLearnFromCorrections(enabled) }

    override suspend fun setLanguagePreferenceAssistanceEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("language_preference_assistance_enabled") { dataSource.setLanguagePreferenceAssistanceEnabled(enabled) }

    override suspend fun setAdaptiveRecommendationsEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("adaptive_recommendations_enabled") { dataSource.setAdaptiveRecommendationsEnabled(enabled) }

    override suspend fun setPersonalizedEmojiOrderingEnabled(enabled: Boolean): AppResult<Unit> =
        runSafe("personalized_emoji_ordering_enabled") { dataSource.setPersonalizedEmojiOrderingEnabled(enabled) }

    override suspend fun setPreferredEmojiCategory(category: String): AppResult<Unit> =
        runSafe("preferred_emoji_category") { dataSource.setPreferredEmojiCategory(category) }

    private suspend inline fun runSafe(
        settingName: String,
        crossinline block: suspend () -> Unit,
    ): AppResult<Unit> = withContext(dispatchers.io) {
        try {
            block()
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            logger.error(TAG, "Failed updating preference: $settingName", t)
            AppResult.Failure("Unable to save $settingName preference", t)
        }
    }
}
