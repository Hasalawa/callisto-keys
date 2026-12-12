package com.callisto.keys.domain.model

/**
 * Configurable portrait keyboard height presets in density-independent pixels (dp).
 */
enum class KeyboardHeightPreset(
    val displayName: String,
    val keyboardBodyHeightDp: Int,
) {
    COMPACT(displayName = "Compact", keyboardBodyHeightDp = 200),
    NORMAL(displayName = "Normal", keyboardBodyHeightDp = 228),
    COMFORTABLE(displayName = "Comfortable", keyboardBodyHeightDp = 256),
    TALL(displayName = "Tall", keyboardBodyHeightDp = 284),
    ;

    companion object {
        fun fromName(value: String?): KeyboardHeightPreset =
            entries.firstOrNull { it.name == value } ?: NORMAL
    }
}

/**
 * Default alphabet keyboard layout supported in Phase 1.
 */
enum class DefaultKeyboardLayout(val displayName: String) {
    QWERTY_US(displayName = "QWERTY (English US)"),
    ;

    companion object {
        fun fromName(value: String?): DefaultKeyboardLayout =
            entries.firstOrNull { it.name == value } ?: QWERTY_US
    }
}

/**
 * Visual theme options for Callisto Keys.
 */
enum class KeyboardThemeMode(
    val displayName: String,
    val description: String,
) {
    CALLISTO_GRAPHITE(
        displayName = "Callisto Graphite",
        description = "Deep charcoal surfaces with electric-blue accents",
    ),
    CALLISTO_OBSIDIAN_HIGH_CONTRAST(
        displayName = "Obsidian High-Contrast",
        description = "Maximum contrast key surfaces for sharp legibility",
    ),
    ;

    companion object {
        fun fromName(value: String?): KeyboardThemeMode =
            entries.firstOrNull { it.name == value } ?: CALLISTO_GRAPHITE
    }
}

/**
 * Active typing language and Sinhala input strategy for Callisto Keys.
 */
enum class LanguageMode(
    val languageTag: String,
    val compactLabel: String,
    val displayName: String,
) {
    ENGLISH(
        languageTag = "en-US",
        compactLabel = "EN",
        displayName = "English (QWERTY)",
    ),
    SINHALA_DIRECT(
        languageTag = "si-LK-direct",
        compactLabel = "සිං",
        displayName = "Sinhala Direct",
    ),
    SINHALA_PHONETIC(
        languageTag = "si-LK-phonetic",
        compactLabel = "සිං Ph",
        displayName = "Sinhala Phonetic",
    ),
    ;

    val isSinhala: Boolean
        get() = this != ENGLISH

    fun next(phoneticEnabled: Boolean): LanguageMode = when (this) {
        ENGLISH -> if (phoneticEnabled) SINHALA_PHONETIC else SINHALA_DIRECT
        SINHALA_PHONETIC -> SINHALA_DIRECT
        SINHALA_DIRECT -> ENGLISH
    }

    companion object {
        fun fromName(value: String?): LanguageMode =
            entries.firstOrNull { it.name == value } ?: ENGLISH
    }
}

/**
 * Preferred Sinhala input strategy when switching into Sinhala typing.
 */
enum class SinhalaInputMethod(val displayName: String) {
    DIRECT(displayName = "Sinhala Direct (Unicode Layout)"),
    PHONETIC(displayName = "Sinhala Phonetic (Singlish)"),
    ;

    fun toLanguageMode(): LanguageMode = when (this) {
        DIRECT -> LanguageMode.SINHALA_DIRECT
        PHONETIC -> LanguageMode.SINHALA_PHONETIC
    }

    companion object {
        fun fromName(value: String?): SinhalaInputMethod =
            entries.firstOrNull { it.name == value } ?: PHONETIC
    }
}

/**
 * Complete local user preferences for Callisto Keys.
 */
data class KeyboardPreferences(
    val soundEnabled: Boolean = false,
    val hapticEnabled: Boolean = true,
    val heightPreset: KeyboardHeightPreset = KeyboardHeightPreset.NORMAL,
    val defaultLayout: DefaultKeyboardLayout = DefaultKeyboardLayout.QWERTY_US,
    val themeMode: KeyboardThemeMode = KeyboardThemeMode.CALLISTO_GRAPHITE,
    val onboardingCompleted: Boolean = false,
    val defaultLanguageMode: LanguageMode = LanguageMode.ENGLISH,
    val defaultSinhalaInputMethod: SinhalaInputMethod = SinhalaInputMethod.PHONETIC,
    val sinhalaPhoneticEnabled: Boolean = true,
    val suggestionsEnabled: Boolean = true,
    val rememberLastLanguage: Boolean = true,
    val lastUsedLanguageMode: LanguageMode = LanguageMode.ENGLISH,
    val phoneticCommitTopSuggestionOnSpace: Boolean = false,
) {
    /**
     * Resolves the initial [LanguageMode] when a new non-password input session starts.
     */
    fun resolveInitialLanguageMode(): LanguageMode {
        val candidate = if (rememberLastLanguage) lastUsedLanguageMode else defaultLanguageMode
        return if (!sinhalaPhoneticEnabled && candidate == LanguageMode.SINHALA_PHONETIC) {
            LanguageMode.SINHALA_DIRECT
        } else {
            candidate
        }
    }
}

/**
 * Represents whether Callisto Keys is enabled in Android Settings and selected as the active IME.
 */
data class ImeActivationState(
    val isEnabled: Boolean,
    val isSelected: Boolean,
) {
    val isFullyReady: Boolean
        get() = isEnabled && isSelected
}
