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
        morphHighlight = LightAccentAmber,
        morphHighlightContainer = LightAccentAmberContainer,
        lockedAccent = LightLockedGreen,
        morphGrey = Color(0xFFB0BAC8),
        activeMorphGrey = Color(0xFF5D6C82),
        lockedDigit = LightInk
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkBackground,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkAccentAmber,
    onSecondary = DarkBackground,
    secondaryContainer = DarkAccentAmberContainer,
    onSecondaryContainer = DarkAccentAmber,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkBorder
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightAccentAmber,
    onSecondary = Color.White,
    secondaryContainer = LightAccentAmberContainer,
    onSecondaryContainer = LightAccentAmber,
    background = LightBackground,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightInkMuted,
    outline = LightBorder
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
            morphHighlight = DarkAccentAmber,
            morphHighlightContainer = DarkAccentAmberContainer,
            lockedAccent = DarkLockedGreen,
            morphGrey = Color(0xFF5B6779),
            activeMorphGrey = Color(0xFFB4C0D0),
            lockedDigit = Color.White
        )
        else -> RadixExtendedColors(
            cardBorder = LightBorder,
            morphHighlight = LightAccentAmber,
            morphHighlightContainer = LightAccentAmberContainer,
            lockedAccent = LightLockedGreen,
            morphGrey = Color(0xFFB0BAC8),
            activeMorphGrey = Color(0xFF5D6C82),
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
