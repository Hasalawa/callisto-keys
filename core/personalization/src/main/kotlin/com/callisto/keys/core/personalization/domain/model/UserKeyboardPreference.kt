package com.callisto.keys.core.personalization.domain.model

import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.FontScalePreset
import com.callisto.keys.domain.model.KeySizePreset
import com.callisto.keys.domain.model.KeySpacingPreset
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode

/**
 * Individual keyboard settings that users can reset independently without clearing unrelated state.
 */
enum class ResettablePreference(val displayName: String) {
    DEFAULT_LANGUAGE("Default language"),
    KEYBOARD_HEIGHT("Keyboard height"),
    KEY_SIZE("Key size"),
    KEY_SPACING("Key spacing"),
    FONT_SCALE("Font scale"),
    HAPTIC("Haptic feedback"),
    SOUND("Key sound"),
    AUTOCORRECTION("Autocorrection"),
    SWIPE_TYPING("Swipe typing"),
    SUGGESTION_BAR("Suggestion bar"),
}

/**
 * Scoped deletion targets allowing granular control over stored personalization data.
 */
enum class PersonalizationResetScope {
    RANKING_ONLY,
    TYPING_STATS_ONLY,
    RECOMMENDATIONS_ONLY,
    PERSONAL_DICTIONARY_ONLY,
    ALL_PERSONALIZATION,
}

/**
 * Read-only summary of active explicit user keyboard preferences.
 */
data class UserKeyboardPreference(
    val preferredLanguage: LanguageMode,
    val heightPreset: KeyboardHeightPreset,
    val effectiveHeightDp: Int,
    val keySizePreset: KeySizePreset,
    val keySpacingPreset: KeySpacingPreset,
    val fontScalePreset: FontScalePreset,
    val hapticEnabled: Boolean,
    val soundEnabled: Boolean,
    val suggestionsEnabled: Boolean,
    val autocorrectionLevel: AutocorrectionLevel,
    val swipeTypingEnabled: Boolean,
    val selectedThemeId: String,
) {
    companion object {
        fun fromPreferences(preferences: KeyboardPreferences): UserKeyboardPreference =
            UserKeyboardPreference(
                preferredLanguage = preferences.defaultLanguageMode,
                heightPreset = preferences.heightPreset,
                effectiveHeightDp = preferences.effectiveHeightDp,
                keySizePreset = preferences.keySizePreset,
                keySpacingPreset = preferences.keySpacingPreset,
                fontScalePreset = preferences.fontScalePreset,
                hapticEnabled = preferences.hapticEnabled,
                soundEnabled = preferences.soundEnabled,
                suggestionsEnabled = preferences.suggestionsEnabled,
                autocorrectionLevel = preferences.autocorrectionLevel,
                swipeTypingEnabled = preferences.swipeTypingEnabled,
                selectedThemeId = preferences.selectedThemeId,
            )
    }
}
