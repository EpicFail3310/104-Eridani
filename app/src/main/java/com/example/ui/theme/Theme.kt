package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Immutable
data class RadixExtendedColors(
    val cardBorder: Color,
    val morphHighlight: Color,
    val morphHighlightContainer: Color,
    val lockedAccent: Color,
    val morphGrey: Color,
    val activeMorphGrey: Color,
    val lockedDigit: Color
)

val LocalRadixColors = staticCompositionLocalOf {
    RadixExtendedColors(
        cardBorder = LightBorder,
        morphHighlight = LightTertiary,
        morphHighlightContainer = LightTertiaryContainer,
        lockedAccent = LightPrimary,
        morphGrey = Color(0xFFA8ACB3),
        activeMorphGrey = Color(0xFF5C6068),
        lockedDigit = LightInk
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline,
    outlineVariant = DarkBorder,
    surfaceTint = DarkPrimary,
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF191C22),
    surfaceContainer = Color(0xFF1D2026),
    surfaceContainerHigh = Color(0xFF282A30),
    surfaceContainerHighest = Color(0xFF33353B)
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    tertiaryContainer = LightTertiaryContainer,
    background = LightBackground,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightInkMuted,
    outline = LightOutline,
    outlineVariant = LightBorder,
    surfaceTint = LightPrimary,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3FA),
    surfaceContainer = Color(0xFFEDEDF4),
    surfaceContainerHigh = Color(0xFFE7E8EE),
    surfaceContainerHighest = Color(0xFFE2E2E9)
)

@Composable
fun RadixTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when {
        useDynamic -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val extendedColors = when {
        useDynamic && darkTheme -> RadixExtendedColors(
            cardBorder = colorScheme.outlineVariant,
            morphHighlight = colorScheme.tertiary,
            morphHighlightContainer = colorScheme.tertiaryContainer,
            lockedAccent = colorScheme.primary,
            morphGrey = Color(0xFF6E7177),
            activeMorphGrey = Color(0xFFB8BCC2),
            lockedDigit = Color.White
        )
        useDynamic -> RadixExtendedColors(
            cardBorder = colorScheme.outlineVariant,
            morphHighlight = colorScheme.tertiary,
            morphHighlightContainer = colorScheme.tertiaryContainer,
            lockedAccent = colorScheme.primary,
            morphGrey = Color(0xFFA8ACB3),
            activeMorphGrey = Color(0xFF5C6068),
            lockedDigit = colorScheme.onBackground
        )
        darkTheme -> RadixExtendedColors(
            cardBorder = DarkBorder,
            morphHighlight = DarkTertiary,
            morphHighlightContainer = DarkTertiaryContainer,
            lockedAccent = DarkPrimary,
            morphGrey = Color(0xFF6E7177),
            activeMorphGrey = Color(0xFFB8BCC2),
            lockedDigit = Color.White
        )
        else -> RadixExtendedColors(
            cardBorder = LightBorder,
            morphHighlight = LightTertiary,
            morphHighlightContainer = LightTertiaryContainer,
            lockedAccent = LightPrimary,
            morphGrey = Color(0xFFA8ACB3),
            activeMorphGrey = Color(0xFF5C6068),
            lockedDigit = LightInk
        )
    }

    CompositionLocalProvider(LocalRadixColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RadixTypography,
            content = content
        )
    }
}
