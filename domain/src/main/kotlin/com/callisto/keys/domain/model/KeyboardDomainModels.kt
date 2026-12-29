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
 * Relative keycap sizing preset balancing compact layouts with comfortable tap targets.
 */
enum class KeySizePreset(val displayName: String, val scaleFactor: Float) {
    SMALL(displayName = "Small", scaleFactor = 0.90f),
    MEDIUM(displayName = "Medium", scaleFactor = 1.00f),
    LARGE(displayName = "Large", scaleFactor = 1.08f),
    ;

    companion object {
        fun fromName(value: String?): KeySizePreset =
            entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

/**
 * Horizontal and vertical gap preset between adjacent keycaps.
 */
enum class KeySpacingPreset(val displayName: String, val gapMultiplier: Float) {
    COMPACT(displayName = "Compact", gapMultiplier = 0.75f),
    NORMAL(displayName = "Normal", gapMultiplier = 1.00f),
    WIDE(displayName = "Wide", gapMultiplier = 1.35f),
    ;

    companion object {
        fun fromName(value: String?): KeySpacingPreset =
            entries.firstOrNull { it.name == value } ?: NORMAL
    }
}

/**
 * Visual corner geometry preset applied to keyboard tiles.
 */
enum class KeyShapePreset(val displayName: String, val cornerRadiusDp: Float) {
    SQUARED(displayName = "Squared", cornerRadiusDp = 2f),
    SOFT_ROUNDED(displayName = "Soft", cornerRadiusDp = 6f),
    ROUNDED(displayName = "Rounded", cornerRadiusDp = 10f),
    ;

    companion object {
        fun fromName(value: String?): KeyShapePreset =
            entries.firstOrNull { it.name == value } ?: ROUNDED
    }
}

/**
 * Font size multiplier for keycap labels across English and Sinhala layouts.
 */
enum class FontScalePreset(val displayName: String, val scaleFactor: Float) {
    SMALL(displayName = "Small", scaleFactor = 0.90f),
    MEDIUM(displayName = "Medium", scaleFactor = 1.00f),
    LARGE(displayName = "Large", scaleFactor = 1.15f),
    ;

    companion object {
        fun fromName(value: String?): FontScalePreset =
            entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

/**
 * Tactile feedback strength applied to key interactions.
 */
enum class HapticStrength(val displayName: String) {
    OFF(displayName = "Off"),
    LIGHT(displayName = "Light"),
    MEDIUM(displayName = "Medium"),
    STRONG(displayName = "Strong"),
    ;

    companion object {
        fun fromName(value: String?): HapticStrength =
            entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

/**
 * Keypress audio volume preset routed through Android AudioManager.
 */
enum class SoundLevel(val displayName: String, val volume: Float) {
    OFF(displayName = "Off", volume = 0f),
    LOW(displayName = "Low", volume = 0.25f),
    MEDIUM(displayName = "Medium", volume = 0.60f),
    HIGH(displayName = "High", volume = 1.00f),
    ;

    companion object {
        fun fromName(value: String?): SoundLevel =
            entries.firstOrNull { it.name == value } ?: OFF
    }
}

/**
 * Autocorrection aggressiveness level controlled by the user.
 */
enum class AutocorrectionLevel(
    val displayName: String,
    val description: String,
) {
    OFF(
        displayName = "Off",
        description = "Never rewrite typed words automatically.",
    ),
    CONSERVATIVE(
        displayName = "Conservative",
        description = "Highlight probable spelling fixes as selectable suggestions.",
    ),
    BALANCED(
        displayName = "Balanced",
        description = "Apply high-confidence spelling fixes on space with instant Backspace undo.",
    ),
    ;

    companion object {
        fun fromName(value: String?): AutocorrectionLevel =
            entries.firstOrNull { it.name == value } ?: CONSERVATIVE
    }
}

/**
 * Preferred speech recognition language option for Phase 6 voice typing.
 */
enum class VoiceLanguagePreference(
    val displayName: String,
    val shortLabel: String,
    val bcp47Tag: String,
) {
    SINHALA(
        displayName = "Sinhala",
        shortLabel = "සිං",
        bcp47Tag = "si-LK",
    ),
    ENGLISH_US(
        displayName = "English (US)",
        shortLabel = "EN-US",
        bcp47Tag = "en-US",
    ),
    ENGLISH_UK(
        displayName = "English (UK)",
        shortLabel = "EN-GB",
        bcp47Tag = "en-GB",
    ),
    DEVICE_DEFAULT(
        displayName = "Device Default",
        shortLabel = "Sys",
        bcp47Tag = "",
    ),
    AUTO(
        displayName = "Auto (Where Supported)",
        shortLabel = "Auto",
        bcp47Tag = "auto",
    ),
    ;

    fun next(): VoiceLanguagePreference {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun fromName(value: String?): VoiceLanguagePreference =
            entries.firstOrNull { it.name == value } ?: DEVICE_DEFAULT
    }
}

/**
 * Controls whether voice listening stops automatically after silence or stays open until tapped.
 */
enum class VoiceStopBehavior(val displayName: String) {
    AUTO_SILENCE("Auto stop on silence"),
    MANUAL_STOP("Keep listening until stopped"),
    ;

    companion object {
        fun fromName(value: String?): VoiceStopBehavior =
            entries.firstOrNull { it.name == value } ?: AUTO_SILENCE
    }
}

/**
 * Controls card padding and spacing inside the keyboard clipboard panel.
 */
enum class ClipboardViewDensity(val displayName: String) {
    COMPACT("Compact"),
    COMFORTABLE("Comfortable"),
    ;

    companion object {
        fun fromName(value: String?): ClipboardViewDensity =
            entries.firstOrNull { it.name == value } ?: COMFORTABLE
    }
}

/**
 * Fitzpatrick Unicode skin tone modifier preference for Phase 8 emoji selection.
 */
enum class EmojiSkinTonePreference(
    val displayName: String,
    val modifier: String,
    val swatch: String,
) {
    DEFAULT(displayName = "Default", modifier = "", swatch = "👋"),
    LIGHT(displayName = "Light", modifier = "\uD83C\uDFFB", swatch = "👋🏻"),
    MEDIUM_LIGHT(displayName = "Medium-Light", modifier = "\uD83C\uDFFC", swatch = "👋🏼"),
    MEDIUM(displayName = "Medium", modifier = "\uD83C\uDFFD", swatch = "👋🏽"),
    MEDIUM_DARK(displayName = "Medium-Dark", modifier = "\uD83C\uDFFE", swatch = "👋🏾"),
    DARK(displayName = "Dark", modifier = "\uD83C\uDFFF", swatch = "👋🏿"),
    ;

    companion object {
        fun fromName(value: String?): EmojiSkinTonePreference =
            entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}

/**
 * Configurable GIF search backend option (zero API secrets stored in the client APK).
 */
enum class GifProviderOption(val displayName: String) {
    DISABLED("Off"),
    TENOR("Tenor (Built-in / Key)"),
    GIPHY("GIPHY (Built-in / Key)"),
    CUSTOM_PROXY("Custom HTTPS Proxy"),
    ;

    companion object {
        fun fromName(value: String?): GifProviderOption =
            entries.firstOrNull { it.name == value } ?: TENOR
    }
}

/**
 * Sensitivity preset governing swipe activation distance and key-proximity radius.
 */
enum class SwipeSensitivity(
    val displayName: String,
    val distanceMultiplier: Float,
    val proximityRadiusBonus: Float,
) {
    LOW("Low", distanceMultiplier = 1.25f, proximityRadiusBonus = -0.15f),
    MEDIUM("Medium", distanceMultiplier = 1.0f, proximityRadiusBonus = 0.0f),
    HIGH("High", distanceMultiplier = 0.78f, proximityRadiusBonus = 0.25f),
    ;

    companion object {
        fun fromName(value: String?): SwipeSensitivity =
            entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

/**
 * Smoothing preset controlling moving-average passes applied to raw swipe paths.
 */
enum class SwipeSmoothingLevel(
    val displayName: String,
    val passes: Int,
) {
    LOW("Low", passes = 0),
    MEDIUM("Medium", passes = 1),
    HIGH("High", passes = 2),
    ;

    companion object {
        fun fromName(value: String?): SwipeSmoothingLevel =
            entries.firstOrNull { it.name == value } ?: MEDIUM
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
    val selectedThemeId: String = "callisto_midnight",
    val rememberSelectedTheme: Boolean = true,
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
    val customBackgroundImagePath: String? = null,
    val customBackgroundOverlayAlpha: Float = 0.55f,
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
    val voiceShowPartialResults: Boolean = true,
    val voiceAutoInsertFinal: Boolean = true,
    val voiceStopBehavior: VoiceStopBehavior = VoiceStopBehavior.AUTO_SILENCE,
    val voiceAutoCapitalization: Boolean = true,
    val voiceAutoPunctuation: Boolean = true,
    val voicePreferOffline: Boolean = false,
    val clipboardHistoryEnabled: Boolean = true,
    val clipboardCapturePaused: Boolean = false,
    val clipboardMaxHistoryItems: Int = 100,
    val clipboardAutoCleanupDays: Int = 7,
    val clipboardExcludeSensitive: Boolean = true,
    val clipboardClearOnDisable: Boolean = false,
    val clipboardViewDensity: ClipboardViewDensity = ClipboardViewDensity.COMFORTABLE,
    val clipboardShowTimestamps: Boolean = true,
    val clipboardShowPinnedFirst: Boolean = true,
    val defaultEmojiSkinTone: EmojiSkinTonePreference = EmojiSkinTonePreference.DEFAULT,
    val mediaGifSearchEnabled: Boolean = true,
    val mediaGifProvider: GifProviderOption = GifProviderOption.TENOR,
    val mediaGifApiKey: String = "",
    val mediaGifProxyBaseUrl: String = "",
    val mediaShowRecentEmojis: Boolean = true,
    val mediaDisabledStickerPackIds: Set<String> = emptySet(),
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
    val effectiveHeightDp: Int
        get() = (customHeightDp ?: heightPreset.keyboardBodyHeightDp).coerceIn(180, 320)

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
