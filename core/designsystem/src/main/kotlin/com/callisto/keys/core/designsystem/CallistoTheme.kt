package com.callisto.keys.core.designsystem

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.KeyboardTheme

val LocalCallistoPalette = staticCompositionLocalOf {
    CallistoPalette.fromKeyboardTheme(BuiltInThemes.CallistoMidnight)
}

object CallistoSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 28.dp
}

val CallistoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

object CallistoMotion {
    fun <T> standardSpec(durationMs: Int = 220): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = FastOutSlowInEasing)

    fun <T> fastMicroSpec(durationMs: Int = 110): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
}

val CallistoTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun CallistoTheme(
    themeMode: KeyboardThemeMode = KeyboardThemeMode.CALLISTO_GRAPHITE,
    activeTheme: KeyboardTheme? = null,
    content: @Composable () -> Unit,
) {
    val palette = if (activeTheme != null) {
        CallistoPalette.fromKeyboardTheme(activeTheme)
    } else {
        CallistoPalette.forTheme(themeMode)
    }

    val colorScheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            secondary = palette.keyStandard,
            onSecondary = palette.textPrimary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            error = palette.error,
            onError = Color.White,
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            secondary = palette.keyStandard,
            onSecondary = palette.textPrimary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            error = palette.error,
            onError = Color.Black,
        )
    }

    CompositionLocalProvider(LocalCallistoPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CallistoTypography,
            shapes = CallistoShapes,
            content = content,
        )
    }
}
