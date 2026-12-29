package com.callisto.keys.domain.usecase

import com.callisto.keys.core.common.AppResult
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
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveKeyboardPreferencesUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    operator fun invoke(): Flow<KeyboardPreferences> = repository.preferences
}

class UpdateSoundFeedbackUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setSoundEnabled(enabled)
}

class UpdateHapticFeedbackUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setHapticEnabled(enabled)
}

class UpdateKeyboardHeightUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(preset: KeyboardHeightPreset): AppResult<Unit> =
        repository.setHeightPreset(preset)
}

class UpdateDefaultLayoutUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(layout: DefaultKeyboardLayout): AppResult<Unit> =
        repository.setDefaultLayout(layout)
}

class UpdateThemeModeUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(mode: KeyboardThemeMode): AppResult<Unit> =
        repository.setThemeMode(mode)
}

class CompleteOnboardingUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(completed: Boolean = true): AppResult<Unit> =
        repository.setOnboardingCompleted(completed)
}

class GetImeActivationStateUseCase @Inject constructor(
    private val imeStatusRepository: ImeStatusRepository,
) {
    operator fun invoke(): ImeActivationState = imeStatusRepository.getActivationState()
    fun observe(): Flow<ImeActivationState> = imeStatusRepository.observeActivationState()
}

class UpdateDefaultLanguageModeUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(mode: LanguageMode): AppResult<Unit> =
        repository.setDefaultLanguageMode(mode)
}

class UpdateDefaultSinhalaInputMethodUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(method: SinhalaInputMethod): AppResult<Unit> =
        repository.setDefaultSinhalaInputMethod(method)
}

class UpdateSinhalaPhoneticEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setSinhalaPhoneticEnabled(enabled)
}

class UpdateSuggestionsEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setSuggestionsEnabled(enabled)
}

class UpdateRememberLastLanguageUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setRememberLastLanguage(enabled)
}

class UpdateLastUsedLanguageModeUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(mode: LanguageMode): AppResult<Unit> =
        repository.setLastUsedLanguageMode(mode)
}

class UpdatePhoneticCommitTopSuggestionOnSpaceUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setPhoneticCommitTopSuggestionOnSpace(enabled)
}

class UpdateSelectedThemeIdUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(themeId: String): AppResult<Unit> =
        repository.setSelectedThemeId(themeId)
}

class UpdateRememberSelectedThemeUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setRememberSelectedTheme(enabled)
}

class UpdateCustomHeightDpUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(heightDp: Int?): AppResult<Unit> =
        repository.setCustomHeightDp(heightDp)
}

class UpdateKeySizePresetUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(preset: KeySizePreset): AppResult<Unit> =
        repository.setKeySizePreset(preset)
}

class UpdateKeySpacingPresetUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(preset: KeySpacingPreset): AppResult<Unit> =
        repository.setKeySpacingPreset(preset)
}

class UpdateKeyboardWidthPercentUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(widthPercent: Int): AppResult<Unit> =
        repository.setKeyboardWidthPercent(widthPercent)
}

class UpdateKeyShapePresetUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(preset: KeyShapePreset): AppResult<Unit> =
        repository.setKeyShapePreset(preset)
}

class UpdateFontScalePresetUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(preset: FontScalePreset): AppResult<Unit> =
        repository.setFontScalePreset(preset)
}

class UpdateKeyPressPreviewEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setKeyPressPreviewEnabled(enabled)
}

class UpdateHapticStrengthUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(strength: HapticStrength): AppResult<Unit> =
        repository.setHapticStrength(strength)
}

class UpdateSoundLevelUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(level: SoundLevel): AppResult<Unit> =
        repository.setSoundLevel(level)
}

class UpdateCustomBackgroundImageUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(path: String?, overlayAlpha: Float): AppResult<Unit> =
        repository.setCustomBackgroundImage(path, overlayAlpha)
}

class ResetCustomizationToDefaultsUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(): AppResult<Unit> =
        repository.resetCustomizationToDefaults()
}

class SetAiSuggestionsEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setAiSuggestionsEnabled(enabled)
}

class SetNextWordPredictionEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setNextWordPredictionEnabled(enabled)
}

class SetGrammarAssistanceEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setGrammarAssistanceEnabled(enabled)
}

class SetSentenceImprovementEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setSentenceImprovementEnabled(enabled)
}

class SetAiAutocorrectionEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setAiAutocorrectionEnabled(enabled)
}

class SetAutocorrectionLevelUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(level: AutocorrectionLevel): AppResult<Unit> =
        repository.setAutocorrectionLevel(level)
}

class SetSuggestionCountUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(count: Int): AppResult<Unit> =
        repository.setSuggestionCount(count)
}

class SetAllowRemoteAiProcessingUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(allowed: Boolean): AppResult<Unit> =
        repository.setAllowRemoteAiProcessing(allowed)
}

class SetDisableRemoteForSensitiveContextsUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(disabled: Boolean): AppResult<Unit> =
        repository.setDisableRemoteForSensitiveContexts(disabled)
}

class UpdateFallingFlowersEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setFallingFlowersEnabled(enabled)
}

class UpdateFallingHeartsEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setFallingHeartsEnabled(enabled)
}

class SetVoiceTypingEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setVoiceTypingEnabled(enabled)
}

class SetVoiceLanguagePreferenceUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(preference: VoiceLanguagePreference): AppResult<Unit> =
        repository.setVoiceLanguagePreference(preference)
}

class SetVoiceShowPartialResultsUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setVoiceShowPartialResults(enabled)
}

class SetVoiceAutoInsertFinalUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setVoiceAutoInsertFinal(enabled)
}

class SetVoiceStopBehaviorUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(behavior: VoiceStopBehavior): AppResult<Unit> =
        repository.setVoiceStopBehavior(behavior)
}

class SetVoiceAutoCapitalizationUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setVoiceAutoCapitalization(enabled)
}

class SetVoiceAutoPunctuationUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setVoiceAutoPunctuation(enabled)
}

class SetVoicePreferOfflineUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(preferOffline: Boolean): AppResult<Unit> =
        repository.setVoicePreferOffline(preferOffline)
}

class SetClipboardHistoryEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setClipboardHistoryEnabled(enabled)
}

class SetClipboardCapturePausedUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(paused: Boolean): AppResult<Unit> =
        repository.setClipboardCapturePaused(paused)
}

class SetClipboardMaxHistoryItemsUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(maxItems: Int): AppResult<Unit> =
        repository.setClipboardMaxHistoryItems(maxItems)
}

class SetClipboardAutoCleanupDaysUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(days: Int): AppResult<Unit> =
        repository.setClipboardAutoCleanupDays(days)
}

class SetClipboardExcludeSensitiveUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(exclude: Boolean): AppResult<Unit> =
        repository.setClipboardExcludeSensitive(exclude)
}

class SetClipboardClearOnDisableUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(clearOnDisable: Boolean): AppResult<Unit> =
        repository.setClipboardClearOnDisable(clearOnDisable)
}

class SetClipboardViewDensityUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(density: ClipboardViewDensity): AppResult<Unit> =
        repository.setClipboardViewDensity(density)
}

class SetClipboardShowTimestampsUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(show: Boolean): AppResult<Unit> =
        repository.setClipboardShowTimestamps(show)
}

class SetClipboardShowPinnedFirstUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(showPinnedFirst: Boolean): AppResult<Unit> =
        repository.setClipboardShowPinnedFirst(showPinnedFirst)
}

class SetDefaultEmojiSkinToneUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(skinTone: EmojiSkinTonePreference): AppResult<Unit> =
        repository.setDefaultEmojiSkinTone(skinTone)
}

class SetMediaGifSearchEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setMediaGifSearchEnabled(enabled)
}

class SetMediaGifProviderUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(provider: GifProviderOption): AppResult<Unit> =
        repository.setMediaGifProvider(provider)
}

class SetMediaGifApiKeyUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(apiKey: String): AppResult<Unit> =
        repository.setMediaGifApiKey(apiKey)
}

class SetMediaGifProxyBaseUrlUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(url: String): AppResult<Unit> =
        repository.setMediaGifProxyBaseUrl(url)
}

class SetMediaShowRecentEmojisUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(show: Boolean): AppResult<Unit> =
        repository.setMediaShowRecentEmojis(show)
}

class SetMediaDisabledStickerPackIdsUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(packIds: Set<String>): AppResult<Unit> =
        repository.setMediaDisabledStickerPackIds(packIds)
}

class SetSwipeTypingEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setSwipeTypingEnabled(enabled)
}

class SetSwipeTrailEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setSwipeTrailEnabled(enabled)
}

class SetSwipeSensitivityUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(sensitivity: SwipeSensitivity): AppResult<Unit> =
        repository.setSwipeSensitivity(sensitivity)
}

class SetSwipeMinDistanceDpUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(distanceDp: Int): AppResult<Unit> =
        repository.setSwipeMinDistanceDp(distanceDp)
}

class SetSwipeSmoothingLevelUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(level: SwipeSmoothingLevel): AppResult<Unit> =
        repository.setSwipeSmoothingLevel(level)
}

class SetSwipeCandidateCountUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(count: Int): AppResult<Unit> =
        repository.setSwipeCandidateCount(count)
}

class SetSwipeAutoInsertEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setSwipeAutoInsertEnabled(enabled)
}

class SetSwipeEnglishEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setSwipeEnglishEnabled(enabled)
}

class SetSwipeSinhalaExperimentalEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setSwipeSinhalaExperimentalEnabled(enabled)
}

class SetPersonalizationEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setPersonalizationEnabled(enabled)
}

class SetPersonalizedSuggestionsEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setPersonalizedSuggestionsEnabled(enabled)
}

class SetLearnAcceptedSuggestionsUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setLearnAcceptedSuggestions(enabled)
}

class SetLearnFromCorrectionsUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setLearnFromCorrections(enabled)
}

class SetLanguagePreferenceAssistanceEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setLanguagePreferenceAssistanceEnabled(enabled)
}

class SetAdaptiveRecommendationsEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setAdaptiveRecommendationsEnabled(enabled)
}

class SetPersonalizedEmojiOrderingEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setPersonalizedEmojiOrderingEnabled(enabled)
}

class SetPreferredEmojiCategoryUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(category: String): AppResult<Unit> =
        repository.setPreferredEmojiCategory(category)
}
