package com.example.desktop.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.sp
import com.example.desktop.DesktopThemeMode
import com.example.domain.AppThemePreset
import com.example.domain.CustomThemeConfig
import com.example.domain.ThemePaletteTokens

// Light Baseline Precision Palette
val LightBackground = Color(0xFFF9F9FF)
val LightSurface = Color(0xFFF9F9FF)
val LightSurfaceVariant = Color(0xFFE1E2EC)
val LightOutline = Color(0xFF74777F)
val LightBorder = Color(0xFFC4C6D0)
val LightInk = Color(0xFF1A1B20)
val LightInkMuted = Color(0xFF44474F)
val LightPrimary = Color(0xFF495D92)
val LightPrimaryContainer = Color(0xFFDAE2FF)
val LightOnPrimaryContainer = Color(0xFF001848)
val LightSecondary = Color(0xFF585E71)
val LightSecondaryContainer = Color(0xFFDCE2F9)
val LightOnSecondaryContainer = Color(0xFF151B2C)
val LightTertiary = Color(0xFF735572)
val LightTertiaryContainer = Color(0xFFFED7F9)

// Dark Baseline Precision Palette
val DarkBackground = Color(0xFF111318)
val DarkSurface = Color(0xFF111318)
val DarkSurfaceVariant = Color(0xFF44474F)
val DarkOutline = Color(0xFF8E9099)
val DarkBorder = Color(0xFF44474F)
val DarkInk = Color(0xFFE2E2E9)
val DarkInkMuted = Color(0xFFC4C6D0)
val DarkPrimary = Color(0xFFB3C9FF)
val DarkOnPrimary = Color(0xFF1A2E60)
val DarkPrimaryContainer = Color(0xFF334778)
val DarkOnPrimaryContainer = Color(0xFFDAE2FF)
val DarkSecondary = Color(0xFFC0C6DC)
val DarkOnSecondary = Color(0xFF2A3042)
val DarkSecondaryContainer = Color(0xFF404659)
val DarkOnSecondaryContainer = Color(0xFFDCE2F9)
val DarkTertiary = Color(0xFFE1BBDD)
val DarkTertiaryContainer = Color(0xFF593D59)

val PlusJakartaSansFontFamily = FontFamily(
    Font(resource = "font/plus_jakarta_sans.ttf", weight = FontWeight.Normal),
    Font(resource = "font/plus_jakarta_sans.ttf", weight = FontWeight.Medium),
    Font(resource = "font/plus_jakarta_sans.ttf", weight = FontWeight.SemiBold),
    Font(resource = "font/plus_jakarta_sans.ttf", weight = FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(resource = "font/jetbrains_mono.ttf", weight = FontWeight.Normal),
    Font(resource = "font/jetbrains_mono.ttf", weight = FontWeight.Medium),
    Font(resource = "font/jetbrains_mono.ttf", weight = FontWeight.SemiBold),
    Font(resource = "font/jetbrains_mono.ttf", weight = FontWeight.Bold)
)

val OxaniumFontFamily = FontFamily(
    Font(resource = "font/oxanium.ttf", weight = FontWeight.Normal),
    Font(resource = "font/oxanium.ttf", weight = FontWeight.Medium),
    Font(resource = "font/oxanium.ttf", weight = FontWeight.SemiBold),
    Font(resource = "font/oxanium.ttf", weight = FontWeight.Bold)
)

val RadixTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
)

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
        cardBorder = DarkBorder,
        morphHighlight = DarkTertiary,
        morphHighlightContainer = DarkTertiaryContainer,
        lockedAccent = DarkPrimary,
        morphGrey = Color(0xFF6E7177),
        activeMorphGrey = Color(0xFFB8BCC2),
        lockedDigit = Color.White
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

private fun ThemePaletteTokens.toColorScheme(darkTheme: Boolean) = if (darkTheme) {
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

private fun ThemePaletteTokens.toExtendedColors() = RadixExtendedColors(
    cardBorder = Color(cardBorder),
    morphHighlight = Color(tertiary),
    morphHighlightContainer = Color(tertiaryContainer),
    lockedAccent = Color(primary),
    morphGrey = Color(morphGrey),
    activeMorphGrey = Color(activeMorphGrey),
    lockedDigit = Color(lockedDigit)
)

@Composable
fun DesktopRadixTheme(
    themeMode: DesktopThemeMode,
    themePreset: AppThemePreset = AppThemePreset.DEFAULT,
    customThemeConfig: CustomThemeConfig = CustomThemeConfig(),
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        DesktopThemeMode.SYSTEM -> isSystemInDarkTheme()
        DesktopThemeMode.LIGHT -> false
        DesktopThemeMode.DARK -> true
    }
    val palette = themePreset.resolvePalette(
        isDark = darkTheme,
        customConfig = customThemeConfig
    )
    val colorScheme = palette.toColorScheme(darkTheme)
    val extendedColors = palette.toExtendedColors()

    CompositionLocalProvider(LocalRadixColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RadixTypography,
            content = content
        )
    }
}
