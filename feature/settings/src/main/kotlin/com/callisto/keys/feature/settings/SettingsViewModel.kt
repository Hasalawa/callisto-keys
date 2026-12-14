package com.callisto.keys.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.core.ai.repository.SuggestionRepository
import com.callisto.keys.core.clipboard.manager.CallistoClipboardManager
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.media.cache.MediaCacheManager
import com.callisto.keys.core.media.manager.CallistoMediaManager
import com.callisto.keys.core.media.model.Sticker
import com.callisto.keys.core.media.model.StickerPack
import com.callisto.keys.core.media.repository.StickerRepository
import com.callisto.keys.core.media.sticker.BuiltInStickerCatalog
import com.callisto.keys.core.media.sticker.OriginalStickerRenderer
import com.callisto.keys.core.voice.VoiceInputManager
import com.callisto.keys.core.voice.language.VoiceLanguageResolver
import com.callisto.keys.core.voice.model.VoiceLanguageResolution
import com.callisto.keys.core.voice.model.VoiceProviderCapabilities
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.ClipboardViewDensity
import com.callisto.keys.domain.model.EmojiSkinTonePreference
import com.callisto.keys.domain.model.GifProviderOption
import com.callisto.keys.domain.model.VoiceLanguagePreference
import com.callisto.keys.domain.model.VoiceStopBehavior
import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.FontScalePreset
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
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.KeyboardTheme
import com.callisto.keys.keyboard.theme.repository.BackgroundImageImporter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SettingsCategory(val displayName: String) {
    ALL("All"),
    APPEARANCE("Themes"),
    TYPING("Typing"),
    AI("AI"),
    VOICE("Voice"),
    CLIPBOARD("Clip"),
    MEDIA("Media"),
    LANGUAGES("Lang"),
    PERSONALIZATION("More"),
}

data class SettingsUiState(
    val isLoading: Boolean = true,
    val selectedCategory: SettingsCategory = SettingsCategory.ALL,
    val preferences: KeyboardPreferences = KeyboardPreferences(),
    val activeTheme: KeyboardTheme = BuiltInThemes.CallistoMidnight,
    val voiceCapabilities: VoiceProviderCapabilities = VoiceProviderCapabilities(),
    val voicePermissionStatus: VoicePermissionStatus = VoicePermissionStatus.DENIED,
    val voiceLanguageResolution: VoiceLanguageResolution = VoiceLanguageResolution(
        requestedName = VoiceLanguagePreference.DEVICE_DEFAULT.displayName,
        resolvedTag = null,
        isSupported = true,
    ),
    val stickerPacks: List<StickerPack> = BuiltInStickerCatalog.builtInPacks,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeKeyboardPreferences: ObserveKeyboardPreferencesUseCase,
    private val themeManager: ThemeManager,
    private val backgroundImageImporter: BackgroundImageImporter,
    private val updateSoundFeedback: UpdateSoundFeedbackUseCase,
    private val updateHapticFeedback: UpdateHapticFeedbackUseCase,
    private val updateKeyboardHeight: UpdateKeyboardHeightUseCase,
    private val updateDefaultLayout: UpdateDefaultLayoutUseCase,
    private val updateThemeMode: UpdateThemeModeUseCase,
    private val updateDefaultLanguageMode: UpdateDefaultLanguageModeUseCase,
    private val updateDefaultSinhalaInputMethod: UpdateDefaultSinhalaInputMethodUseCase,
    private val updateSinhalaPhoneticEnabled: UpdateSinhalaPhoneticEnabledUseCase,
    private val updateSuggestionsEnabled: UpdateSuggestionsEnabledUseCase,
    private val updateRememberLastLanguage: UpdateRememberLastLanguageUseCase,
    private val updatePhoneticCommitTopSuggestionOnSpace: UpdatePhoneticCommitTopSuggestionOnSpaceUseCase,
    private val updateRememberSelectedTheme: UpdateRememberSelectedThemeUseCase,
    private val updateCustomHeightDp: UpdateCustomHeightDpUseCase,
    private val updateKeySizePreset: UpdateKeySizePresetUseCase,
    private val updateKeySpacingPreset: UpdateKeySpacingPresetUseCase,
    private val updateKeyboardWidthPercent: UpdateKeyboardWidthPercentUseCase,
    private val updateKeyShapePreset: UpdateKeyShapePresetUseCase,
    private val updateFontScalePreset: UpdateFontScalePresetUseCase,
    private val updateKeyPressPreviewEnabled: UpdateKeyPressPreviewEnabledUseCase,
    private val updateFallingFlowersEnabled: UpdateFallingFlowersEnabledUseCase,
    private val updateFallingHeartsEnabled: UpdateFallingHeartsEnabledUseCase,
    private val updateHapticStrength: UpdateHapticStrengthUseCase,
    private val updateSoundLevel: UpdateSoundLevelUseCase,
    private val updateCustomBackgroundImage: UpdateCustomBackgroundImageUseCase,
    private val resetCustomizationToDefaults: ResetCustomizationToDefaultsUseCase,
    private val setAiSuggestionsEnabled: SetAiSuggestionsEnabledUseCase,
    private val setNextWordPredictionEnabled: SetNextWordPredictionEnabledUseCase,
    private val setGrammarAssistanceEnabled: SetGrammarAssistanceEnabledUseCase,
    private val setSentenceImprovementEnabled: SetSentenceImprovementEnabledUseCase,
    private val setAiAutocorrectionEnabled: SetAiAutocorrectionEnabledUseCase,
    private val setAutocorrectionLevel: SetAutocorrectionLevelUseCase,
    private val setSuggestionCount: SetSuggestionCountUseCase,
    private val setAllowRemoteAiProcessing: SetAllowRemoteAiProcessingUseCase,
    private val setDisableRemoteForSensitiveContexts: SetDisableRemoteForSensitiveContextsUseCase,
    private val setVoiceTypingEnabled: SetVoiceTypingEnabledUseCase,
    private val setVoiceLanguagePreference: SetVoiceLanguagePreferenceUseCase,
    private val setVoiceShowPartialResults: SetVoiceShowPartialResultsUseCase,
    private val setVoiceAutoInsertFinal: SetVoiceAutoInsertFinalUseCase,
    private val setVoiceStopBehavior: SetVoiceStopBehaviorUseCase,
    private val setVoiceAutoCapitalization: SetVoiceAutoCapitalizationUseCase,
    private val setVoiceAutoPunctuation: SetVoiceAutoPunctuationUseCase,
    private val setVoicePreferOffline: SetVoicePreferOfflineUseCase,
    private val setClipboardHistoryEnabled: SetClipboardHistoryEnabledUseCase,
    private val setClipboardCapturePaused: SetClipboardCapturePausedUseCase,
    private val setClipboardMaxHistoryItems: SetClipboardMaxHistoryItemsUseCase,
    private val setClipboardAutoCleanupDays: SetClipboardAutoCleanupDaysUseCase,
    private val setClipboardExcludeSensitive: SetClipboardExcludeSensitiveUseCase,
    private val setClipboardClearOnDisable: SetClipboardClearOnDisableUseCase,
    private val setClipboardViewDensity: SetClipboardViewDensityUseCase,
    private val setClipboardShowTimestamps: SetClipboardShowTimestampsUseCase,
    private val setClipboardShowPinnedFirst: SetClipboardShowPinnedFirstUseCase,
    private val setDefaultEmojiSkinTone: SetDefaultEmojiSkinToneUseCase,
    private val setMediaGifSearchEnabled: SetMediaGifSearchEnabledUseCase,
    private val setMediaGifProvider: SetMediaGifProviderUseCase,
    private val setMediaGifApiKey: SetMediaGifApiKeyUseCase,
    private val setMediaGifProxyBaseUrl: SetMediaGifProxyBaseUrlUseCase,
    private val setMediaShowRecentEmojis: SetMediaShowRecentEmojisUseCase,
    private val setMediaDisabledStickerPackIds: SetMediaDisabledStickerPackIdsUseCase,
    private val clipboardManager: CallistoClipboardManager,
    private val mediaManager: CallistoMediaManager,
    private val mediaCacheManager: MediaCacheManager,
    private val stickerRepository: StickerRepository,
    private val stickerRenderer: OriginalStickerRenderer,
    private val suggestionRepository: SuggestionRepository,
    private val voiceInputManager: VoiceInputManager,
    private val voiceLanguageResolver: VoiceLanguageResolver,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refreshVoiceStatus()
        viewModelScope.launch {
            observeKeyboardPreferences()
                .flatMapLatest { prefs ->
                    combine(
                        themeManager.activeTheme,
                        stickerRepository.observePacks(prefs.mediaDisabledStickerPackIds),
                    ) { theme, packs ->
                        Triple(prefs, theme, packs)
                    }
                }
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to read keyboard preferences.",
                        )
                    }
                }
                .collect { (prefs, theme, packs) ->
                    val caps = voiceInputManager.getCapabilities()
                    val resolution = voiceLanguageResolver.resolve(prefs.voiceLanguagePreference, caps)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            preferences = prefs,
                            activeTheme = theme,
                            stickerPacks = packs,
                            voiceCapabilities = caps,
                            voicePermissionStatus = voiceInputManager.getPermissionStatus(),
                            voiceLanguageResolution = resolution,
                        )
                    }
                }
        }
    }

    fun refreshVoiceStatus() {
        voiceInputManager.refreshCapabilities { caps ->
            val currentPref = _uiState.value.preferences.voiceLanguagePreference
            _uiState.update {
                it.copy(
                    voiceCapabilities = caps,
                    voicePermissionStatus = voiceInputManager.getPermissionStatus(),
                    voiceLanguageResolution = voiceLanguageResolver.resolve(currentPref, caps),
                )
            }
        }
    }

    fun onCategorySelected(category: SettingsCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun onSoundToggled(enabled: Boolean) = runMutation {
        updateSoundFeedback(enabled)
    }

    fun onHapticToggled(enabled: Boolean) = runMutation {
        updateHapticFeedback(enabled)
    }

    fun onSoundLevelSelected(level: SoundLevel) = runMutation {
        updateSoundLevel(level)
    }

    fun onHapticStrengthSelected(strength: HapticStrength) = runMutation {
        updateHapticStrength(strength)
    }

    fun onHeightSelected(preset: KeyboardHeightPreset) = runMutation {
        updateKeyboardHeight(preset)
    }

    fun onCustomHeightChanged(heightDp: Int) = runMutation {
        updateCustomHeightDp(heightDp)
    }

    fun onKeySizeSelected(preset: KeySizePreset) = runMutation {
        updateKeySizePreset(preset)
    }

    fun onKeySpacingSelected(preset: KeySpacingPreset) = runMutation {
        updateKeySpacingPreset(preset)
    }

    fun onKeyboardWidthChanged(widthPercent: Int) = runMutation {
        updateKeyboardWidthPercent(widthPercent)
    }

    fun onKeyShapeSelected(preset: KeyShapePreset) = runMutation {
        updateKeyShapePreset(preset)
    }

    fun onFontScaleSelected(preset: FontScalePreset) = runMutation {
        updateFontScalePreset(preset)
    }

    fun onKeyPressPreviewToggled(enabled: Boolean) = runMutation {
        updateKeyPressPreviewEnabled(enabled)
    }

    fun onFallingFlowersToggled(enabled: Boolean) = runMutation {
        updateFallingFlowersEnabled(enabled)
    }

    fun onFallingHeartsToggled(enabled: Boolean) = runMutation {
        updateFallingHeartsEnabled(enabled)
    }

    fun onDefaultLayoutSelected(layout: DefaultKeyboardLayout) = runMutation {
        updateDefaultLayout(layout)
    }

    fun onThemeSelected(mode: KeyboardThemeMode) = runMutation {
        updateThemeMode(mode)
    }

    fun onDefaultLanguageSelected(mode: LanguageMode) = runMutation {
        updateDefaultLanguageMode(mode)
    }

    fun onDefaultSinhalaInputMethodSelected(method: SinhalaInputMethod) = runMutation {
        updateDefaultSinhalaInputMethod(method)
    }

    fun onSinhalaPhoneticToggled(enabled: Boolean) = runMutation {
        updateSinhalaPhoneticEnabled(enabled)
    }

    fun onSuggestionsToggled(enabled: Boolean) = runMutation {
        updateSuggestionsEnabled(enabled)
    }

    fun onRememberLastLanguageToggled(enabled: Boolean) = runMutation {
        updateRememberLastLanguage(enabled)
    }

    fun onPhoneticCommitTopSuggestionToggled(enabled: Boolean) = runMutation {
        updatePhoneticCommitTopSuggestionOnSpace(enabled)
    }

    fun onRememberSelectedThemeToggled(enabled: Boolean) = runMutation {
        updateRememberSelectedTheme(enabled)
    }

    fun onGlobalBackgroundImagePicked(uriString: String) {
        viewModelScope.launch {
            val previousPath = _uiState.value.preferences.customBackgroundImagePath
            when (val res = backgroundImageImporter.importFromUri(uriString)) {
                is AppResult.Success -> {
                    if (previousPath != null && previousPath != res.value) {
                        backgroundImageImporter.deleteImportedImage(previousPath)
                    }
                    updateCustomBackgroundImage(
                        path = res.value,
                        overlayAlpha = _uiState.value.preferences.customBackgroundOverlayAlpha,
                    )
                    _uiState.update { it.copy(statusMessage = "Keyboard wallpaper updated", errorMessage = null) }
                }
                is AppResult.Failure -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun onBackgroundOverlayAlphaChanged(alpha: Float) = runMutation {
        updateCustomBackgroundImage(
            path = _uiState.value.preferences.customBackgroundImagePath,
            overlayAlpha = alpha,
        )
    }

    fun onClearGlobalBackgroundImage() {
        val prev = _uiState.value.preferences.customBackgroundImagePath
        viewModelScope.launch {
            backgroundImageImporter.deleteImportedImage(prev)
            updateCustomBackgroundImage(null, 0.55f)
            _uiState.update { it.copy(statusMessage = "Background image cleared", errorMessage = null) }
        }
    }

    fun onAiSuggestionsToggled(enabled: Boolean) = runMutation {
        setAiSuggestionsEnabled(enabled)
    }

    fun onNextWordPredictionToggled(enabled: Boolean) = runMutation {
        setNextWordPredictionEnabled(enabled)
    }

    fun onGrammarAssistanceToggled(enabled: Boolean) = runMutation {
        setGrammarAssistanceEnabled(enabled)
    }

    fun onSentenceImprovementToggled(enabled: Boolean) = runMutation {
        setSentenceImprovementEnabled(enabled)
    }

    fun onAiAutocorrectionToggled(enabled: Boolean) = runMutation {
        setAiAutocorrectionEnabled(enabled)
    }

    fun onAutocorrectionLevelSelected(level: AutocorrectionLevel) = runMutation {
        setAutocorrectionLevel(level)
    }

    fun onSuggestionCountChanged(count: Int) = runMutation {
        setSuggestionCount(count)
    }

    fun onAllowRemoteAiProcessingToggled(allowed: Boolean) = runMutation {
        setAllowRemoteAiProcessing(allowed)
    }

    fun onDisableRemoteForSensitiveContextsToggled(disabled: Boolean) = runMutation {
        setDisableRemoteForSensitiveContexts(disabled)
    }

    fun onClearSuggestionCache() {
        suggestionRepository.clearCache()
        _uiState.update { it.copy(statusMessage = "Suggestion cache cleared", errorMessage = null) }
    }

    fun onVoiceTypingToggled(enabled: Boolean) = runMutation {
        setVoiceTypingEnabled(enabled)
    }

    fun onVoiceLanguageSelected(preference: VoiceLanguagePreference) = runMutation {
        setVoiceLanguagePreference(preference)
    }

    fun onVoicePartialResultsToggled(enabled: Boolean) = runMutation {
        setVoiceShowPartialResults(enabled)
    }

    fun onVoiceAutoInsertToggled(enabled: Boolean) = runMutation {
        setVoiceAutoInsertFinal(enabled)
    }

    fun onVoiceStopBehaviorSelected(behavior: VoiceStopBehavior) = runMutation {
        setVoiceStopBehavior(behavior)
    }

    fun onVoiceAutoCapitalizationToggled(enabled: Boolean) = runMutation {
        setVoiceAutoCapitalization(enabled)
    }

    fun onVoiceAutoPunctuationToggled(enabled: Boolean) = runMutation {
        setVoiceAutoPunctuation(enabled)
    }

    fun onVoicePreferOfflineToggled(preferOffline: Boolean) = runMutation {
        setVoicePreferOffline(preferOffline)
    }

    fun onClipboardHistoryToggled(enabled: Boolean) = runMutation {
        setClipboardHistoryEnabled(enabled)
    }

    fun onClipboardCapturePausedToggled(paused: Boolean) = runMutation {
        setClipboardCapturePaused(paused)
    }

    fun onClipboardMaxHistorySelected(maxItems: Int) = runMutation {
        setClipboardMaxHistoryItems(maxItems)
    }

    fun onClipboardAutoCleanupDaysSelected(days: Int) = runMutation {
        setClipboardAutoCleanupDays(days)
    }

    fun onClipboardExcludeSensitiveToggled(exclude: Boolean) = runMutation {
        setClipboardExcludeSensitive(exclude)
    }

    fun onClipboardClearOnDisableToggled(clearOnDisable: Boolean) = runMutation {
        setClipboardClearOnDisable(clearOnDisable)
    }

    fun onClipboardViewDensitySelected(density: ClipboardViewDensity) = runMutation {
        setClipboardViewDensity(density)
    }

    fun onClipboardShowTimestampsToggled(show: Boolean) = runMutation {
        setClipboardShowTimestamps(show)
    }

    fun onClipboardShowPinnedFirstToggled(showPinnedFirst: Boolean) = runMutation {
        setClipboardShowPinnedFirst(showPinnedFirst)
    }

    fun onClearClipboardHistory(includePinned: Boolean) {
        if (includePinned) {
            clipboardManager.clearAllHistoryIncludingPinned()
        } else {
            clipboardManager.confirmClearHistory(preservePinned = true)
        }
        _uiState.update {
            it.copy(
                statusMessage = if (includePinned) {
                    "All clipboard history cleared"
                } else {
                    "Recent clipboard history cleared (pinned kept)"
                },
                errorMessage = null,
            )
        }
    }

    fun onDefaultEmojiSkinToneSelected(skinTone: EmojiSkinTonePreference) = runMutation {
        setDefaultEmojiSkinTone(skinTone)
    }

    fun onMediaShowRecentEmojisToggled(show: Boolean) = runMutation {
        setMediaShowRecentEmojis(show)
    }

    fun onClearRecentEmojis() {
        mediaManager.clearRecentEmojis()
        _uiState.update { it.copy(statusMessage = "Recent emojis cleared", errorMessage = null) }
    }

    fun onMediaGifSearchToggled(enabled: Boolean) = runMutation {
        setMediaGifSearchEnabled(enabled)
    }

    fun onMediaGifProviderSelected(provider: GifProviderOption) = runMutation {
        setMediaGifProvider(provider)
    }

    fun onMediaGifApiKeySaved(apiKey: String) = runMutation {
        setMediaGifApiKey(apiKey.trim())
    }

    fun onMediaGifProxyBaseUrlSaved(url: String) = runMutation {
        setMediaGifProxyBaseUrl(url.trim())
    }

    fun onClearGifCache() {
        viewModelScope.launch {
            mediaManager.clearGifCache()
            _uiState.update { it.copy(statusMessage = "GIF thumbnail & media cache cleared", errorMessage = null) }
        }
    }

    fun onToggleStickerPackEnabled(packId: String, enabled: Boolean) {
        val current = _uiState.value.preferences.mediaDisabledStickerPackIds
        val updated = if (enabled) current - packId else current + packId
        runMutation { setMediaDisabledStickerPackIds(updated) }
    }

    fun onCustomStickerPicked(uriString: String, displayName: String = "Custom Sticker") {
        viewModelScope.launch {
            val imported = stickerRenderer.importCustomStickerFromUri(uriString, displayName)
            if (imported == null) {
                _uiState.update {
                    it.copy(errorMessage = "Unable to import selected image as sticker (max 1 MB PNG).")
                }
                return@launch
            }
            stickerRepository.saveImportedSticker(imported)
            _uiState.update {
                it.copy(statusMessage = "Added custom sticker \"${imported.displayName}\"", errorMessage = null)
            }
        }
    }

    fun onRemoveCustomSticker(sticker: Sticker) {
        viewModelScope.launch {
            stickerRepository.removeImportedSticker(sticker.id)
            val file = File(sticker.localFilePath)
            if (file.exists() && mediaCacheManager.isPathInsideApprovedRoots(file)) {
                runCatching { file.delete() }
            }
            _uiState.update {
                it.copy(statusMessage = "Removed sticker \"${sticker.displayName}\"", errorMessage = null)
            }
        }
    }

    fun onClearRecentStickers() {
        mediaManager.clearRecentStickers()
        _uiState.update { it.copy(statusMessage = "Recent stickers cleared", errorMessage = null) }
    }

    fun onRestoreAllDefaults() {
        val prev = _uiState.value.preferences.customBackgroundImagePath
        viewModelScope.launch {
            backgroundImageImporter.deleteImportedImage(prev)
            when (val res = resetCustomizationToDefaults()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(statusMessage = "Restored default settings and theme", errorMessage = null)
                }
                is AppResult.Failure -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    private fun runMutation(block: suspend () -> AppResult<Unit>) {
        viewModelScope.launch {
            when (val result = block()) {
                is AppResult.Success -> _uiState.update { it.copy(errorMessage = null) }
                is AppResult.Failure -> _uiState.update { it.copy(errorMessage = result.message) }
            }
        }
    }
}
