package com.callisto.keys.core.designsystem

import androidx.compose.ui.graphics.Color
import com.callisto.keys.domain.model.KeyboardThemeMode

/**
 * Single source of truth for Callisto Keys "Premium Futuristic Minimalism" color tokens.
 * Both Compose screens and the custom View IME keyboard read from these tokens.
 */
object CallistoColorTokens {
    // Primary Callisto Graphite palette (Prompt Section 8 tokens)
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

    // High-contrast Obsidian palette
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
    val toolbarHeightDp: Float = 36f,
    val primaryLabelSp: Float = 20f,
    val functionalLabelSp: Float = 14f,
    val secondaryHintSp: Float = 10f,
) {
    companion object {
        fun forTheme(mode: KeyboardThemeMode): KeyboardVisualTokens = when (mode) {
            KeyboardThemeMode.CALLISTO_GRAPHITE -> KeyboardVisualTokens(
                themeMode = mode,
                keyboardBackgroundArgb = CallistoColorTokens.GRAPHITE_SURFACE,
                toolbarBackgroundArgb = CallistoColorTokens.GRAPHITE_TOOLBAR_SURFACE,
                standardKeyArgb = CallistoColorTokens.GRAPHITE_KEY_STANDARD,
                functionalKeyArgb = CallistoColorTokens.GRAPHITE_KEY_FUNCTIONAL,
                pressedKeyArgb = CallistoColorTokens.GRAPHITE_KEY_PRESSED,
                spacebarKeyArgb = CallistoColorTokens.GRAPHITE_KEY_STANDARD,
                accentArgb = CallistoColorTokens.GRAPHITE_ACCENT,
                accentPressedArgb = CallistoColorTokens.GRAPHITE_ACCENT_PRESSED,
                primaryTextArgb = CallistoColorTokens.GRAPHITE_TEXT_PRIMARY,
                secondaryTextArgb = CallistoColorTokens.GRAPHITE_TEXT_SECONDARY,
                keyShadowArgb = CallistoColorTokens.GRAPHITE_BORDER_SHADOW,
                keyStrokeArgb = CallistoColorTokens.GRAPHITE_KEY_STROKE,
                toolbarDividerArgb = 0xFF232834.toInt(),
                secureBadgeArgb = CallistoColorTokens.GRAPHITE_SUCCESS,
            )

            KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST -> KeyboardVisualTokens(
                themeMode = mode,
                keyboardBackgroundArgb = CallistoColorTokens.OBSIDIAN_SURFACE,
                toolbarBackgroundArgb = CallistoColorTokens.OBSIDIAN_TOOLBAR_SURFACE,
                standardKeyArgb = CallistoColorTokens.OBSIDIAN_KEY_STANDARD,
                functionalKeyArgb = CallistoColorTokens.OBSIDIAN_KEY_FUNCTIONAL,
                pressedKeyArgb = CallistoColorTokens.OBSIDIAN_KEY_PRESSED,
                spacebarKeyArgb = CallistoColorTokens.OBSIDIAN_KEY_STANDARD,
                accentArgb = CallistoColorTokens.OBSIDIAN_ACCENT,
                accentPressedArgb = CallistoColorTokens.OBSIDIAN_ACCENT_PRESSED,
                primaryTextArgb = CallistoColorTokens.OBSIDIAN_TEXT_PRIMARY,
                secondaryTextArgb = CallistoColorTokens.OBSIDIAN_TEXT_SECONDARY,
                keyShadowArgb = CallistoColorTokens.OBSIDIAN_BORDER_SHADOW,
                keyStrokeArgb = CallistoColorTokens.OBSIDIAN_KEY_STROKE,
                toolbarDividerArgb = 0xFF1F2531.toInt(),
                secureBadgeArgb = CallistoColorTokens.OBSIDIAN_SUCCESS,
            )
        }
    }
}

/**
 * Compose palette wrapper aligned with [KeyboardVisualTokens].
 */
data class CallistoPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val keyStandard: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderSubtle: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
) {
    companion object {
        fun forTheme(mode: KeyboardThemeMode): CallistoPalette = when (mode) {
            KeyboardThemeMode.CALLISTO_GRAPHITE -> CallistoPalette(
                background = Color(CallistoColorTokens.GRAPHITE_BACKGROUND),
                surface = Color(CallistoColorTokens.GRAPHITE_SURFACE),
                surfaceElevated = Color(CallistoColorTokens.GRAPHITE_KEY_FUNCTIONAL),
                keyStandard = Color(CallistoColorTokens.GRAPHITE_KEY_STANDARD),
                accent = Color(CallistoColorTokens.GRAPHITE_ACCENT),
                textPrimary = Color(CallistoColorTokens.GRAPHITE_TEXT_PRIMARY),
                textSecondary = Color(CallistoColorTokens.GRAPHITE_TEXT_SECONDARY),
                borderSubtle = Color(CallistoColorTokens.GRAPHITE_KEY_STROKE),
                success = Color(CallistoColorTokens.GRAPHITE_SUCCESS),
                warning = Color(CallistoColorTokens.GRAPHITE_WARNING),
                error = Color(CallistoColorTokens.GRAPHITE_ERROR),
            )

            KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST -> CallistoPalette(
                background = Color(CallistoColorTokens.OBSIDIAN_BACKGROUND),
                surface = Color(CallistoColorTokens.OBSIDIAN_SURFACE),
                surfaceElevated = Color(CallistoColorTokens.OBSIDIAN_KEY_FUNCTIONAL),
                keyStandard = Color(CallistoColorTokens.OBSIDIAN_KEY_STANDARD),
                accent = Color(CallistoColorTokens.OBSIDIAN_ACCENT),
                textPrimary = Color(CallistoColorTokens.OBSIDIAN_TEXT_PRIMARY),
                textSecondary = Color(CallistoColorTokens.OBSIDIAN_TEXT_SECONDARY),
                borderSubtle = Color(CallistoColorTokens.OBSIDIAN_KEY_STROKE),
                success = Color(CallistoColorTokens.OBSIDIAN_SUCCESS),
                warning = Color(CallistoColorTokens.OBSIDIAN_WARNING),
                error = Color(CallistoColorTokens.OBSIDIAN_ERROR),
            )
        }
    }
}
