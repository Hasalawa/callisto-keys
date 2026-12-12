package com.callisto.keys.core.designsystem.preview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.theme.model.BackgroundPatternType
import com.callisto.keys.keyboard.theme.model.BackgroundStyleType
import com.callisto.keys.keyboard.theme.model.KeyboardTheme

/**
 * Reusable live miniature keyboard renderer driven directly by [KeyboardTheme] configuration
 * (not static screenshots), supporting English and Sinhala glyph inspection.
 */
@Composable
fun CallistoThemePreview(
    theme: KeyboardTheme,
    modifier: Modifier = Modifier,
    preferences: KeyboardPreferences? = null,
    previewLanguage: LanguageMode = LanguageMode.ENGLISH,
    compact: Boolean = false,
) {
    val cornerRadiusDp = (preferences?.let {
        if (theme.isCustom) theme.keyCornerRadius else it.keyShapePreset.cornerRadiusDp
    } ?: theme.keyCornerRadius).coerceIn(2f, 16f)
    val keyGapDp = (preferences?.let {
        if (theme.isCustom) theme.keySpacing else 5f * it.keySpacingPreset.gapMultiplier
    } ?: theme.keySpacing).coerceIn(2f, 10f)
    val fontScale = (preferences?.let {
        if (theme.isCustom) theme.fontScale else it.fontScalePreset.scaleFactor
    } ?: theme.fontScale).coerceIn(0.85f, 1.25f)

    val row1 = if (previewLanguage == LanguageMode.SINHALA_DIRECT) {
        listOf("්", "ා", "ි", "අ", "ක", "ග")
    } else {
        listOf("q", "w", "e", "r", "t", "y")
    }
    val row2 = if (previewLanguage == LanguageMode.SINHALA_DIRECT) {
        listOf("ත", "ද", "න", "ප", "ම")
    } else {
        listOf("a", "s", "d", "f", "g")
    }

    val bgBrush = when (theme.backgroundConfig.type) {
        BackgroundStyleType.GRADIENT -> Brush.verticalGradient(
            colors = listOf(
                Color(theme.backgroundConfig.gradientStartArgb).copy(alpha = theme.keyboardOpacity),
                Color(theme.backgroundConfig.gradientEndArgb).copy(alpha = theme.keyboardOpacity),
            ),
        )
        BackgroundStyleType.IMAGE -> Brush.verticalGradient(
            colors = listOf(
                Color(ColorUtils.blendARGB(theme.keyboardBackground, 0xFF000000.toInt(), theme.backgroundConfig.overlayAlpha)),
                Color(ColorUtils.blendARGB(theme.keyboardBackground, 0xFF000000.toInt(), (theme.backgroundConfig.overlayAlpha + 0.1f).coerceAtMost(0.9f))),
            ),
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                Color(theme.keyboardBackground).copy(alpha = theme.keyboardOpacity),
                Color(theme.keyboardBackground).copy(alpha = theme.keyboardOpacity),
            ),
        )
    }

    val keyCorner = RoundedCornerShape((if (compact) cornerRadiusDp * 0.7f else cornerRadiusDp).dp)
    val keyHeight = if (compact) 22.dp else 30.dp
    val spaceGap = (if (compact) keyGapDp * 0.65f else keyGapDp).dp
    val fontSp = ((if (compact) 10.5f else 13f) * fontScale).sp

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(theme.borderColor)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBrush)
                .padding(horizontal = 8.dp, vertical = if (compact) 7.dp else 10.dp),
        ) {
            if (theme.backgroundConfig.patternType != BackgroundPatternType.NONE) {
                val patternTint = Color(theme.secondaryTextColor).copy(alpha = 0.14f)
                Canvas(modifier = Modifier.matchParentSize()) {
                    when (theme.backgroundConfig.patternType) {
                        BackgroundPatternType.DOT_GRID -> {
                            val step = 14.dp.toPx()
                            var y = step * 0.5f
                            while (y < size.height) {
                                var x = step * 0.5f
                                while (x < size.width) {
                                    drawCircle(color = patternTint, radius = 1.2.dp.toPx(), center = Offset(x, y))
                                    x += step
                                }
                                y += step
                            }
                        }
                        BackgroundPatternType.DIAGONAL_LINES -> {
                            val step = 16.dp.toPx()
                            var x = -size.height
                            while (x < size.width + size.height) {
                                drawLine(
                                    color = patternTint,
                                    start = Offset(x, 0f),
                                    end = Offset(x + size.height, size.height),
                                    strokeWidth = 1.dp.toPx(),
                                )
                                x += step
                            }
                        }
                        BackgroundPatternType.CARBON_WEAVE -> {
                            val step = 12.dp.toPx()
                            var y = 0f
                            while (y < size.height) {
                                drawLine(patternTint, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.8.dp.toPx())
                                y += step
                            }
                        }
                        BackgroundPatternType.NONE -> Unit
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(spaceGap)) {
                // Mini toolbar strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MiniChip(
                            label = previewLanguage.compactLabel,
                            bg = Color(theme.accentColor),
                            fg = Color.White,
                        )
                        if (!compact) {
                            MiniChip(
                                label = if (previewLanguage == LanguageMode.ENGLISH) "සිං Ph" else "EN",
                                bg = Color(theme.specialKeyBackground),
                                fg = Color(theme.specialKeyTextColor),
                            )
                        }
                    }
                    Text(
                        text = theme.name,
                        color = Color(theme.secondaryTextColor),
                        fontSize = if (compact) 9.sp else 10.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                // Row 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spaceGap),
                ) {
                    row1.forEachIndexed { index, ch ->
                        MiniKey(
                            label = ch,
                            bg = Color(if (index == 2 && !compact) theme.keyBackgroundPressed else theme.keyBackground),
                            fg = Color(theme.keyTextColor),
                            border = Color(theme.borderColor),
                            shape = keyCorner,
                            height = keyHeight,
                            fontSize = fontSp,
                            elevationDp = theme.keyElevation,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Row 2
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (compact) 6.dp else 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(spaceGap),
                ) {
                    row2.forEach { ch ->
                        MiniKey(
                            label = ch,
                            bg = Color(theme.keyBackground),
                            fg = Color(theme.keyTextColor),
                            border = Color(theme.borderColor),
                            shape = keyCorner,
                            height = keyHeight,
                            fontSize = fontSp,
                            elevationDp = theme.keyElevation,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Bottom utility row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spaceGap),
                ) {
                    MiniKey(
                        label = "?123",
                        bg = Color(theme.specialKeyBackground),
                        fg = Color(theme.specialKeyTextColor),
                        border = Color(theme.borderColor),
                        shape = keyCorner,
                        height = keyHeight,
                        fontSize = (fontSp.value * 0.82f).sp,
                        elevationDp = theme.keyElevation,
                        modifier = Modifier.weight(1.3f),
                    )
                    MiniKey(
                        label = if (previewLanguage.isSinhala) "සිංහල" else "Callisto",
                        bg = Color(theme.keyBackground),
                        fg = Color(theme.secondaryTextColor),
                        border = Color(theme.borderColor),
                        shape = keyCorner,
                        height = keyHeight,
                        fontSize = (fontSp.value * 0.80f).sp,
                        elevationDp = theme.keyElevation,
                        modifier = Modifier.weight(3.2f),
                    )
                    MiniKey(
                        label = "↵",
                        bg = Color(theme.accentColor),
                        fg = Color.White,
                        border = Color(theme.accentColor),
                        shape = keyCorner,
                        height = keyHeight,
                        fontSize = fontSp,
                        elevationDp = theme.keyElevation,
                        modifier = Modifier.weight(1.3f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniChip(
    label: String,
    bg: Color,
    fg: Color,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(text = label, color = fg, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MiniKey(
    label: String,
    bg: Color,
    fg: Color,
    border: Color,
    shape: RoundedCornerShape,
    height: androidx.compose.ui.unit.Dp,
    fontSize: androidx.compose.ui.unit.TextUnit,
    elevationDp: Float,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(height),
        shape = shape,
        color = bg,
        border = BorderStroke(0.75.dp, border),
        shadowElevation = elevationDp.coerceIn(0f, 4f).dp,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = fg,
                fontSize = fontSize,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
