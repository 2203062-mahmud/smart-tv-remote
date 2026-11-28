package com.streamcontrol.tvremote.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class RemoteExtendedColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val surface: Color,
    val surfaceBright: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color
)

val DarkRemoteColors = RemoteExtendedColors(
    primary = Color(0xFFB5CFFF),
    onPrimary = Color(0xFF003061),
    primaryContainer = Color(0xFF8AB4F8),
    onPrimaryContainer = Color(0xFF0D4582),
    secondary = Color(0xFFB8C7E5),
    onSecondary = Color(0xFF223148),
    secondaryContainer = Color(0xFF384760),
    onSecondaryContainer = Color(0xFFA6B6D3),
    tertiary = Color(0xFFFBC65E),
    onTertiary = Color(0xFF412D00),
    tertiaryContainer = Color(0xFFDDAB46),
    onTertiaryContainer = Color(0xFF5B4000),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surface = Color(0xFF111317),
    surfaceBright = Color(0xFF37393E),
    surfaceContainerLowest = Color(0xFF0C0E12),
    surfaceContainerLow = Color(0xFF1A1C20),
    surfaceContainer = Color(0xFF1E2024),
    surfaceContainerHigh = Color(0xFF282A2E),
    surfaceContainerHighest = Color(0xFF333539),
    onSurface = Color(0xFFE2E2E8),
    onSurfaceVariant = Color(0xFFC3C6D1),
    outline = Color(0xFF8D919B),
    outlineVariant = Color(0xFF424750)
)

val LightRemoteColors = RemoteExtendedColors(
    primary = Color(0xFF315F9D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF8AB4F8),
    onPrimaryContainer = Color(0xFF0D4582),
    secondary = Color(0xFF505F79),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD1E0FF),
    onSecondaryContainer = Color(0xFF54637D),
    tertiary = Color(0xFF7B5800),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDDAB46),
    onTertiaryContainer = Color(0xFF5B4000),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    surface = Color(0xFFF9F9FF),
    surfaceBright = Color(0xFFF9F9FF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3F9),
    surfaceContainer = Color(0xFFEDEDF3),
    surfaceContainerHigh = Color(0xFFE8E8ED),
    surfaceContainerHighest = Color(0xFFE2E2E8),
    onSurface = Color(0xFF1A1C20),
    onSurfaceVariant = Color(0xFF424750),
    outline = Color(0xFF737781),
    outlineVariant = Color(0xFFC3C6D1)
)

val LocalRemoteColors = staticCompositionLocalOf { DarkRemoteColors }

val RemoteTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    )
)

@Composable
fun StreamControlTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val ext = if (darkTheme) DarkRemoteColors else LightRemoteColors
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = ext.primary,
            onPrimary = ext.onPrimary,
            primaryContainer = ext.primaryContainer,
            onPrimaryContainer = ext.onPrimaryContainer,
            secondary = ext.secondary,
            onSecondary = ext.onSecondary,
            secondaryContainer = ext.secondaryContainer,
            onSecondaryContainer = ext.onSecondaryContainer,
            tertiary = ext.tertiary,
            onTertiary = ext.onTertiary,
            error = ext.error,
            onError = ext.onError,
            errorContainer = ext.errorContainer,
            onErrorContainer = ext.onErrorContainer,
            background = ext.surface,
            onBackground = ext.onSurface,
            surface = ext.surface,
            onSurface = ext.onSurface,
            surfaceVariant = ext.surfaceContainerHigh,
            onSurfaceVariant = ext.onSurfaceVariant,
            outline = ext.outline,
            outlineVariant = ext.outlineVariant
        )
    } else {
        lightColorScheme(
            primary = ext.primary,
            onPrimary = ext.onPrimary,
            primaryContainer = ext.primaryContainer,
            onPrimaryContainer = ext.onPrimaryContainer,
            secondary = ext.secondary,
            onSecondary = ext.onSecondary,
            secondaryContainer = ext.secondaryContainer,
            onSecondaryContainer = ext.onSecondaryContainer,
            tertiary = ext.tertiary,
            onTertiary = ext.onTertiary,
            error = ext.error,
            onError = ext.onError,
            errorContainer = ext.errorContainer,
            onErrorContainer = ext.onErrorContainer,
            background = ext.surface,
            onBackground = ext.onSurface,
            surface = ext.surface,
            onSurface = ext.onSurface,
            surfaceVariant = ext.surfaceContainerHigh,
            onSurfaceVariant = ext.onSurfaceVariant,
            outline = ext.outline,
            outlineVariant = ext.outlineVariant
        )
    }

    CompositionLocalProvider(LocalRemoteColors provides ext) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = RemoteTypography,
            content = content
        )
    }
}
