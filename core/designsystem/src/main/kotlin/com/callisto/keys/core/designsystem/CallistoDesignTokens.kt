package com.callisto.keys.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.keyboard.theme.model.BackgroundPatternType
import com.callisto.keys.keyboard.theme.model.BackgroundStyleType
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.KeyboardTheme

/**
 * Single source of truth for Callisto Keys "Premium Futuristic Minimalism" color tokens.
 * Both Compose screens and the custom View IME keyboard derive semantic tokens from [KeyboardTheme].
 */
object CallistoColorTokens {
    const val GRAPHITE_BACKGROUND = 0xFF111318.toInt()
    const val GRAPHITE_SURFACE = 0xFF191D25.toInt()
    const val GRAPHITE_TOOLBAR_SURFACE = 0xFF151820.toInt()
    const val GRAPHITE_KEY_STANDARD = 0xFF292F3A.toInt()
    const val GRAPHITE_KEY_FUNCTIONAL = 0xFF202530.toInt()
    const val GRAPHITE_KEY_PRESSED = 0xFF384152.toInt()
    const val GRAPHITE_ACCENT = 0xFF4C8DFF.toInt()
    const val GRAPHITE_ACCENT_PRESSED = 0xFF3A76E8.toInt()
    const val GRAPHITE_TEXT_PRIMARY = 0xFFF4F6FA.toInt()
    const val GRAPHITE_TEXT_SECONDARY = 0xFFA6AFBD.toInt()
    const val GRAPHITE_BORDER_SHADOW = 0xFF0B0D11.toInt()
    const val GRAPHITE_KEY_STROKE = 0xFF343B49.toInt()
    const val GRAPHITE_SUCCESS = 0xFF3DDC97.toInt()
    const val GRAPHITE_WARNING = 0xFFFFB547.toInt()
    const val GRAPHITE_ERROR = 0xFFFF6B6B.toInt()

    const val OBSIDIAN_BACKGROUND = 0xFF090B0E.toInt()
    const val OBSIDIAN_SURFACE = 0xFF10131A.toInt()
    const val OBSIDIAN_TOOLBAR_SURFACE = 0xFF0C0F14.toInt()
    const val OBSIDIAN_KEY_STANDARD = 0xFF222834.toInt()
    const val OBSIDIAN_KEY_FUNCTIONAL = 0xFF181D27.toInt()
    const val OBSIDIAN_KEY_PRESSED = 0xFF323B4D.toInt()
    const val OBSIDIAN_ACCENT = 0xFF669EFF.toInt()
    const val OBSIDIAN_ACCENT_PRESSED = 0xFF4C8DFF.toInt()
    const val OBSIDIAN_TEXT_PRIMARY = 0xFFFFFFFF.toInt()
    const val OBSIDIAN_TEXT_SECONDARY = 0xFFC7D0DF.toInt()
    const val OBSIDIAN_BORDER_SHADOW = 0xFF040507.toInt()
    const val OBSIDIAN_KEY_STROKE = 0xFF3C4659.toInt()
    const val OBSIDIAN_SUCCESS = 0xFF47E6A3.toInt()
    const val OBSIDIAN_WARNING = 0xFFFFC266.toInt()
    const val OBSIDIAN_ERROR = 0xFFFF7A7A.toInt()
}

/**
 * Immutable visual token bundle for the custom View IME renderer.
 */
data class KeyboardVisualTokens(
    val themeMode: KeyboardThemeMode,
    val keyboardBackgroundArgb: Int,
    val toolbarBackgroundArgb: Int,
    val standardKeyArgb: Int,
    val functionalKeyArgb: Int,
    val pressedKeyArgb: Int,
    val spacebarKeyArgb: Int,
    val accentArgb: Int,
    val accentPressedArgb: Int,
    val primaryTextArgb: Int,
    val secondaryTextArgb: Int,
    val keyShadowArgb: Int,
    val keyStrokeArgb: Int,
    val toolbarDividerArgb: Int,
    val secureBadgeArgb: Int,
    val keyCornerRadiusDp: Float = 8f,
    val keyHorizontalGapDp: Float = 5f,
    val keyVerticalGapDp: Float = 7f,
    val keyShadowDepthDp: Float = 1.5f,
    val toolbarHeightDp: Float = 38f,
    val primaryLabelSp: Float = 20f,
    val functionalLabelSp: Float = 14f,
    val secondaryHintSp: Float = 10f,
    val specialKeyTextArgb: Int = primaryTextArgb,
    val keyboardOpacity: Float = 1.0f,
    val fontScale: Float = 1.0f,
    val isLightTheme: Boolean = false,
    val backgroundType: BackgroundStyleType = BackgroundStyleType.SOLID,
    val gradientStartArgb: Int = keyboardBackgroundArgb,
    val gradientEndArgb: Int = keyboardBackgroundArgb,
    val patternType: BackgroundPatternType = BackgroundPatternType.NONE,
    val backgroundImagePath: String? = null,
    val backgroundOverlayAlpha: Float = 0.55f,
) {
    companion object {
        fun forTheme(mode: KeyboardThemeMode): KeyboardVisualTokens {
            val baseTheme = when (mode) {
                KeyboardThemeMode.CALLISTO_GRAPHITE -> BuiltInThemes.CallistoMidnight
                KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST -> BuiltInThemes.Obsidian
            }
            return fromKeyboardTheme(baseTheme)
        }

        fun fromKeyboardTheme(
            theme: KeyboardTheme,
            prefs: KeyboardPreferences = KeyboardPreferences(),
        ): KeyboardVisualTokens {
            val resolvedRadius = if (theme.isCustom) {
                theme.keyCornerRadius
            } else {
                prefs.keyShapePreset.cornerRadiusDp
            }
            val resolvedHGap = if (theme.isCustom) {
                theme.keySpacing
            } else {
                (5f * prefs.keySpacingPreset.gapMultiplier).coerceIn(2f, 12f)
            }
            val resolvedVGap = (resolvedHGap * 1.35f).coerceIn(3f, 14f)
            val resolvedFontScale = if (theme.isCustom) {
                theme.fontScale
            } else {
                prefs.fontScalePreset.scaleFactor
            }

            val toolbarSurface = if (theme.isLightTheme) {
                ColorUtils.blendARGB(theme.keyboardBackground, 0xFF000000.toInt(), 0.05f)
            } else {
                ColorUtils.blendARGB(theme.keyboardBackground, 0xFF000000.toInt(), 0.20f)
            }
            val accentPressed = ColorUtils.blendARGB(theme.accentColor, 0xFF000000.toInt(), 0.22f)
            val shadowColor = if (theme.isLightTheme) {
                0x2A000000
            } else {
                ColorUtils.blendARGB(theme.keyboardBackground, 0xFF000000.toInt(), 0.65f)
            }
            val dividerColor = if (theme.isLightTheme) {
                ColorUtils.blendARGB(theme.borderColor, theme.keyboardBackground, 0.35f)
            } else {
                ColorUtils.blendARGB(theme.borderColor, theme.keyboardBackground, 0.45f)
            }
            val effectiveBgType = if (!theme.backgroundConfig.imagePath.isNullOrBlank()) {
                BackgroundStyleType.IMAGE
            } else {
                theme.backgroundConfig.type
            }

            return KeyboardVisualTokens(
                themeMode = if (theme.id == BuiltInThemes.Obsidian.id) {
                    KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST
                } else {
                    KeyboardThemeMode.CALLISTO_GRAPHITE
                },
                keyboardBackgroundArgb = applyOpacity(theme.keyboardBackground, theme.keyboardOpacity),
                toolbarBackgroundArgb = applyOpacity(toolbarSurface, theme.keyboardOpacity),
                standardKeyArgb = applyOpacity(theme.keyBackground, theme.keyboardOpacity),
                functionalKeyArgb = applyOpacity(theme.specialKeyBackground, theme.keyboardOpacity),
                pressedKeyArgb = theme.keyBackgroundPressed,
                spacebarKeyArgb = applyOpacity(theme.keyBackground, theme.keyboardOpacity),
                accentArgb = theme.accentColor,
                accentPressedArgb = accentPressed,
                primaryTextArgb = theme.keyTextColor,
                secondaryTextArgb = theme.secondaryTextColor,
                keyShadowArgb = shadowColor,
                keyStrokeArgb = theme.borderColor,
                toolbarDividerArgb = dividerColor,
                secureBadgeArgb = if (theme.isLightTheme) 0xFF059669.toInt() else 0xFF3DDC97.toInt(),
                keyCornerRadiusDp = resolvedRadius,
                keyHorizontalGapDp = resolvedHGap,
                keyVerticalGapDp = resolvedVGap,
                keyShadowDepthDp = theme.keyElevation.coerceIn(0f, 8f),
                toolbarHeightDp = 38f,
                primaryLabelSp = (20f * resolvedFontScale).coerceIn(15f, 27f),
                functionalLabelSp = (14f * resolvedFontScale).coerceIn(11f, 18f),
                secondaryHintSp = (10f * resolvedFontScale).coerceIn(8f, 13f),
                specialKeyTextArgb = theme.specialKeyTextColor,
                keyboardOpacity = theme.keyboardOpacity,
                fontScale = resolvedFontScale,
                isLightTheme = theme.isLightTheme,
                backgroundType = effectiveBgType,
                gradientStartArgb = applyOpacity(theme.backgroundConfig.gradientStartArgb, theme.keyboardOpacity),
                gradientEndArgb = applyOpacity(theme.backgroundConfig.gradientEndArgb, theme.keyboardOpacity),
                patternType = theme.backgroundConfig.patternType,
                backgroundImagePath = theme.backgroundConfig.imagePath,
                backgroundOverlayAlpha = theme.backgroundConfig.overlayAlpha,
            )
        }

        private fun applyOpacity(argb: Int, opacity: Float): Int {
            val alpha = ((argb ushr 24) * opacity.coerceIn(0.55f, 1.0f)).toInt().coerceIn(0, 255)
            return ColorUtils.setAlphaComponent(argb, alpha)
        }
    }
}

/**
 * Compose palette wrapper aligned with [KeyboardTheme] and [KeyboardVisualTokens].
 */
data class CallistoPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val keyStandard: Color,
    val keyPressed: Color,
    val specialKeyBackground: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderSubtle: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val isLight: Boolean = false,
) {
    companion object {
        fun forTheme(mode: KeyboardThemeMode): CallistoPalette = when (mode) {
            KeyboardThemeMode.CALLISTO_GRAPHITE -> fromKeyboardTheme(BuiltInThemes.CallistoMidnight)
            KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST -> fromKeyboardTheme(BuiltInThemes.Obsidian)
        }

        fun fromKeyboardTheme(theme: KeyboardTheme): CallistoPalette {
            val appBg = if (theme.isLightTheme) {
                ColorUtils.blendARGB(theme.keyboardBackground, 0xFFFFFFFF.toInt(), 0.45f)
            } else {
                ColorUtils.blendARGB(theme.keyboardBackground, 0xFF000000.toInt(), 0.28f)
            }
            val appSurface = if (theme.isLightTheme) {
                0xFFFFFFFF.toInt()
            } else {
                ColorUtils.blendARGB(theme.keyboardBackground, 0xFF000000.toInt(), 0.08f)
            }
            val elevated = if (theme.isLightTheme) {
                theme.specialKeyBackground
            } else {
                theme.specialKeyBackground
            }
            return CallistoPalette(
                background = Color(appBg),
                surface = Color(appSurface),
                surfaceElevated = Color(elevated),
                keyStandard = Color(theme.keyBackground),
                keyPressed = Color(theme.keyBackgroundPressed),
                specialKeyBackground = Color(theme.specialKeyBackground),
                accent = Color(theme.accentColor),
                textPrimary = Color(theme.keyTextColor),
                textSecondary = Color(theme.secondaryTextColor),
                borderSubtle = Color(theme.borderColor),
                success = Color(if (theme.isLightTheme) 0xFF059669.toInt() else 0xFF3DDC97.toInt()),
                warning = Color(if (theme.isLightTheme) 0xFFD97706.toInt() else 0xFFFFB547.toInt()),
                error = Color(if (theme.isLightTheme) 0xFFDC2626.toInt() else 0xFFFF6B6B.toInt()),
                isLight = theme.isLightTheme,
            )
        }
    }
}
