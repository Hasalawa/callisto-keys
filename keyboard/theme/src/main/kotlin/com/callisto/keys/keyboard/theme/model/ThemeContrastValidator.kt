package com.callisto.keys.keyboard.theme.model

import kotlin.math.pow

/**
 * Accessibility contrast evaluation for a [KeyboardTheme].
 */
data class ThemeContrastReport(
    val primaryContrast: Double,
    val specialContrast: Double,
    val secondaryContrast: Double,
    val isReadable: Boolean,
    val warnings: List<String>,
)

/**
 * Pure-Kotlin WCAG 2.1 luminance & contrast evaluator protecting readability across custom themes.
 */
object ThemeContrastValidator {

    const val MIN_PRIMARY_CONTRAST: Double = 4.5
    const val MIN_SPECIAL_CONTRAST: Double = 4.5
    const val MIN_SECONDARY_CONTRAST: Double = 3.0

    fun evaluate(theme: KeyboardTheme): ThemeContrastReport {
        val primaryContrast = contrastRatio(theme.keyTextColor, theme.keyBackground)
        val specialContrast = contrastRatio(theme.specialKeyTextColor, theme.specialKeyBackground)
        val secondaryContrast = contrastRatio(theme.secondaryTextColor, theme.keyBackground)

        val warnings = buildList {
            if (primaryContrast < MIN_PRIMARY_CONTRAST) {
                add("Primary key label contrast (${formatRatio(primaryContrast)}:1) is below 4.5:1.")
            }
            if (specialContrast < MIN_SPECIAL_CONTRAST) {
                add("Special key label contrast (${formatRatio(specialContrast)}:1) is below 4.5:1.")
            }
            if (secondaryContrast < MIN_SECONDARY_CONTRAST) {
                add("Secondary hint contrast (${formatRatio(secondaryContrast)}:1) is below 3.0:1.")
            }
        }

        return ThemeContrastReport(
            primaryContrast = primaryContrast,
            specialContrast = specialContrast,
            secondaryContrast = secondaryContrast,
            isReadable = warnings.isEmpty(),
            warnings = warnings,
        )
    }

    /**
     * Suggests a high-contrast foreground color (crisp light or deep charcoal) against [backgroundArgb].
     */
    fun suggestReadableTextColor(backgroundArgb: Int): Int {
        val whiteContrast = contrastRatio(0xFFF6F8FC.toInt(), backgroundArgb)
        val darkContrast = contrastRatio(0xFF141821.toInt(), backgroundArgb)
        return if (whiteContrast >= darkContrast) 0xFFF6F8FC.toInt() else 0xFF141821.toInt()
    }

    /**
     * Suggests a muted yet WCAG >= 3.0 secondary label color against [backgroundArgb].
     */
    fun suggestReadableSecondaryColor(backgroundArgb: Int): Int {
        val lightMuted = 0xFFB2BBC9.toInt()
        val darkMuted = 0xFF4B5565.toInt()
        return if (relativeLuminance(backgroundArgb) < 0.35) lightMuted else darkMuted
    }

    fun contrastRatio(foregroundArgb: Int, backgroundArgb: Int): Double {
        val l1 = relativeLuminance(foregroundArgb)
        val l2 = relativeLuminance(backgroundArgb)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun relativeLuminance(argb: Int): Double {
        val r = linearizeChannel(((argb ushr 16) and 0xFF) / 255.0)
        val g = linearizeChannel(((argb ushr 8) and 0xFF) / 255.0)
        val b = linearizeChannel((argb and 0xFF) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linearizeChannel(channel: Double): Double =
        if (channel <= 0.03928) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)

    private fun formatRatio(ratio: Double): String {
        val tenths = (ratio * 10.0).toInt()
        return "${tenths / 10}.${tenths % 10}"
    }
}
