package com.callisto.keys.domain.repository

import com.callisto.keys.core.common.AppResult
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
import kotlinx.coroutines.flow.Flow

/**
 * Local-only persistence contract for keyboard configuration and user preferences.
 */
interface KeyboardPreferencesRepository {
    val preferences: Flow<KeyboardPreferences>

    suspend fun setSoundEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setHapticEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setHeightPreset(preset: KeyboardHeightPreset): AppResult<Unit>
    suspend fun setDefaultLayout(layout: DefaultKeyboardLayout): AppResult<Unit>
    suspend fun setThemeMode(mode: KeyboardThemeMode): AppResult<Unit>
    suspend fun setOnboardingCompleted(completed: Boolean): AppResult<Unit>
    suspend fun setDefaultLanguageMode(mode: LanguageMode): AppResult<Unit>
    suspend fun setDefaultSinhalaInputMethod(method: SinhalaInputMethod): AppResult<Unit>
    suspend fun setSinhalaPhoneticEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setSuggestionsEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setRememberLastLanguage(enabled: Boolean): AppResult<Unit>
    suspend fun setLastUsedLanguageMode(mode: LanguageMode): AppResult<Unit>
    suspend fun setPhoneticCommitTopSuggestionOnSpace(enabled: Boolean): AppResult<Unit>
    suspend fun setSelectedThemeId(themeId: String): AppResult<Unit>
    suspend fun setRememberSelectedTheme(enabled: Boolean): AppResult<Unit>
    suspend fun setCustomHeightDp(heightDp: Int?): AppResult<Unit>
    suspend fun setKeySizePreset(preset: KeySizePreset): AppResult<Unit>
    suspend fun setKeySpacingPreset(preset: KeySpacingPreset): AppResult<Unit>
    suspend fun setKeyboardWidthPercent(widthPercent: Int): AppResult<Unit>
    suspend fun setKeyShapePreset(preset: KeyShapePreset): AppResult<Unit>
    suspend fun setFontScalePreset(preset: FontScalePreset): AppResult<Unit>
    suspend fun setKeyPressPreviewEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setFallingFlowersEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setFallingHeartsEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setHapticStrength(strength: HapticStrength): AppResult<Unit>
    suspend fun setSoundLevel(level: SoundLevel): AppResult<Unit>
    suspend fun setCustomBackgroundImage(path: String?, overlayAlpha: Float): AppResult<Unit>
    suspend fun resetCustomizationToDefaults(): AppResult<Unit>
    suspend fun setAiSuggestionsEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setNextWordPredictionEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setGrammarAssistanceEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setSentenceImprovementEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setAiAutocorrectionEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setAutocorrectionLevel(level: AutocorrectionLevel): AppResult<Unit>
    suspend fun setSuggestionCount(count: Int): AppResult<Unit>
    suspend fun setAllowRemoteAiProcessing(allowed: Boolean): AppResult<Unit>
    suspend fun setDisableRemoteForSensitiveContexts(disabled: Boolean): AppResult<Unit>
    suspend fun setVoiceTypingEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setVoiceLanguagePreference(preference: VoiceLanguagePreference): AppResult<Unit>
    suspend fun setVoiceShowPartialResults(enabled: Boolean): AppResult<Unit>
    suspend fun setVoiceAutoInsertFinal(enabled: Boolean): AppResult<Unit>
    suspend fun setVoiceStopBehavior(behavior: VoiceStopBehavior): AppResult<Unit>
    suspend fun setVoiceAutoCapitalization(enabled: Boolean): AppResult<Unit>
    suspend fun setVoiceAutoPunctuation(enabled: Boolean): AppResult<Unit>
    suspend fun setVoicePreferOffline(preferOffline: Boolean): AppResult<Unit>
    suspend fun setClipboardHistoryEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setClipboardCapturePaused(paused: Boolean): AppResult<Unit>
    suspend fun setClipboardMaxHistoryItems(maxItems: Int): AppResult<Unit>
    suspend fun setClipboardAutoCleanupDays(days: Int): AppResult<Unit>
    suspend fun setClipboardExcludeSensitive(exclude: Boolean): AppResult<Unit>
    suspend fun setClipboardClearOnDisable(clearOnDisable: Boolean): AppResult<Unit>
    suspend fun setClipboardViewDensity(density: ClipboardViewDensity): AppResult<Unit>
    suspend fun setClipboardShowTimestamps(show: Boolean): AppResult<Unit>
    suspend fun setClipboardShowPinnedFirst(showPinnedFirst: Boolean): AppResult<Unit>
    suspend fun setDefaultEmojiSkinTone(skinTone: EmojiSkinTonePreference): AppResult<Unit>
    suspend fun setMediaGifSearchEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setMediaGifProvider(provider: GifProviderOption): AppResult<Unit>
    suspend fun setMediaGifApiKey(apiKey: String): AppResult<Unit>
    suspend fun setMediaGifProxyBaseUrl(url: String): AppResult<Unit>
    suspend fun setMediaShowRecentEmojis(show: Boolean): AppResult<Unit>
    suspend fun setMediaDisabledStickerPackIds(packIds: Set<String>): AppResult<Unit>
    suspend fun setSwipeTypingEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setSwipeTrailEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setSwipeSensitivity(sensitivity: SwipeSensitivity): AppResult<Unit>
    suspend fun setSwipeMinDistanceDp(distanceDp: Int): AppResult<Unit>
    suspend fun setSwipeSmoothingLevel(level: SwipeSmoothingLevel): AppResult<Unit>
    suspend fun setSwipeCandidateCount(count: Int): AppResult<Unit>
    suspend fun setSwipeAutoInsertEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setSwipeEnglishEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setSwipeSinhalaExperimentalEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setPersonalizationEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setPersonalizedSuggestionsEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setLearnAcceptedSuggestions(enabled: Boolean): AppResult<Unit>
    suspend fun setLearnFromCorrections(enabled: Boolean): AppResult<Unit>
    suspend fun setLanguagePreferenceAssistanceEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setAdaptiveRecommendationsEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setPersonalizedEmojiOrderingEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setPreferredEmojiCategory(category: String): AppResult<Unit>
}
