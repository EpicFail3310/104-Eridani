package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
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
import com.example.domain.AppThemePreset
import com.example.domain.CustomThemeConfig
import com.example.domain.ThemePaletteTokens

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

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

fun ThemePaletteTokens.toColorScheme(isDark: Boolean): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = Color(primary),
        onPrimary = Color(onPrimary),
        primaryContainer = Color(primaryContainer),
        onPrimaryContainer = Color(onPrimaryContainer),
        secondary = Color(secondary),
        onSecondary = Color(onSecondary),
        secondaryContainer = Color(secondaryContainer),
        onSecondaryContainer = Color(onSecondaryContainer),
        tertiary = Color(tertiary),
        tertiaryContainer = Color(tertiaryContainer),
        background = Color(background),
        onBackground = Color(onBackground),
        surface = Color(surface),
        onSurface = Color(onBackground),
        surfaceVariant = Color(surfaceVariant),
        onSurfaceVariant = Color(onSurfaceVariant),
        outline = Color(outline),
        outlineVariant = Color(cardBorder),
        surfaceTint = Color(primary),
        surfaceContainerLowest = Color(surfaceContainerLowest),
        surfaceContainerLow = Color(surfaceContainerLow),
        surfaceContainer = Color(surfaceContainer),
        surfaceContainerHigh = Color(surfaceContainerHigh),
        surfaceContainerHighest = Color(surfaceContainerHighest)
    )
} else {
    lightColorScheme(
        primary = Color(primary),
        onPrimary = Color(onPrimary),
        primaryContainer = Color(primaryContainer),
        onPrimaryContainer = Color(onPrimaryContainer),
        secondary = Color(secondary),
        onSecondary = Color(onSecondary),
        secondaryContainer = Color(secondaryContainer),
        onSecondaryContainer = Color(onSecondaryContainer),
        tertiary = Color(tertiary),
        tertiaryContainer = Color(tertiaryContainer),
        background = Color(background),
        onBackground = Color(onBackground),
        surface = Color(surface),
        onSurface = Color(onBackground),
        surfaceVariant = Color(surfaceVariant),
        onSurfaceVariant = Color(onSurfaceVariant),
        outline = Color(outline),
        outlineVariant = Color(cardBorder),
        surfaceTint = Color(primary),
        surfaceContainerLowest = Color(surfaceContainerLowest),
        surfaceContainerLow = Color(surfaceContainerLow),
        surfaceContainer = Color(surfaceContainer),
        surfaceContainerHigh = Color(surfaceContainerHigh),
        surfaceContainerHighest = Color(surfaceContainerHighest)
    )
}

fun ThemePaletteTokens.toExtendedColors(): RadixExtendedColors = RadixExtendedColors(
    cardBorder = Color(cardBorder),
    morphHighlight = Color(tertiary),
    morphHighlightContainer = Color(tertiaryContainer),
    lockedAccent = Color(primary),
    morphGrey = Color(morphGrey),
    activeMorphGrey = Color(activeMorphGrey),
    lockedDigit = Color(lockedDigit)
)

@Composable
fun RadixTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    themePreset: AppThemePreset = AppThemePreset.DEFAULT,
    customThemeConfig: CustomThemeConfig = CustomThemeConfig(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val useDynamic = dynamicColor &&
        themePreset == AppThemePreset.DEFAULT &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val resolvedTokens = themePreset.resolvePalette(
        isDark = darkTheme,
        customConfig = customThemeConfig
    )

    val colorScheme = if (useDynamic) {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        resolvedTokens.toColorScheme(isDark = darkTheme)
    }

    val extendedColors = if (useDynamic) {
        RadixExtendedColors(
            cardBorder = colorScheme.outlineVariant,
            morphHighlight = colorScheme.tertiary,
            morphHighlightContainer = colorScheme.tertiaryContainer,
            lockedAccent = colorScheme.primary,
            morphGrey = if (darkTheme) Color(0xFF6E7177) else Color(0xFFA8ACB3),
            activeMorphGrey = if (darkTheme) Color(0xFFB8BCC2) else Color(0xFF5C6068),
            lockedDigit = if (darkTheme) Color.White else colorScheme.onBackground
        )
    } else {
        resolvedTokens.toExtendedColors()
    }

    CompositionLocalProvider(LocalRadixColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RadixTypography,
            content = content
        )
    }
}
