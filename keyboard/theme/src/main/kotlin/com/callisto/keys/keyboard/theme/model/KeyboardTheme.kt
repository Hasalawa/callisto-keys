package com.callisto.keys.keyboard.theme.model

/**
 * High-level theme category used for Theme Store filtering and organization.
 */
enum class ThemeCategory(val displayName: String) {
    DARK("Dark"),
    LIGHT("Light"),
    MINIMAL("Minimal"),
    COLORFUL("Colorful"),
    CUSTOM("Custom"),
    ;

    companion object {
        fun fromName(value: String?): ThemeCategory =
            entries.firstOrNull { it.name == value } ?: DARK
    }
}

/**
 * Keyboard surface background rendering mode.
 */
enum class BackgroundStyleType(val displayName: String) {
    SOLID("Solid"),
    GRADIENT("Gradient"),
    PATTERN("Pattern"),
    IMAGE("Photo"),
    ;

    companion object {
        fun fromName(value: String?): BackgroundStyleType =
            entries.firstOrNull { it.name == value } ?: SOLID
    }
}

/**
 * Lightweight geometric canvas pattern overlaid on the keyboard background.
 */
enum class BackgroundPatternType(val displayName: String) {
    NONE("None"),
    DOT_GRID("Dot Grid"),
    DIAGONAL_LINES("Diagonal"),
    CARBON_WEAVE("Weave"),
    ;

    companion object {
        fun fromName(value: String?): BackgroundPatternType =
            entries.firstOrNull { it.name == value } ?: NONE
    }
}

/**
 * Immutable background configuration rendered behind the keyboard grid.
 */
data class ThemeBackgroundConfig(
    val type: BackgroundStyleType = BackgroundStyleType.SOLID,
    val gradientStartArgb: Int = 0xFF191D25.toInt(),
    val gradientEndArgb: Int = 0xFF111318.toInt(),
    val patternType: BackgroundPatternType = BackgroundPatternType.NONE,
    val imagePath: String? = null,
    val overlayAlpha: Float = 0.55f,
) {
    fun validate(): Result<ThemeBackgroundConfig> = runCatching {
        require(overlayAlpha in 0.10f..0.90f) {
            "Background overlay alpha must be within 0.10..0.90"
        }
        this
    }
}

/**
 * Immutable specification for a built-in or user-created Callisto Keys keyboard theme.
 */
data class KeyboardTheme(
    val id: String,
    val name: String,
    val description: String,
    val category: ThemeCategory,
    val keyboardBackground: Int,
    val keyBackground: Int,
    val keyBackgroundPressed: Int,
    val keyTextColor: Int,
    val secondaryTextColor: Int,
    val accentColor: Int,
    val specialKeyBackground: Int,
    val specialKeyTextColor: Int,
    val borderColor: Int,
    val keyCornerRadius: Float = 8f,
    val keySpacing: Float = 5f,
    val keyboardOpacity: Float = 1.0f,
    val keyElevation: Float = 1.5f,
    val fontScale: Float = 1.0f,
    val isPremium: Boolean = false,
    val isCustom: Boolean = false,
    val createdAt: Long = 0L,
    val isLightTheme: Boolean = false,
    val backgroundConfig: ThemeBackgroundConfig = ThemeBackgroundConfig(
        type = BackgroundStyleType.SOLID,
        gradientStartArgb = keyboardBackground,
        gradientEndArgb = keyboardBackground,
    ),
) {
    fun validate(): Result<KeyboardTheme> = runCatching {
        require(id.isNotBlank()) { "Theme id must not be blank" }
        require(name.trim().isNotEmpty()) { "Theme name must not be blank" }
        require(keyCornerRadius in 0f..20f) {
            "Key corner radius must be between 0dp and 20dp"
        }
        require(keySpacing in 2f..12f) {
            "Key spacing must be between 2dp and 12dp"
        }
        require(keyboardOpacity in 0.55f..1.0f) {
            "Keyboard opacity must be between 0.55 and 1.00"
        }
        require(keyElevation in 0f..8f) {
            "Key elevation must be between 0dp and 8dp"
        }
        require(fontScale in 0.80f..1.35f) {
            "Font scale must be between 0.80 and 1.35"
        }
        backgroundConfig.validate().getOrThrow()
        this
    }
}
