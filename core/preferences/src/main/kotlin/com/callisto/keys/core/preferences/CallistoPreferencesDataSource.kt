package com.callisto.keys.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.security.SecureConfigurationValidator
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
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val DATASTORE_FILE_NAME = "callisto_keys_preferences.preferences_pb"
private const val TAG = "CallistoPreferences"

object CallistoPreferenceKeys {
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
    val HEIGHT_PRESET = stringPreferencesKey("height_preset")
    val DEFAULT_LAYOUT = stringPreferencesKey("default_layout")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val DEFAULT_LANGUAGE_MODE = stringPreferencesKey("default_language_mode")
    val DEFAULT_SINHALA_INPUT_METHOD = stringPreferencesKey("default_sinhala_input_method")
    val SINHALA_PHONETIC_ENABLED = booleanPreferencesKey("sinhala_phonetic_enabled")
    val SUGGESTIONS_ENABLED = booleanPreferencesKey("suggestions_enabled")
    val REMEMBER_LAST_LANGUAGE = booleanPreferencesKey("remember_last_language")
    val LAST_USED_LANGUAGE_MODE = stringPreferencesKey("last_used_language_mode")
    val PHONETIC_COMMIT_TOP_SUGGESTION_ON_SPACE = booleanPreferencesKey("phonetic_commit_top_suggestion_on_space")
    val SELECTED_THEME_ID = stringPreferencesKey("selected_theme_id")
    val REMEMBER_SELECTED_THEME = booleanPreferencesKey("remember_selected_theme")
    val CUSTOM_HEIGHT_DP = intPreferencesKey("custom_height_dp")
    val KEY_SIZE_PRESET = stringPreferencesKey("key_size_preset")
    val KEY_SPACING_PRESET = stringPreferencesKey("key_spacing_preset")
    val KEYBOARD_WIDTH_PERCENT = intPreferencesKey("keyboard_width_percent")
    val KEY_SHAPE_PRESET = stringPreferencesKey("key_shape_preset")
    val FONT_SCALE_PRESET = stringPreferencesKey("font_scale_preset")
    val KEY_PRESS_PREVIEW_ENABLED = booleanPreferencesKey("key_press_preview_enabled")
    val FALLING_FLOWERS_ENABLED = booleanPreferencesKey("falling_flowers_enabled")
    val FALLING_HEARTS_ENABLED = booleanPreferencesKey("falling_hearts_enabled")
    val HAPTIC_STRENGTH = stringPreferencesKey("haptic_strength")
    val SOUND_LEVEL = stringPreferencesKey("sound_level")
    val CUSTOM_BACKGROUND_IMAGE_PATH = stringPreferencesKey("custom_background_image_path")
    val CUSTOM_BACKGROUND_OVERLAY_ALPHA = floatPreferencesKey("custom_background_overlay_alpha")
    val AI_SUGGESTIONS_ENABLED = booleanPreferencesKey("ai_suggestions_enabled")
    val NEXT_WORD_PREDICTION_ENABLED = booleanPreferencesKey("next_word_prediction_enabled")
    val GRAMMAR_ASSISTANCE_ENABLED = booleanPreferencesKey("grammar_assistance_enabled")
    val SENTENCE_IMPROVEMENT_ENABLED = booleanPreferencesKey("sentence_improvement_enabled")
    val AI_AUTOCORRECTION_ENABLED = booleanPreferencesKey("ai_autocorrection_enabled")
    val AUTOCORRECTION_LEVEL = stringPreferencesKey("autocorrection_level")
    val SUGGESTION_COUNT = intPreferencesKey("suggestion_count")
    val ALLOW_REMOTE_AI_PROCESSING = booleanPreferencesKey("allow_remote_ai_processing")
    val DISABLE_REMOTE_FOR_SENSITIVE_CONTEXTS = booleanPreferencesKey("disable_remote_for_sensitive_contexts")
    val VOICE_TYPING_ENABLED = booleanPreferencesKey("voice_typing_enabled")
    val VOICE_LANGUAGE_PREFERENCE = stringPreferencesKey("voice_language_preference")
    val VOICE_SHOW_PARTIAL_RESULTS = booleanPreferencesKey("voice_show_partial_results")
    val VOICE_AUTO_INSERT_FINAL = booleanPreferencesKey("voice_auto_insert_final")
    val VOICE_STOP_BEHAVIOR = stringPreferencesKey("voice_stop_behavior")
    val VOICE_AUTO_CAPITALIZATION = booleanPreferencesKey("voice_auto_capitalization")
    val VOICE_AUTO_PUNCTUATION = booleanPreferencesKey("voice_auto_punctuation")
    val VOICE_PREFER_OFFLINE = booleanPreferencesKey("voice_prefer_offline")
    val CLIPBOARD_HISTORY_ENABLED = booleanPreferencesKey("clipboard_history_enabled")
    val CLIPBOARD_CAPTURE_PAUSED = booleanPreferencesKey("clipboard_capture_paused")
    val CLIPBOARD_MAX_HISTORY_ITEMS = intPreferencesKey("clipboard_max_history_items")
    val CLIPBOARD_AUTO_CLEANUP_DAYS = intPreferencesKey("clipboard_auto_cleanup_days")
    val CLIPBOARD_EXCLUDE_SENSITIVE = booleanPreferencesKey("clipboard_exclude_sensitive")
    val CLIPBOARD_CLEAR_ON_DISABLE = booleanPreferencesKey("clipboard_clear_on_disable")
    val CLIPBOARD_VIEW_DENSITY = stringPreferencesKey("clipboard_view_density")
    val CLIPBOARD_SHOW_TIMESTAMPS = booleanPreferencesKey("clipboard_show_timestamps")
    val CLIPBOARD_SHOW_PINNED_FIRST = booleanPreferencesKey("clipboard_show_pinned_first")
    val DEFAULT_EMOJI_SKIN_TONE = stringPreferencesKey("default_emoji_skin_tone")
    val MEDIA_GIF_SEARCH_ENABLED = booleanPreferencesKey("media_gif_search_enabled")
    val MEDIA_GIF_PROVIDER = stringPreferencesKey("media_gif_provider")
    val MEDIA_GIF_API_KEY = stringPreferencesKey("media_gif_api_key")
    val MEDIA_GIF_PROXY_BASE_URL = stringPreferencesKey("media_gif_proxy_base_url")
    val MEDIA_SHOW_RECENT_EMOJIS = booleanPreferencesKey("media_show_recent_emojis")
    val MEDIA_DISABLED_STICKER_PACK_IDS = stringSetPreferencesKey("media_disabled_sticker_pack_ids")
    val SWIPE_TYPING_ENABLED = booleanPreferencesKey("swipe_typing_enabled")
    val SWIPE_TRAIL_ENABLED = booleanPreferencesKey("swipe_trail_enabled")
    val SWIPE_SENSITIVITY = stringPreferencesKey("swipe_sensitivity")
    val SWIPE_MIN_DISTANCE_DP = intPreferencesKey("swipe_min_distance_dp")
    val SWIPE_SMOOTHING_LEVEL = stringPreferencesKey("swipe_smoothing_level")
    val SWIPE_CANDIDATE_COUNT = intPreferencesKey("swipe_candidate_count")
    val SWIPE_AUTO_INSERT_ENABLED = booleanPreferencesKey("swipe_auto_insert_enabled")
    val SWIPE_ENGLISH_ENABLED = booleanPreferencesKey("swipe_english_enabled")
    val SWIPE_SINHALA_EXPERIMENTAL_ENABLED = booleanPreferencesKey("swipe_sinhala_experimental_enabled")
    val PERSONALIZATION_ENABLED = booleanPreferencesKey("personalization_enabled")
    val PERSONALIZED_SUGGESTIONS_ENABLED = booleanPreferencesKey("personalized_suggestions_enabled")
    val LEARN_ACCEPTED_SUGGESTIONS = booleanPreferencesKey("learn_accepted_suggestions")
    val LEARN_FROM_CORRECTIONS = booleanPreferencesKey("learn_from_corrections")
    val LANGUAGE_PREFERENCE_ASSISTANCE_ENABLED = booleanPreferencesKey("language_preference_assistance_enabled")
    val ADAPTIVE_RECOMMENDATIONS_ENABLED = booleanPreferencesKey("adaptive_recommendations_enabled")
    val PERSONALIZED_EMOJI_ORDERING_ENABLED = booleanPreferencesKey("personalized_emoji_ordering_enabled")
    val PREFERRED_EMOJI_CATEGORY = stringPreferencesKey("preferred_emoji_category")
}

/**
 * Local-only DataStore wrapper for Callisto Keys settings.
 * Never stores typed content, input history, or clipboard values.
 */
@Singleton
class CallistoPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val logger: CallistoLogger,
    private val secretCipher: SecretStringCipher,
) {
    constructor(
        dataStore: DataStore<Preferences>,
        logger: CallistoLogger,
    ) : this(
        dataStore = dataStore,
        logger = logger,
        secretCipher = NoOpSecretStringCipher,
    )
    val preferences: Flow<KeyboardPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                logger.warn(TAG, "Preferences read error; emitting defaults", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val soundEnabled = prefs[CallistoPreferenceKeys.SOUND_ENABLED] ?: false
            val hapticEnabled = prefs[CallistoPreferenceKeys.HAPTIC_ENABLED] ?: true
            val resolvedHapticStrength = prefs[CallistoPreferenceKeys.HAPTIC_STRENGTH]?.let(HapticStrength::fromName)
                ?: if (hapticEnabled) HapticStrength.MEDIUM else HapticStrength.OFF
            val resolvedSoundLevel = prefs[CallistoPreferenceKeys.SOUND_LEVEL]?.let(SoundLevel::fromName)
                ?: if (soundEnabled) SoundLevel.MEDIUM else SoundLevel.OFF
            val legacyThemeMode = KeyboardThemeMode.fromName(prefs[CallistoPreferenceKeys.THEME_MODE])
            val resolvedThemeId = prefs[CallistoPreferenceKeys.SELECTED_THEME_ID]
                ?: if (legacyThemeMode == KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST) {
                    "obsidian"
                } else {
                    "callisto_midnight"
                }

            KeyboardPreferences(
                soundEnabled = soundEnabled,
                hapticEnabled = hapticEnabled,
                heightPreset = KeyboardHeightPreset.fromName(prefs[CallistoPreferenceKeys.HEIGHT_PRESET]),
                defaultLayout = DefaultKeyboardLayout.fromName(prefs[CallistoPreferenceKeys.DEFAULT_LAYOUT]),
                themeMode = legacyThemeMode,
                onboardingCompleted = prefs[CallistoPreferenceKeys.ONBOARDING_COMPLETED] ?: false,
                defaultLanguageMode = LanguageMode.fromName(prefs[CallistoPreferenceKeys.DEFAULT_LANGUAGE_MODE]),
                defaultSinhalaInputMethod = SinhalaInputMethod.fromName(
                    prefs[CallistoPreferenceKeys.DEFAULT_SINHALA_INPUT_METHOD],
                ),
                sinhalaPhoneticEnabled = prefs[CallistoPreferenceKeys.SINHALA_PHONETIC_ENABLED] ?: true,
                suggestionsEnabled = prefs[CallistoPreferenceKeys.SUGGESTIONS_ENABLED] ?: true,
                rememberLastLanguage = prefs[CallistoPreferenceKeys.REMEMBER_LAST_LANGUAGE] ?: true,
                lastUsedLanguageMode = LanguageMode.fromName(
                    prefs[CallistoPreferenceKeys.LAST_USED_LANGUAGE_MODE],
                ),
                phoneticCommitTopSuggestionOnSpace =
                    prefs[CallistoPreferenceKeys.PHONETIC_COMMIT_TOP_SUGGESTION_ON_SPACE] ?: false,
                selectedThemeId = resolvedThemeId,
                rememberSelectedTheme = prefs[CallistoPreferenceKeys.REMEMBER_SELECTED_THEME] ?: true,
                customHeightDp = prefs[CallistoPreferenceKeys.CUSTOM_HEIGHT_DP]?.coerceIn(180, 320),
                keySizePreset = KeySizePreset.fromName(prefs[CallistoPreferenceKeys.KEY_SIZE_PRESET]),
                keySpacingPreset = KeySpacingPreset.fromName(prefs[CallistoPreferenceKeys.KEY_SPACING_PRESET]),
                keyboardWidthPercent = (prefs[CallistoPreferenceKeys.KEYBOARD_WIDTH_PERCENT] ?: 100).coerceIn(85, 100),
                keyShapePreset = KeyShapePreset.fromName(prefs[CallistoPreferenceKeys.KEY_SHAPE_PRESET]),
                fontScalePreset = FontScalePreset.fromName(prefs[CallistoPreferenceKeys.FONT_SCALE_PRESET]),
                keyPressPreviewEnabled = prefs[CallistoPreferenceKeys.KEY_PRESS_PREVIEW_ENABLED] ?: true,
                fallingFlowersEnabled = prefs[CallistoPreferenceKeys.FALLING_FLOWERS_ENABLED] ?: true,
                fallingHeartsEnabled = prefs[CallistoPreferenceKeys.FALLING_HEARTS_ENABLED] ?: true,
                hapticStrength = resolvedHapticStrength,
                soundLevel = resolvedSoundLevel,
                customBackgroundImagePath = prefs[CallistoPreferenceKeys.CUSTOM_BACKGROUND_IMAGE_PATH],
                customBackgroundOverlayAlpha = (prefs[CallistoPreferenceKeys.CUSTOM_BACKGROUND_OVERLAY_ALPHA] ?: 0.55f)
                    .coerceIn(0.10f, 0.90f),
                aiSuggestionsEnabled = prefs[CallistoPreferenceKeys.AI_SUGGESTIONS_ENABLED] ?: true,
                nextWordPredictionEnabled = prefs[CallistoPreferenceKeys.NEXT_WORD_PREDICTION_ENABLED] ?: true,
                grammarAssistanceEnabled = prefs[CallistoPreferenceKeys.GRAMMAR_ASSISTANCE_ENABLED] ?: true,
                sentenceImprovementEnabled = prefs[CallistoPreferenceKeys.SENTENCE_IMPROVEMENT_ENABLED] ?: true,
                aiAutocorrectionEnabled = prefs[CallistoPreferenceKeys.AI_AUTOCORRECTION_ENABLED] ?: false,
                autocorrectionLevel = AutocorrectionLevel.fromName(prefs[CallistoPreferenceKeys.AUTOCORRECTION_LEVEL]),
                suggestionCount = (prefs[CallistoPreferenceKeys.SUGGESTION_COUNT] ?: 3).coerceIn(1, 5),
                allowRemoteAiProcessing = prefs[CallistoPreferenceKeys.ALLOW_REMOTE_AI_PROCESSING] ?: false,
                disableRemoteForSensitiveContexts =
                    prefs[CallistoPreferenceKeys.DISABLE_REMOTE_FOR_SENSITIVE_CONTEXTS] ?: true,
                voiceTypingEnabled = prefs[CallistoPreferenceKeys.VOICE_TYPING_ENABLED] ?: true,
                voiceLanguagePreference = VoiceLanguagePreference.fromName(
                    prefs[CallistoPreferenceKeys.VOICE_LANGUAGE_PREFERENCE],
                ),
                voiceShowPartialResults = prefs[CallistoPreferenceKeys.VOICE_SHOW_PARTIAL_RESULTS] ?: true,
                voiceAutoInsertFinal = prefs[CallistoPreferenceKeys.VOICE_AUTO_INSERT_FINAL] ?: true,
                voiceStopBehavior = VoiceStopBehavior.fromName(
                    prefs[CallistoPreferenceKeys.VOICE_STOP_BEHAVIOR],
                ),
                voiceAutoCapitalization = prefs[CallistoPreferenceKeys.VOICE_AUTO_CAPITALIZATION] ?: true,
                voiceAutoPunctuation = prefs[CallistoPreferenceKeys.VOICE_AUTO_PUNCTUATION] ?: true,
                voicePreferOffline = prefs[CallistoPreferenceKeys.VOICE_PREFER_OFFLINE] ?: false,
                clipboardHistoryEnabled = prefs[CallistoPreferenceKeys.CLIPBOARD_HISTORY_ENABLED] ?: true,
                clipboardCapturePaused = prefs[CallistoPreferenceKeys.CLIPBOARD_CAPTURE_PAUSED] ?: false,
                clipboardMaxHistoryItems = (prefs[CallistoPreferenceKeys.CLIPBOARD_MAX_HISTORY_ITEMS] ?: 100)
                    .coerceIn(20, 200),
                clipboardAutoCleanupDays = (prefs[CallistoPreferenceKeys.CLIPBOARD_AUTO_CLEANUP_DAYS] ?: 7)
                    .coerceIn(0, 365),
                clipboardExcludeSensitive = prefs[CallistoPreferenceKeys.CLIPBOARD_EXCLUDE_SENSITIVE] ?: true,
                clipboardClearOnDisable = prefs[CallistoPreferenceKeys.CLIPBOARD_CLEAR_ON_DISABLE] ?: false,
                clipboardViewDensity = ClipboardViewDensity.fromName(
                    prefs[CallistoPreferenceKeys.CLIPBOARD_VIEW_DENSITY],
                ),
                clipboardShowTimestamps = prefs[CallistoPreferenceKeys.CLIPBOARD_SHOW_TIMESTAMPS] ?: true,
                clipboardShowPinnedFirst = prefs[CallistoPreferenceKeys.CLIPBOARD_SHOW_PINNED_FIRST] ?: true,
                defaultEmojiSkinTone = EmojiSkinTonePreference.fromName(
                    prefs[CallistoPreferenceKeys.DEFAULT_EMOJI_SKIN_TONE],
                ),
                mediaGifSearchEnabled = prefs[CallistoPreferenceKeys.MEDIA_GIF_SEARCH_ENABLED] ?: true,
                mediaGifProvider = GifProviderOption.fromName(
                    prefs[CallistoPreferenceKeys.MEDIA_GIF_PROVIDER],
                ),
                mediaGifApiKey = secretCipher.decrypt(prefs[CallistoPreferenceKeys.MEDIA_GIF_API_KEY] ?: ""),
                mediaGifProxyBaseUrl = prefs[CallistoPreferenceKeys.MEDIA_GIF_PROXY_BASE_URL] ?: "",
                mediaShowRecentEmojis = prefs[CallistoPreferenceKeys.MEDIA_SHOW_RECENT_EMOJIS] ?: true,
                mediaDisabledStickerPackIds =
                    prefs[CallistoPreferenceKeys.MEDIA_DISABLED_STICKER_PACK_IDS] ?: emptySet(),
                swipeTypingEnabled = prefs[CallistoPreferenceKeys.SWIPE_TYPING_ENABLED] ?: true,
                swipeTrailEnabled = prefs[CallistoPreferenceKeys.SWIPE_TRAIL_ENABLED] ?: true,
                swipeSensitivity = SwipeSensitivity.fromName(prefs[CallistoPreferenceKeys.SWIPE_SENSITIVITY]),
                swipeMinDistanceDp = (prefs[CallistoPreferenceKeys.SWIPE_MIN_DISTANCE_DP] ?: 36).coerceIn(20, 64),
                swipeSmoothingLevel = SwipeSmoothingLevel.fromName(prefs[CallistoPreferenceKeys.SWIPE_SMOOTHING_LEVEL]),
                swipeCandidateCount = (prefs[CallistoPreferenceKeys.SWIPE_CANDIDATE_COUNT] ?: 3).coerceIn(1, 5),
                swipeAutoInsertEnabled = prefs[CallistoPreferenceKeys.SWIPE_AUTO_INSERT_ENABLED] ?: true,
                swipeEnglishEnabled = prefs[CallistoPreferenceKeys.SWIPE_ENGLISH_ENABLED] ?: true,
                swipeSinhalaExperimentalEnabled =
                    prefs[CallistoPreferenceKeys.SWIPE_SINHALA_EXPERIMENTAL_ENABLED] ?: false,
                personalizationEnabled = prefs[CallistoPreferenceKeys.PERSONALIZATION_ENABLED] ?: true,
                personalizedSuggestionsEnabled =
                    prefs[CallistoPreferenceKeys.PERSONALIZED_SUGGESTIONS_ENABLED] ?: true,
                learnAcceptedSuggestions = prefs[CallistoPreferenceKeys.LEARN_ACCEPTED_SUGGESTIONS] ?: true,
                learnFromCorrections = prefs[CallistoPreferenceKeys.LEARN_FROM_CORRECTIONS] ?: true,
                languagePreferenceAssistanceEnabled =
                    prefs[CallistoPreferenceKeys.LANGUAGE_PREFERENCE_ASSISTANCE_ENABLED] ?: true,
                adaptiveRecommendationsEnabled =
                    prefs[CallistoPreferenceKeys.ADAPTIVE_RECOMMENDATIONS_ENABLED] ?: true,
                personalizedEmojiOrderingEnabled =
                    prefs[CallistoPreferenceKeys.PERSONALIZED_EMOJI_ORDERING_ENABLED] ?: true,
                preferredEmojiCategory =
                    prefs[CallistoPreferenceKeys.PREFERRED_EMOJI_CATEGORY] ?: "SMILEYS_EMOTION",
            )
        }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit {
            it[CallistoPreferenceKeys.SOUND_ENABLED] = enabled
            if (enabled) {
                val cur = SoundLevel.fromName(it[CallistoPreferenceKeys.SOUND_LEVEL])
                if (cur == SoundLevel.OFF) {
                    it[CallistoPreferenceKeys.SOUND_LEVEL] = SoundLevel.MEDIUM.name
                }
            } else {
                it[CallistoPreferenceKeys.SOUND_LEVEL] = SoundLevel.OFF.name
            }
        }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        dataStore.edit {
            it[CallistoPreferenceKeys.HAPTIC_ENABLED] = enabled
            if (enabled) {
                val cur = HapticStrength.fromName(it[CallistoPreferenceKeys.HAPTIC_STRENGTH])
                if (cur == HapticStrength.OFF) {
                    it[CallistoPreferenceKeys.HAPTIC_STRENGTH] = HapticStrength.MEDIUM.name
                }
            } else {
                it[CallistoPreferenceKeys.HAPTIC_STRENGTH] = HapticStrength.OFF.name
            }
        }
    }

    suspend fun setHeightPreset(preset: KeyboardHeightPreset) {
        dataStore.edit {
            it[CallistoPreferenceKeys.HEIGHT_PRESET] = preset.name
            it.remove(CallistoPreferenceKeys.CUSTOM_HEIGHT_DP)
        }
    }

    suspend fun setDefaultLayout(layout: DefaultKeyboardLayout) {
        dataStore.edit { it[CallistoPreferenceKeys.DEFAULT_LAYOUT] = layout.name }
    }

    suspend fun setThemeMode(mode: KeyboardThemeMode) {
        dataStore.edit {
            it[CallistoPreferenceKeys.THEME_MODE] = mode.name
            it[CallistoPreferenceKeys.SELECTED_THEME_ID] = when (mode) {
                KeyboardThemeMode.CALLISTO_GRAPHITE -> "callisto_midnight"
                KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST -> "obsidian"
            }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setDefaultLanguageMode(mode: LanguageMode) {
        dataStore.edit { it[CallistoPreferenceKeys.DEFAULT_LANGUAGE_MODE] = mode.name }
    }

    suspend fun setDefaultSinhalaInputMethod(method: SinhalaInputMethod) {
        dataStore.edit { it[CallistoPreferenceKeys.DEFAULT_SINHALA_INPUT_METHOD] = method.name }
    }

    suspend fun setSinhalaPhoneticEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.SINHALA_PHONETIC_ENABLED] = enabled }
    }

    suspend fun setSuggestionsEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.SUGGESTIONS_ENABLED] = enabled }
    }

    suspend fun setRememberLastLanguage(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.REMEMBER_LAST_LANGUAGE] = enabled }
    }

    suspend fun setLastUsedLanguageMode(mode: LanguageMode) {
        dataStore.edit { it[CallistoPreferenceKeys.LAST_USED_LANGUAGE_MODE] = mode.name }
    }

    suspend fun setPhoneticCommitTopSuggestionOnSpace(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.PHONETIC_COMMIT_TOP_SUGGESTION_ON_SPACE] = enabled }
    }

    suspend fun setSelectedThemeId(themeId: String) {
        dataStore.edit {
            it[CallistoPreferenceKeys.SELECTED_THEME_ID] = themeId
            if (themeId == "obsidian") {
                it[CallistoPreferenceKeys.THEME_MODE] = KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST.name
            } else if (themeId == "callisto_midnight") {
                it[CallistoPreferenceKeys.THEME_MODE] = KeyboardThemeMode.CALLISTO_GRAPHITE.name
            }
        }
    }

    suspend fun setRememberSelectedTheme(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.REMEMBER_SELECTED_THEME] = enabled }
    }

    suspend fun setCustomHeightDp(heightDp: Int?) {
        dataStore.edit {
            if (heightDp == null) {
                it.remove(CallistoPreferenceKeys.CUSTOM_HEIGHT_DP)
            } else {
                it[CallistoPreferenceKeys.CUSTOM_HEIGHT_DP] = heightDp.coerceIn(180, 320)
            }
        }
    }

    suspend fun setKeySizePreset(preset: KeySizePreset) {
        dataStore.edit { it[CallistoPreferenceKeys.KEY_SIZE_PRESET] = preset.name }
    }

    suspend fun setKeySpacingPreset(preset: KeySpacingPreset) {
        dataStore.edit { it[CallistoPreferenceKeys.KEY_SPACING_PRESET] = preset.name }
    }

    suspend fun setKeyboardWidthPercent(widthPercent: Int) {
        dataStore.edit { it[CallistoPreferenceKeys.KEYBOARD_WIDTH_PERCENT] = widthPercent.coerceIn(85, 100) }
    }

    suspend fun setKeyShapePreset(preset: KeyShapePreset) {
        dataStore.edit { it[CallistoPreferenceKeys.KEY_SHAPE_PRESET] = preset.name }
    }

    suspend fun setFontScalePreset(preset: FontScalePreset) {
        dataStore.edit { it[CallistoPreferenceKeys.FONT_SCALE_PRESET] = preset.name }
    }

    suspend fun setKeyPressPreviewEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.KEY_PRESS_PREVIEW_ENABLED] = enabled }
    }

    suspend fun setFallingFlowersEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.FALLING_FLOWERS_ENABLED] = enabled }
    }

    suspend fun setFallingHeartsEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.FALLING_HEARTS_ENABLED] = enabled }
    }

    suspend fun setHapticStrength(strength: HapticStrength) {
        dataStore.edit {
            it[CallistoPreferenceKeys.HAPTIC_STRENGTH] = strength.name
            it[CallistoPreferenceKeys.HAPTIC_ENABLED] = strength != HapticStrength.OFF
        }
    }

    suspend fun setSoundLevel(level: SoundLevel) {
        dataStore.edit {
            it[CallistoPreferenceKeys.SOUND_LEVEL] = level.name
            it[CallistoPreferenceKeys.SOUND_ENABLED] = level != SoundLevel.OFF
        }
    }

    suspend fun setCustomBackgroundImage(path: String?, overlayAlpha: Float) {
        dataStore.edit {
            if (path.isNullOrBlank()) {
                it.remove(CallistoPreferenceKeys.CUSTOM_BACKGROUND_IMAGE_PATH)
            } else {
                it[CallistoPreferenceKeys.CUSTOM_BACKGROUND_IMAGE_PATH] = path
            }
            it[CallistoPreferenceKeys.CUSTOM_BACKGROUND_OVERLAY_ALPHA] = overlayAlpha.coerceIn(0.10f, 0.90f)
        }
    }

    suspend fun resetCustomizationToDefaults() {
        dataStore.edit { prefs ->
            val onboardingDone = prefs[CallistoPreferenceKeys.ONBOARDING_COMPLETED] ?: false
            prefs.clear()
            prefs[CallistoPreferenceKeys.ONBOARDING_COMPLETED] = onboardingDone
            prefs[CallistoPreferenceKeys.FALLING_FLOWERS_ENABLED] = true
            prefs[CallistoPreferenceKeys.FALLING_HEARTS_ENABLED] = true
            prefs[CallistoPreferenceKeys.SWIPE_TYPING_ENABLED] = true
            prefs[CallistoPreferenceKeys.SWIPE_TRAIL_ENABLED] = true
            prefs[CallistoPreferenceKeys.SWIPE_SENSITIVITY] = SwipeSensitivity.MEDIUM.name
            prefs[CallistoPreferenceKeys.SWIPE_MIN_DISTANCE_DP] = 36
            prefs[CallistoPreferenceKeys.SWIPE_SMOOTHING_LEVEL] = SwipeSmoothingLevel.MEDIUM.name
            prefs[CallistoPreferenceKeys.SWIPE_CANDIDATE_COUNT] = 3
            prefs[CallistoPreferenceKeys.SWIPE_AUTO_INSERT_ENABLED] = true
            prefs[CallistoPreferenceKeys.SWIPE_ENGLISH_ENABLED] = true
            prefs[CallistoPreferenceKeys.SWIPE_SINHALA_EXPERIMENTAL_ENABLED] = false
            prefs[CallistoPreferenceKeys.PERSONALIZATION_ENABLED] = true
            prefs[CallistoPreferenceKeys.PERSONALIZED_SUGGESTIONS_ENABLED] = true
            prefs[CallistoPreferenceKeys.LEARN_ACCEPTED_SUGGESTIONS] = true
            prefs[CallistoPreferenceKeys.LEARN_FROM_CORRECTIONS] = true
            prefs[CallistoPreferenceKeys.LANGUAGE_PREFERENCE_ASSISTANCE_ENABLED] = true
            prefs[CallistoPreferenceKeys.ADAPTIVE_RECOMMENDATIONS_ENABLED] = true
            prefs[CallistoPreferenceKeys.PERSONALIZED_EMOJI_ORDERING_ENABLED] = true
            prefs[CallistoPreferenceKeys.PREFERRED_EMOJI_CATEGORY] = "SMILEYS_EMOTION"
        }
    }

    suspend fun setAiSuggestionsEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.AI_SUGGESTIONS_ENABLED] = enabled }
    }

    suspend fun setNextWordPredictionEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.NEXT_WORD_PREDICTION_ENABLED] = enabled }
    }

    suspend fun setGrammarAssistanceEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.GRAMMAR_ASSISTANCE_ENABLED] = enabled }
    }

    suspend fun setSentenceImprovementEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.SENTENCE_IMPROVEMENT_ENABLED] = enabled }
    }

    suspend fun setAiAutocorrectionEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.AI_AUTOCORRECTION_ENABLED] = enabled }
    }

    suspend fun setAutocorrectionLevel(level: AutocorrectionLevel) {
        dataStore.edit { it[CallistoPreferenceKeys.AUTOCORRECTION_LEVEL] = level.name }
    }

    suspend fun setSuggestionCount(count: Int) {
        dataStore.edit { it[CallistoPreferenceKeys.SUGGESTION_COUNT] = count.coerceIn(1, 5) }
    }

    suspend fun setAllowRemoteAiProcessing(allowed: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.ALLOW_REMOTE_AI_PROCESSING] = allowed }
    }

    suspend fun setDisableRemoteForSensitiveContexts(disabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.DISABLE_REMOTE_FOR_SENSITIVE_CONTEXTS] = disabled }
    }

    suspend fun setVoiceTypingEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.VOICE_TYPING_ENABLED] = enabled }
    }

    suspend fun setVoiceLanguagePreference(preference: VoiceLanguagePreference) {
        dataStore.edit { it[CallistoPreferenceKeys.VOICE_LANGUAGE_PREFERENCE] = preference.name }
    }

    suspend fun setVoiceShowPartialResults(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.VOICE_SHOW_PARTIAL_RESULTS] = enabled }
    }

    suspend fun setVoiceAutoInsertFinal(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.VOICE_AUTO_INSERT_FINAL] = enabled }
    }

    suspend fun setVoiceStopBehavior(behavior: VoiceStopBehavior) {
        dataStore.edit { it[CallistoPreferenceKeys.VOICE_STOP_BEHAVIOR] = behavior.name }
    }

    suspend fun setVoiceAutoCapitalization(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.VOICE_AUTO_CAPITALIZATION] = enabled }
    }

    suspend fun setVoiceAutoPunctuation(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.VOICE_AUTO_PUNCTUATION] = enabled }
    }

    suspend fun setVoicePreferOffline(preferOffline: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.VOICE_PREFER_OFFLINE] = preferOffline }
    }

    suspend fun setClipboardHistoryEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.CLIPBOARD_HISTORY_ENABLED] = enabled }
    }

    suspend fun setClipboardCapturePaused(paused: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.CLIPBOARD_CAPTURE_PAUSED] = paused }
    }

    suspend fun setClipboardMaxHistoryItems(maxItems: Int) {
        dataStore.edit {
            it[CallistoPreferenceKeys.CLIPBOARD_MAX_HISTORY_ITEMS] = maxItems.coerceIn(20, 200)
        }
    }

    suspend fun setClipboardAutoCleanupDays(days: Int) {
        dataStore.edit {
            it[CallistoPreferenceKeys.CLIPBOARD_AUTO_CLEANUP_DAYS] = days.coerceIn(0, 365)
        }
    }

    suspend fun setClipboardExcludeSensitive(exclude: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.CLIPBOARD_EXCLUDE_SENSITIVE] = exclude }
    }

    suspend fun setClipboardClearOnDisable(clearOnDisable: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.CLIPBOARD_CLEAR_ON_DISABLE] = clearOnDisable }
    }

    suspend fun setClipboardViewDensity(density: ClipboardViewDensity) {
        dataStore.edit { it[CallistoPreferenceKeys.CLIPBOARD_VIEW_DENSITY] = density.name }
    }

    suspend fun setClipboardShowTimestamps(show: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.CLIPBOARD_SHOW_TIMESTAMPS] = show }
    }

    suspend fun setClipboardShowPinnedFirst(showPinnedFirst: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.CLIPBOARD_SHOW_PINNED_FIRST] = showPinnedFirst }
    }

    suspend fun setDefaultEmojiSkinTone(skinTone: EmojiSkinTonePreference) {
        dataStore.edit { it[CallistoPreferenceKeys.DEFAULT_EMOJI_SKIN_TONE] = skinTone.name }
    }

    suspend fun setMediaGifSearchEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.MEDIA_GIF_SEARCH_ENABLED] = enabled }
    }

    suspend fun setMediaGifProvider(provider: GifProviderOption) {
        dataStore.edit { it[CallistoPreferenceKeys.MEDIA_GIF_PROVIDER] = provider.name }
    }

    suspend fun setMediaGifApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        val stored = if (trimmed.isEmpty()) "" else secretCipher.encrypt(trimmed)
        dataStore.edit { it[CallistoPreferenceKeys.MEDIA_GIF_API_KEY] = stored }
    }

    suspend fun setMediaGifProxyBaseUrl(url: String) {
        val trimmed = url.trim()
        val safeValue = if (trimmed.isEmpty()) {
            ""
        } else if (SecureConfigurationValidator.isSafeHttpsUrl(trimmed)) {
            trimmed
        } else {
            logger.warn(TAG, "Rejected unsafe GIF proxy URL")
            ""
        }
        dataStore.edit { it[CallistoPreferenceKeys.MEDIA_GIF_PROXY_BASE_URL] = safeValue }
    }

    suspend fun setMediaShowRecentEmojis(show: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.MEDIA_SHOW_RECENT_EMOJIS] = show }
    }

    suspend fun setMediaDisabledStickerPackIds(packIds: Set<String>) {
        dataStore.edit { it[CallistoPreferenceKeys.MEDIA_DISABLED_STICKER_PACK_IDS] = packIds }
    }

    suspend fun setSwipeTypingEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.SWIPE_TYPING_ENABLED] = enabled }
    }

    suspend fun setSwipeTrailEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.SWIPE_TRAIL_ENABLED] = enabled }
    }

    suspend fun setSwipeSensitivity(sensitivity: SwipeSensitivity) {
        dataStore.edit { it[CallistoPreferenceKeys.SWIPE_SENSITIVITY] = sensitivity.name }
    }

    suspend fun setSwipeMinDistanceDp(distanceDp: Int) {
        dataStore.edit { it[CallistoPreferenceKeys.SWIPE_MIN_DISTANCE_DP] = distanceDp.coerceIn(20, 64) }
    }

    suspend fun setSwipeSmoothingLevel(level: SwipeSmoothingLevel) {
        dataStore.edit { it[CallistoPreferenceKeys.SWIPE_SMOOTHING_LEVEL] = level.name }
    }

    suspend fun setSwipeCandidateCount(count: Int) {
        dataStore.edit { it[CallistoPreferenceKeys.SWIPE_CANDIDATE_COUNT] = count.coerceIn(1, 5) }
    }

    suspend fun setSwipeAutoInsertEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.SWIPE_AUTO_INSERT_ENABLED] = enabled }
    }

    suspend fun setSwipeEnglishEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.SWIPE_ENGLISH_ENABLED] = enabled }
    }

    suspend fun setSwipeSinhalaExperimentalEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.SWIPE_SINHALA_EXPERIMENTAL_ENABLED] = enabled }
    }

    suspend fun setPersonalizationEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.PERSONALIZATION_ENABLED] = enabled }
    }

    suspend fun setPersonalizedSuggestionsEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.PERSONALIZED_SUGGESTIONS_ENABLED] = enabled }
    }

    suspend fun setLearnAcceptedSuggestions(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.LEARN_ACCEPTED_SUGGESTIONS] = enabled }
    }

    suspend fun setLearnFromCorrections(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.LEARN_FROM_CORRECTIONS] = enabled }
    }

    suspend fun setLanguagePreferenceAssistanceEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.LANGUAGE_PREFERENCE_ASSISTANCE_ENABLED] = enabled }
    }

    suspend fun setAdaptiveRecommendationsEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.ADAPTIVE_RECOMMENDATIONS_ENABLED] = enabled }
    }

    suspend fun setPersonalizedEmojiOrderingEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.PERSONALIZED_EMOJI_ORDERING_ENABLED] = enabled }
    }

    suspend fun setPreferredEmojiCategory(category: String) {
        dataStore.edit { it[CallistoPreferenceKeys.PREFERRED_EMOJI_CATEGORY] = category.ifBlank { "SMILEYS_EMOTION" } }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object PreferencesDataStoreModule {

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
        logger: CallistoLogger,
    ): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { throwable ->
                logger.warn(TAG, "Corrupted preferences file reset to defaults", throwable)
                emptyPreferences()
            },
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
            produceFile = { context.preferencesDataStoreFile(DATASTORE_FILE_NAME) },
        )
    }
}
