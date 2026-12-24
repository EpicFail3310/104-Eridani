package com.example.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure Kotlin color theme tokens shared by Android and Desktop apps.
 * All color values are packed ARGB `0xAARRGGBB` longs.
 */
data class ThemePaletteTokens(
    val background: Long,
    val surface: Long,
    val surfaceVariant: Long,
    val surfaceContainerLowest: Long,
    val surfaceContainerLow: Long,
    val surfaceContainer: Long,
    val surfaceContainerHigh: Long,
    val surfaceContainerHighest: Long,
    val outline: Long,
    val cardBorder: Long,
    val onBackground: Long,
    val onSurfaceVariant: Long,
    val primary: Long,
    val onPrimary: Long,
    val primaryContainer: Long,
    val onPrimaryContainer: Long,
    val secondary: Long,
    val onSecondary: Long,
    val secondaryContainer: Long,
    val onSecondaryContainer: Long,
    val tertiary: Long,
    val tertiaryContainer: Long,
    val morphGrey: Long,
    val activeMorphGrey: Long,
    val lockedDigit: Long
)

data class CustomThemeConfig(
    val primaryArgb: Long = DEFAULT_PRIMARY,
    val accentArgb: Long = DEFAULT_ACCENT,
    val backgroundArgb: Long = DEFAULT_BACKGROUND
) {
    companion object {
        const val DEFAULT_PRIMARY: Long = 0xFF56D0FFL
        const val DEFAULT_ACCENT: Long = 0xFFFF8F5EL
        const val DEFAULT_BACKGROUND: Long = 0xFF0E141CL

        val BACKGROUND_PRESETS: List<Pair<String, Long>> = listOf(
            "Slate" to 0xFF111318L,
            "Void" to 0xFF07080BL,
            "Midnight" to 0xFF0D1322L,
            "Forest" to 0xFF0E1714L,
            "Umber" to 0xFF18120DL,
            "Plum" to 0xFF16101DL
        )

        val QUICK_SWATCHES: List<Long> = listOf(
            0xFF56D0FFL, // Cyan
            0xFF7FA6FFL, // Periwinkle
            0xFFB388FFL, // Lavender
            0xFFFF6BA8L, // Neon Pink
            0xFFFF6B5EL, // Coral Red
            0xFFFF8F42L, // Ember Orange
            0xFFF0B849L, // Gold Amber
            0xFF6DD9A8L, // Mint Teal
            0xFF8BE05CL  // Signal Lime
        )
    }
}

enum class AppThemePreset(
    val id: String,
    val displayName: String,
    val inspiration: String
) {
    DEFAULT("default", "104 Classic", "Default slate & blue"),
    HAIL_MARY("hail_mary", "Hail Mary", "Eridian gold & deep void"),
    INTERSTELLAR("interstellar", "Interstellar", "Gargantua amber & ink"),
    OUTER_WILDS("outer_wilds", "Outer Wilds", "Campfire ember & pine"),
    DUNE("dune", "Arrakis", "Spice copper & Fremen blue"),
    BLADE_RUNNER("blade_runner", "2049", "Neon cyan & rain magenta"),
    MASS_EFFECT("mass_effect", "Normandy", "N7 crimson & hologram"),
    PORTAL("portal", "Aperture", "Test-chamber blue & orange"),
    CUSTOM("custom", "Custom", "Build your own palette");

    fun resolvePalette(
        isDark: Boolean,
        customConfig: CustomThemeConfig = CustomThemeConfig()
    ): ThemePaletteTokens = when (this) {
        DEFAULT -> if (isDark) DEFAULT_DARK else DEFAULT_LIGHT
        HAIL_MARY -> if (isDark) HAIL_MARY_DARK else HAIL_MARY_LIGHT
        INTERSTELLAR -> if (isDark) INTERSTELLAR_DARK else INTERSTELLAR_LIGHT
        OUTER_WILDS -> if (isDark) OUTER_WILDS_DARK else OUTER_WILDS_LIGHT
        DUNE -> if (isDark) DUNE_DARK else DUNE_LIGHT
        BLADE_RUNNER -> if (isDark) BLADE_RUNNER_DARK else BLADE_RUNNER_LIGHT
        MASS_EFFECT -> if (isDark) MASS_EFFECT_DARK else MASS_EFFECT_LIGHT
        PORTAL -> if (isDark) PORTAL_DARK else PORTAL_LIGHT
        CUSTOM -> ThemeColorMath.buildCustomPalette(customConfig, isDark)
    }

    companion object {
        fun fromId(id: String?): AppThemePreset =
            entries.firstOrNull { it.id == id || it.name == id } ?: DEFAULT
    }
}

object ThemeColorMath {

    fun normalizeOpaque(argb: Long): Long = argb or 0xFF000000L

    fun argbToHex(argb: Long): String {
        val rgb = argb and 0xFFFFFFL
        return "#%06X".format(rgb)
    }

    fun parseHexColor(raw: String): Long? {
        val cleaned = raw.trim().removePrefix("#").uppercase()
        return when (cleaned.length) {
            3 -> {
                val expanded = buildString(6) {
                    cleaned.forEach {
                        append(it)
                        append(it)
                    }
                }
                expanded.toLongOrNull(16)?.or(0xFF000000L)
            }
            6 -> cleaned.toLongOrNull(16)?.or(0xFF000000L)
            else -> null
        }
    }

    fun rgbToHsl(argb: Long): FloatArray {
        val r = ((argb shr 16) and 0xFFL) / 255f
        val g = ((argb shr 8) and 0xFFL) / 255f
        val b = (argb and 0xFFL) / 255f

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC
        val l = (maxC + minC) / 2f

        val s = if (delta == 0f) {
            0f
        } else {
            delta / (1f - abs(2f * l - 1f))
        }

        val h = when {
            delta == 0f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        return floatArrayOf(h, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
    }

    fun hslToArgb(hue: Float, saturation: Float, lightness: Float): Long {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val l = lightness.coerceIn(0f, 1f)

        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = l - c / 2f

        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255).toLong()
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255).toLong()
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255).toLong()
        return 0xFF000000L or (r shl 16) or (g shl 8) or b
    }

    fun blendArgb(a: Long, b: Long, fraction: Float): Long {
        val t = fraction.coerceIn(0f, 1f)
        val ar = ((a shr 16) and 0xFFL).toFloat()
        val ag = ((a shr 8) and 0xFFL).toFloat()
        val ab = (a and 0xFFL).toFloat()

        val br = ((b shr 16) and 0xFFL).toFloat()
        val bg = ((b shr 8) and 0xFFL).toFloat()
        val bb = (b and 0xFFL).toFloat()

        val r = (ar + (br - ar) * t).roundToInt().coerceIn(0, 255).toLong()
        val g = (ag + (bg - ag) * t).roundToInt().coerceIn(0, 255).toLong()
        val bl = (ab + (bb - ab) * t).roundToInt().coerceIn(0, 255).toLong()
        return 0xFF000000L or (r shl 16) or (g shl 8) or bl
    }

    fun relativeLuminance(argb: Long): Double {
        fun channel(v: Long): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = channel((argb shr 16) and 0xFFL)
        val g = channel((argb shr 8) and 0xFFL)
        val b = channel(argb and 0xFFL)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(a: Long, b: Long): Double {
        val l1 = relativeLuminance(a)
        val l2 = relativeLuminance(b)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun bestOnColor(backgroundArgb: Long, darkInk: Long = 0xFF101318L, lightInk: Long = 0xFFFFFFFFL): Long {
        return if (contrastRatio(backgroundArgb, darkInk) >= contrastRatio(backgroundArgb, lightInk)) {
            darkInk
        } else {
            lightInk
        }
    }

    fun buildCustomPalette(config: CustomThemeConfig, isDark: Boolean): ThemePaletteTokens {
        val pHsl = rgbToHsl(normalizeOpaque(config.primaryArgb))
        val aHsl = rgbToHsl(normalizeOpaque(config.accentArgb))
        val effectiveBg = resolveCustomBackground(config.backgroundArgb, isDark)

        val effectivePrimary = if (isDark) {
            hslToArgb(pHsl[0], pHsl[1].coerceIn(0.28f, 0.94f), pHsl[2].coerceIn(0.62f, 0.79f))
        } else {
            hslToArgb(pHsl[0], pHsl[1].coerceIn(0.40f, 0.88f), pHsl[2].coerceIn(0.28f, 0.41f))
        }

        val effectiveAccent = if (isDark) {
            hslToArgb(aHsl[0], aHsl[1].coerceIn(0.28f, 0.94f), aHsl[2].coerceIn(0.64f, 0.81f))
        } else {
            hslToArgb(aHsl[0], aHsl[1].coerceIn(0.40f, 0.88f), aHsl[2].coerceIn(0.30f, 0.43f))
        }

        return buildPaletteFromSeeds(
            primary = effectivePrimary,
            secondary = blendArgb(effectivePrimary, effectiveAccent, 0.22f),
            tertiary = effectiveAccent,
            background = effectiveBg,
            isDark = isDark
        )
    }

    /**
     * Resolves a user-chosen background seed into the exact background color rendered in Dark or Light mode.
     * Used by both palette generation and the Appearance tab background tone swatches so light mode previews match reality.
     */
    fun resolveCustomBackground(rawBgArgb: Long, isDark: Boolean): Long {
        val normalized = normalizeOpaque(rawBgArgb)
        if (isDark) {
            val bHsl = rgbToHsl(normalized)
            return hslToArgb(bHsl[0], bHsl[1].coerceIn(0f, 0.42f), bHsl[2].coerceIn(0.03f, 0.11f))
        }
        return when (normalized and 0xFFFFFFL) {
            0x111318L -> 0xFFEEF1F6L // Slate -> cool architectural mist
            0x07080BL -> 0xFFF7F8FAL // Void -> crisp paper white
            0x0D1322L -> 0xFFE9EFF8L // Midnight -> pale ice periwinkle
            0x0E1714L -> 0xFFEBF3EFL // Forest -> soft sage mist
            0x18120DL -> 0xFFF5EEE5L // Umber -> warm parchment sand
            0x16101DL -> 0xFFF2ECF7L // Plum -> delicate lilac tint
            else -> {
                val bHsl = rgbToHsl(normalized)
                hslToArgb(bHsl[0], bHsl[1].coerceIn(0f, 0.34f), 0.94f)
            }
        }
    }

    internal fun buildPaletteFromSeeds(
        primary: Long,
        secondary: Long,
        tertiary: Long,
        background: Long,
        isDark: Boolean
    ): ThemePaletteTokens {
        return if (isDark) {
            val white = 0xFFFFFFFFL
            val black = 0xFF000000L
            val bg = normalizeOpaque(background)
            val surface = blendArgb(bg, white, 0.035f)
            val surfaceVariant = blendArgb(bg, primary, 0.14f)
            val primaryContainer = blendArgb(bg, primary, 0.28f)
            val secondaryContainer = blendArgb(bg, secondary, 0.22f)
            val tertiaryContainer = blendArgb(bg, tertiary, 0.26f)
            val onBg = blendArgb(white, primary, 0.06f)
            val onSurfaceVar = blendArgb(bg, white, 0.72f)
            val border = blendArgb(bg, white, 0.22f)
            ThemePaletteTokens(
                background = bg,
                surface = surface,
                surfaceVariant = surfaceVariant,
                surfaceContainerLowest = blendArgb(bg, black, 0.25f),
                surfaceContainerLow = blendArgb(bg, white, 0.04f),
                surfaceContainer = blendArgb(bg, white, 0.06f),
                surfaceContainerHigh = blendArgb(bg, white, 0.10f),
                surfaceContainerHighest = blendArgb(bg, white, 0.14f),
                outline = blendArgb(bg, white, 0.45f),
                cardBorder = border,
                onBackground = onBg,
                onSurfaceVariant = onSurfaceVar,
                primary = normalizeOpaque(primary),
                onPrimary = bestOnColor(primary),
                primaryContainer = primaryContainer,
                onPrimaryContainer = bestOnColor(primaryContainer, darkInk = bg, lightInk = blendArgb(white, primary, 0.16f)),
                secondary = normalizeOpaque(secondary),
                onSecondary = bestOnColor(secondary),
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = bestOnColor(secondaryContainer, darkInk = bg, lightInk = blendArgb(white, secondary, 0.14f)),
                tertiary = normalizeOpaque(tertiary),
                tertiaryContainer = tertiaryContainer,
                morphGrey = blendArgb(bg, white, 0.42f),
                activeMorphGrey = blendArgb(bg, white, 0.72f),
                lockedDigit = blendArgb(white, primary, 0.03f)
            )
        } else {
            val white = 0xFFFFFFFFL
            val black = 0xFF13161CL
            val bg = normalizeOpaque(background)
            // Elevated cards sit slightly brighter & crisper than the tinted backdrop
            val surface = blendArgb(bg, white, 0.72f)
            val surfaceVariant = blendArgb(blendArgb(bg, black, 0.06f), primary, 0.09f)
            val primaryContainer = blendArgb(white, primary, 0.20f)
            val secondaryContainer = blendArgb(white, secondary, 0.19f)
            val tertiaryContainer = blendArgb(white, tertiary, 0.20f)
            val onBg = blendArgb(black, primary, 0.10f)
            val onSurfaceVar = blendArgb(bg, black, 0.72f)
            val border = blendArgb(blendArgb(bg, black, 0.18f), primary, 0.12f)
            ThemePaletteTokens(
                background = bg,
                surface = surface,
                surfaceVariant = surfaceVariant,
                surfaceContainerLowest = white,
                surfaceContainerLow = blendArgb(bg, white, 0.45f),
                surfaceContainer = bg,
                surfaceContainerHigh = blendArgb(bg, black, 0.055f),
                surfaceContainerHighest = blendArgb(bg, black, 0.095f),
                outline = blendArgb(bg, black, 0.46f),
                cardBorder = border,
                onBackground = onBg,
                onSurfaceVariant = onSurfaceVar,
                primary = normalizeOpaque(primary),
                onPrimary = bestOnColor(primary),
                primaryContainer = primaryContainer,
                onPrimaryContainer = bestOnColor(primaryContainer, darkInk = blendArgb(black, primary, 0.28f), lightInk = white),
                secondary = normalizeOpaque(secondary),
                onSecondary = bestOnColor(secondary),
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = bestOnColor(secondaryContainer, darkInk = blendArgb(black, secondary, 0.24f), lightInk = white),
                tertiary = normalizeOpaque(tertiary),
                tertiaryContainer = tertiaryContainer,
                morphGrey = blendArgb(bg, black, 0.36f),
                activeMorphGrey = blendArgb(bg, black, 0.66f),
                lockedDigit = onBg
            )
        }
    }
}

// --- Built-in Baseline (exact match to original app palette) ---
private val DEFAULT_DARK = ThemePaletteTokens(
    background = 0xFF111318L,
    surface = 0xFF111318L,
    surfaceVariant = 0xFF44474FL,
    surfaceContainerLowest = 0xFF0C0E13L,
    surfaceContainerLow = 0xFF191C22L,
    surfaceContainer = 0xFF1D2026L,
    surfaceContainerHigh = 0xFF282A30L,
    surfaceContainerHighest = 0xFF33353BL,
    outline = 0xFF8E9099L,
    cardBorder = 0xFF44474FL,
    onBackground = 0xFFE2E2E9L,
    onSurfaceVariant = 0xFFC4C6D0L,
    primary = 0xFFB3C9FFL,
    onPrimary = 0xFF1A2E60L,
    primaryContainer = 0xFF334778L,
    onPrimaryContainer = 0xFFDAE2FFL,
    secondary = 0xFFC0C6DCL,
    onSecondary = 0xFF2A3042L,
    secondaryContainer = 0xFF404659L,
    onSecondaryContainer = 0xFFDCE2F9L,
    tertiary = 0xFFE1BBDDL,
    tertiaryContainer = 0xFF593D59L,
    morphGrey = 0xFF6E7177L,
    activeMorphGrey = 0xFFB8BCC2L,
    lockedDigit = 0xFFFFFFFFL
)

private val DEFAULT_LIGHT = ThemePaletteTokens(
    background = 0xFFF9F9FFL,
    surface = 0xFFF9F9FFL,
    surfaceVariant = 0xFFE1E2ECL,
    surfaceContainerLowest = 0xFFFFFFFFL,
    surfaceContainerLow = 0xFFF3F3FAL,
    surfaceContainer = 0xFFEDEDF4L,
    surfaceContainerHigh = 0xFFE7E8EEL,
    surfaceContainerHighest = 0xFFE2E2E9L,
    outline = 0xFF74777FL,
    cardBorder = 0xFFC4C6D0L,
    onBackground = 0xFF1A1B20L,
    onSurfaceVariant = 0xFF44474FL,
    primary = 0xFF495D92L,
    onPrimary = 0xFFFFFFFFL,
    primaryContainer = 0xFFDAE2FFL,
    onPrimaryContainer = 0xFF001848L,
    secondary = 0xFF585E71L,
    onSecondary = 0xFFFFFFFFL,
    secondaryContainer = 0xFFDCE2F9L,
    onSecondaryContainer = 0xFF151B2CL,
    tertiary = 0xFF735572L,
    tertiaryContainer = 0xFFFED7F9L,
    morphGrey = 0xFFA8ACB3L,
    activeMorphGrey = 0xFF5C6068L,
    lockedDigit = 0xFF1A1B20L
)

// --- Project Hail Mary: Eridian Gold, Xenonite Parchment & Astrophage Coral ---
private val HAIL_MARY_DARK = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFFF0B849L,
    secondary = 0xFFB8C4D4L,
    tertiary = 0xFFE87A5DL,
    background = 0xFF121210L,
    isDark = true
)
private val HAIL_MARY_LIGHT = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFF8F5C00L,
    secondary = 0xFF4F5D6EL,
    tertiary = 0xFFB54126L,
    background = 0xFFF3EDE0L,
    isDark = false
)

// --- Interstellar: Gargantua Accretion Amber, Event Horizon Ink & Tesseract Blue ---
private val INTERSTELLAR_DARK = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFFFFB562L,
    secondary = 0xFF99B6D6L,
    tertiary = 0xFFFF8844L,
    background = 0xFF0C0B0AL,
    isDark = true
)
private val INTERSTELLAR_LIGHT = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFF8A4C06L,
    secondary = 0xFF335578L,
    tertiary = 0xFFBA4512L,
    background = 0xFFF1ECE4L,
    isDark = false
)

// --- Outer Wilds: Timber Hearth Campfire Ember, Pine Mist & Nomai Indigo ---
private val OUTER_WILDS_DARK = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFFFF8A4CL,
    secondary = 0xFF6CD4C5L,
    tertiary = 0xFFC5A3F5L,
    background = 0xFF0F1816L,
    isDark = true
)
private val OUTER_WILDS_LIGHT = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFFB54514L,
    secondary = 0xFF17665DL,
    tertiary = 0xFF5E3FA0L,
    background = 0xFFECF2EEL,
    isDark = false
)

// --- Dune: Arrakis Melange Spice & Fremen Blue-within-Blue ---
private val DUNE_DARK = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFFE39354L,
    secondary = 0xFFC9B093L,
    tertiary = 0xFF58B0F2L,
    background = 0xFF16110DL,
    isDark = true
)
private val DUNE_LIGHT = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFF8E4710L,
    secondary = 0xFF64513CL,
    tertiary = 0xFF0860A8L,
    background = 0xFFF4E9D7L,
    isDark = false
)

// --- Blade Runner 2049: Holographic Cyan, Rain Magenta & Sodium Steel ---
private val BLADE_RUNNER_DARK = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFF58E1FFL,
    secondary = 0xFFA2B5CDL,
    tertiary = 0xFFFF6BB5L,
    background = 0xFF0C1018L,
    isDark = true
)
private val BLADE_RUNNER_LIGHT = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFF006485L,
    secondary = 0xFF425670L,
    tertiary = 0xFFB01E65L,
    background = 0xFFE9EFF6L,
    isDark = false
)

// --- Mass Effect: N7 Armor Crimson & Omni-Tool Hologram Cyan ---
private val MASS_EFFECT_DARK = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFFF0645AL,
    secondary = 0xFF97B3CCL,
    tertiary = 0xFF4FC3F7L,
    background = 0xFF0D121AL,
    isDark = true
)
private val MASS_EFFECT_LIGHT = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFFAC2620L,
    secondary = 0xFF39536BL,
    tertiary = 0xFF006AA3L,
    background = 0xFFECEFF5L,
    isDark = false
)

// --- Portal: Aperture Test Chamber Blue & Orange ---
private val PORTAL_DARK = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFF4AB8FFL,
    secondary = 0xFFAAB8C7L,
    tertiary = 0xFFFF9242L,
    background = 0xFF10151BL,
    isDark = true
)
private val PORTAL_LIGHT = ThemeColorMath.buildPaletteFromSeeds(
    primary = 0xFF0068B5L,
    secondary = 0xFF495A6CL,
    tertiary = 0xFFC75000L,
    background = 0xFFEDF2F8L,
    isDark = false
)
