package com.minicast.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.minicast.app.R

val NothingRed = Color(0xFFD71921)

@Immutable
data class NothingPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val dotDim: Color,
    val dotLit: Color,
    val accent: Color,
    val onAccent: Color
)

private val NothingDarkPalette = NothingPalette(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF0A0A0A),
    surfaceElevated = Color(0xFF141414),
    border = Color(0xFF262626),
    textPrimary = Color(0xFFFFFFFF),
    textMuted = Color(0xFF8E8E93),
    dotDim = Color(0xFF262626),
    dotLit = Color(0xFFFFFFFF),
    accent = NothingRed,
    onAccent = Color(0xFFFFFFFF)
)

private val NothingLightPalette = NothingPalette(
    isDark = false,
    background = Color(0xFFF2F2F2),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE6E6E6),
    border = Color(0xFFD0D0D0),
    textPrimary = Color(0xFF0A0A0A),
    textMuted = Color(0xFF6E6E73),
    dotDim = Color(0xFFCFCFCF),
    dotLit = Color(0xFF0A0A0A),
    accent = NothingRed,
    onAccent = Color(0xFFFFFFFF)
)

val LocalNothingPalette = staticCompositionLocalOf { NothingDarkPalette }

object NothingTokens {
    val CardRadius = 28.dp
    val PillRadius = 999.dp
    val BorderWidth = 1.dp
    const val MotionFastMs = 160
    const val MotionNormalMs = 220
}

val DotMatrixFontFamily = FontFamily(
    Font(R.font.silkscreen_regular, FontWeight.Normal),
    Font(R.font.silkscreen_bold, FontWeight.Bold)
)

val BodyFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold)
)

val MonoFontFamily = FontFamily(
    Font(R.font.space_mono_regular, FontWeight.Normal),
    Font(R.font.space_mono_bold, FontWeight.Bold)
)

private val NothingTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = DotMatrixFontFamily,
        fontSize = 52.sp,
        lineHeight = 56.sp,
        letterSpacing = (-1.0).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DotMatrixFontFamily,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.5.sp
    ),
    titleMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelSmall = TextStyle(
        fontFamily = MonoFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.8.sp
    ),
    labelMedium = TextStyle(
        fontFamily = MonoFontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.4.sp
    )
)

@Composable
fun rememberHapticTick(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    return { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
}

@Composable
fun MiniCastTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) NothingDarkPalette else NothingLightPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.textPrimary,
            onPrimary = palette.background,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border,
            error = palette.accent
        )
    } else {
        lightColorScheme(
            primary = palette.textPrimary,
            onPrimary = palette.background,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border,
            error = palette.accent
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = palette.background.toArgb()
            window.navigationBarColor = palette.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalNothingPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NothingTypography,
            content = content
        )
    }
}
