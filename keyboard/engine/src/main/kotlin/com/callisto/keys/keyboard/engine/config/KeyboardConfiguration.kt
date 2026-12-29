package com.callisto.keys.keyboard.engine.config

import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.FontScalePreset
import com.callisto.keys.domain.model.HapticStrength
import com.callisto.keys.domain.model.KeyShapePreset
import com.callisto.keys.domain.model.KeySizePreset
import com.callisto.keys.domain.model.KeySpacingPreset
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.model.SinhalaInputMethod
import com.callisto.keys.domain.model.SoundLevel
import com.callisto.keys.domain.model.SwipeSensitivity
import com.callisto.keys.domain.model.SwipeSmoothingLevel
import com.callisto.keys.domain.model.VoiceLanguagePreference

/**
 * Engine configuration derived from user preferences and validated explicitly before use.
 */
data class KeyboardConfiguration(
    val heightPreset: KeyboardHeightPreset = KeyboardHeightPreset.NORMAL,
    val defaultLayout: DefaultKeyboardLayout = DefaultKeyboardLayout.QWERTY_US,
    val soundEnabled: Boolean = false,
    val hapticEnabled: Boolean = true,
    val doubleTapShiftWindowMs: Long = 350L,
    val longPressDelayMs: Long = 400L,
    val repeatInitialDelayMs: Long = 400L,
    val repeatIntervalMs: Long = 55L,
    val cursorSwipeStepDp: Float = 16f,
    val defaultLanguageMode: LanguageMode = LanguageMode.ENGLISH,
    val defaultSinhalaInputMethod: SinhalaInputMethod = SinhalaInputMethod.PHONETIC,
    val sinhalaPhoneticEnabled: Boolean = true,
    val suggestionsEnabled: Boolean = true,
    val rememberLastLanguage: Boolean = true,
    val lastUsedLanguageMode: LanguageMode = LanguageMode.ENGLISH,
    val phoneticCommitTopSuggestionOnSpace: Boolean = false,
    val customHeightDp: Int? = null,
    val keySizePreset: KeySizePreset = KeySizePreset.MEDIUM,
    val keySpacingPreset: KeySpacingPreset = KeySpacingPreset.NORMAL,
    val keyboardWidthPercent: Int = 100,
    val keyShapePreset: KeyShapePreset = KeyShapePreset.ROUNDED,
    val fontScalePreset: FontScalePreset = FontScalePreset.MEDIUM,
    val keyPressPreviewEnabled: Boolean = true,
    val fallingFlowersEnabled: Boolean = true,
    val fallingHeartsEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    val soundLevel: SoundLevel = SoundLevel.OFF,
    val aiSuggestionsEnabled: Boolean = true,
    val nextWordPredictionEnabled: Boolean = true,
    val grammarAssistanceEnabled: Boolean = true,
    val sentenceImprovementEnabled: Boolean = true,
    val aiAutocorrectionEnabled: Boolean = false,
    val autocorrectionLevel: AutocorrectionLevel = AutocorrectionLevel.CONSERVATIVE,
    val suggestionCount: Int = 3,
    val allowRemoteAiProcessing: Boolean = false,
    val disableRemoteForSensitiveContexts: Boolean = true,
    val voiceTypingEnabled: Boolean = true,
    val voiceLanguagePreference: VoiceLanguagePreference = VoiceLanguagePreference.DEVICE_DEFAULT,
    val clipboardHistoryEnabled: Boolean = true,
    val swipeTypingEnabled: Boolean = true,
    val swipeTrailEnabled: Boolean = true,
    val swipeSensitivity: SwipeSensitivity = SwipeSensitivity.MEDIUM,
    val swipeMinDistanceDp: Int = 36,
    val swipeSmoothingLevel: SwipeSmoothingLevel = SwipeSmoothingLevel.MEDIUM,
    val swipeCandidateCount: Int = 3,
    val swipeAutoInsertEnabled: Boolean = true,
    val swipeEnglishEnabled: Boolean = true,
    val swipeSinhalaExperimentalEnabled: Boolean = false,
    val personalizationEnabled: Boolean = true,
    val personalizedSuggestionsEnabled: Boolean = true,
    val learnAcceptedSuggestions: Boolean = true,
    val learnFromCorrections: Boolean = true,
    val languagePreferenceAssistanceEnabled: Boolean = true,
    val adaptiveRecommendationsEnabled: Boolean = true,
    val personalizedEmojiOrderingEnabled: Boolean = true,
    val preferredEmojiCategory: String = "SMILEYS_EMOTION",
) {
    fun toPreferences(): KeyboardPreferences = KeyboardPreferences(
        soundEnabled = soundEnabled,
        hapticEnabled = hapticEnabled,
        heightPreset = heightPreset,
        defaultLayout = defaultLayout,
        defaultLanguageMode = defaultLanguageMode,
        defaultSinhalaInputMethod = defaultSinhalaInputMethod,
        sinhalaPhoneticEnabled = sinhalaPhoneticEnabled,
        suggestionsEnabled = suggestionsEnabled,
        rememberLastLanguage = rememberLastLanguage,
        lastUsedLanguageMode = lastUsedLanguageMode,
        phoneticCommitTopSuggestionOnSpace = phoneticCommitTopSuggestionOnSpace,
        customHeightDp = customHeightDp,
        keySizePreset = keySizePreset,
        keySpacingPreset = keySpacingPreset,
        keyboardWidthPercent = keyboardWidthPercent,
        keyShapePreset = keyShapePreset,
        fontScalePreset = fontScalePreset,
        keyPressPreviewEnabled = keyPressPreviewEnabled,
        fallingFlowersEnabled = fallingFlowersEnabled,
        fallingHeartsEnabled = fallingHeartsEnabled,
        hapticStrength = hapticStrength,
        soundLevel = soundLevel,
        aiSuggestionsEnabled = aiSuggestionsEnabled,
        nextWordPredictionEnabled = nextWordPredictionEnabled,
        grammarAssistanceEnabled = grammarAssistanceEnabled,
        sentenceImprovementEnabled = sentenceImprovementEnabled,
        aiAutocorrectionEnabled = aiAutocorrectionEnabled,
        autocorrectionLevel = autocorrectionLevel,
        suggestionCount = suggestionCount.coerceIn(1, 5),
        allowRemoteAiProcessing = allowRemoteAiProcessing,
        disableRemoteForSensitiveContexts = disableRemoteForSensitiveContexts,
        voiceTypingEnabled = voiceTypingEnabled,
        voiceLanguagePreference = voiceLanguagePreference,
        clipboardHistoryEnabled = clipboardHistoryEnabled,
        swipeTypingEnabled = swipeTypingEnabled,
        swipeTrailEnabled = swipeTrailEnabled,
        swipeSensitivity = swipeSensitivity,
        swipeMinDistanceDp = swipeMinDistanceDp.coerceIn(20, 64),
        swipeSmoothingLevel = swipeSmoothingLevel,
        swipeCandidateCount = swipeCandidateCount.coerceIn(1, 5),
        swipeAutoInsertEnabled = swipeAutoInsertEnabled,
        swipeEnglishEnabled = swipeEnglishEnabled,
        swipeSinhalaExperimentalEnabled = swipeSinhalaExperimentalEnabled,
        personalizationEnabled = personalizationEnabled,
        personalizedSuggestionsEnabled = personalizedSuggestionsEnabled,
        learnAcceptedSuggestions = learnAcceptedSuggestions,
        learnFromCorrections = learnFromCorrections,
        languagePreferenceAssistanceEnabled = languagePreferenceAssistanceEnabled,
        adaptiveRecommendationsEnabled = adaptiveRecommendationsEnabled,
        personalizedEmojiOrderingEnabled = personalizedEmojiOrderingEnabled,
        preferredEmojiCategory = preferredEmojiCategory,
    )
    val effectiveHeightDp: Int
        get() = (customHeightDp ?: heightPreset.keyboardBodyHeightDp).coerceIn(180, 320)

    fun resolveInitialLanguageMode(): LanguageMode {
        val candidate = if (rememberLastLanguage) lastUsedLanguageMode else defaultLanguageMode
        return if (!sinhalaPhoneticEnabled && candidate == LanguageMode.SINHALA_PHONETIC) {
            LanguageMode.SINHALA_DIRECT
        } else {
            candidate
        }
    }

    /**
     * Validates configuration bounds to protect rendering and touch timing invariants.
     */
    fun validate(): Result<KeyboardConfiguration> = runCatching {
        require(heightPreset.keyboardBodyHeightDp in 160..360) {
            "Keyboard height must be between 160dp and 360dp"
        }
        customHeightDp?.let { custom ->
            require(custom in 180..320) {
                "Custom keyboard height must be between 180dp and 320dp"
            }
        }
        require(keyboardWidthPercent in 85..100) {
            "Keyboard width must be between 85% and 100%"
        }
        require(doubleTapShiftWindowMs in 100L..1000L) {
            "Double-tap shift window must be within 100..1000ms"
        }
        require(longPressDelayMs in 150L..1500L) {
            "Long-press delay must be within 150..1500ms"
        }
        require(repeatInitialDelayMs >= 150L && repeatIntervalMs in 20L..250L) {
            "Invalid key repeat timing configuration"
        }
        require(cursorSwipeStepDp in 6f..48f) {
            "Cursor swipe step must be within 6dp..48dp"
        }
        require(suggestionCount in 1..5) {
            "Suggestion count must be between 1 and 5"
        }
        require(swipeMinDistanceDp in 20..64) {
            "Swipe minimum distance must be between 20dp and 64dp"
        }
        require(swipeCandidateCount in 1..5) {
            "Swipe candidate count must be between 1 and 5"
        }
        this
    }
}
