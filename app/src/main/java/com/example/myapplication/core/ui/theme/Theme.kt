package com.example.myapplication.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ExtendedColors(
    val borderColor: Color,
    val rowHover: Color,
    val primaryBgSubtle: Color,
    val primaryTextEmphasis: Color,
    val primaryBorderSubtle: Color,
    val successBgSubtle: Color,
    val successTextEmphasis: Color,
    val successBorderSubtle: Color,
    val dangerBgSubtle: Color,
    val dangerTextEmphasis: Color,
    val dangerBorderSubtle: Color,
    val warningBgSubtle: Color,
    val warningTextEmphasis: Color,
    val warningBorderSubtle: Color
)

val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(
        borderColor = BorderLight,
        rowHover = RowHoverLight,
        primaryBgSubtle = BluePrimarySubtleLight,
        primaryTextEmphasis = BluePrimaryTextLight,
        primaryBorderSubtle = BluePrimaryBorderLight,
        successBgSubtle = SuccessBgLight,
        successTextEmphasis = SuccessTextLight,
        successBorderSubtle = SuccessBorderLight,
        dangerBgSubtle = DangerBgLight,
        dangerTextEmphasis = DangerTextLight,
        dangerBorderSubtle = DangerBorderLight,
        warningBgSubtle = WarningBgLight,
        warningTextEmphasis = WarningTextLight,
        warningBorderSubtle = WarningBorderLight
    )
}

private val LightColorScheme = lightColorScheme(
    primary = BluePrimaryLight,
    onPrimary = Color.White,
    primaryContainer = BluePrimarySubtleLight,
    onPrimaryContainer = BluePrimaryTextLight,
    background = BgTertiaryLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = RowHoverLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = BorderLight,
    outlineVariant = BorderLight,
    error = DangerMain,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = BluePrimaryDark,
    onPrimary = Color.White,
    primaryContainer = BluePrimarySubtleDark,
    onPrimaryContainer = BluePrimaryTextDark,
    background = BgTertiaryDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = RowHoverDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderDark,
    outlineVariant = BorderDark,
    error = DangerMain,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        ExtendedColors(
            borderColor = BorderDark,
            rowHover = RowHoverDark,
            primaryBgSubtle = BluePrimarySubtleDark,
            primaryTextEmphasis = BluePrimaryTextDark,
            primaryBorderSubtle = BluePrimaryBorderDark,
            successBgSubtle = SuccessBgDark,
            successTextEmphasis = SuccessTextDark,
            successBorderSubtle = SuccessMain.copy(alpha = 0.35f),
            dangerBgSubtle = DangerBgDark,
            dangerTextEmphasis = DangerTextDark,
            dangerBorderSubtle = DangerMain.copy(alpha = 0.35f),
            warningBgSubtle = WarningBgDark,
            warningTextEmphasis = WarningTextDark,
            warningBorderSubtle = WarningMain.copy(alpha = 0.35f)
        )
    } else {
        ExtendedColors(
            borderColor = BorderLight,
            rowHover = RowHoverLight,
            primaryBgSubtle = BluePrimarySubtleLight,
            primaryTextEmphasis = BluePrimaryTextLight,
            primaryBorderSubtle = BluePrimaryBorderLight,
            successBgSubtle = SuccessBgLight,
            successTextEmphasis = SuccessTextLight,
            successBorderSubtle = SuccessBorderLight,
            dangerBgSubtle = DangerBgLight,
            dangerTextEmphasis = DangerTextLight,
            dangerBorderSubtle = DangerBorderLight,
            warningBgSubtle = WarningBgLight,
            warningTextEmphasis = WarningTextLight,
            warningBorderSubtle = WarningBorderLight
        )
    }

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}