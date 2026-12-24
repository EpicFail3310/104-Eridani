package com.example

import com.example.domain.AppThemePreset
import com.example.domain.CustomThemeConfig
import com.example.domain.ThemeColorMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppColorThemeTest {

    @Test
    fun `all presets resolve readable dark and light palettes`() {
        val custom = CustomThemeConfig(
            primaryArgb = 0xFF42D6A4L,
            accentArgb = 0xFFFF6F91L,
            backgroundArgb = 0xFF0C1418L
        )
        AppThemePreset.entries.forEach { preset ->
            val dark = preset.resolvePalette(isDark = true, customConfig = custom)
            val light = preset.resolvePalette(isDark = false, customConfig = custom)

            assertTrue(
                "${preset.name} dark text contrast",
                ThemeColorMath.contrastRatio(dark.background, dark.onBackground) >= 7.0
            )
            assertTrue(
                "${preset.name} light text contrast",
                ThemeColorMath.contrastRatio(light.background, light.onBackground) >= 7.0
            )
            assertTrue(
                "${preset.name} dark primary button contrast",
                ThemeColorMath.contrastRatio(dark.primary, dark.onPrimary) >= 4.5
            )
            assertTrue(
                "${preset.name} light primary button contrast",
                ThemeColorMath.contrastRatio(light.primary, light.onPrimary) >= 4.5
            )
        }
    }

    @Test
    fun `hex parsing and hsl roundtrip work cleanly`() {
        assertEquals(0xFFFF8800L, ThemeColorMath.parseHexColor("#FF8800"))
        assertEquals(0xFFFF8800L, ThemeColorMath.parseHexColor("f80"))
        assertEquals("#FF8800", ThemeColorMath.argbToHex(0xFFFF8800L))
        assertNull(ThemeColorMath.parseHexColor("not-a-color"))

        val hsl = ThemeColorMath.rgbToHsl(0xFF4AB8FFL)
        val roundTrip = ThemeColorMath.hslToArgb(hsl[0], hsl[1], hsl[2])
        assertNotNull(roundTrip)
        assertEquals(0xFF4AB8FFL, roundTrip)
    }

    @Test
    fun `default preset preserves baseline colors`() {
        val dark = AppThemePreset.DEFAULT.resolvePalette(isDark = true)
        assertEquals(0xFF111318L, dark.background)
        assertEquals(0xFFB3C9FFL, dark.primary)

        val light = AppThemePreset.DEFAULT.resolvePalette(isDark = false)
        assertEquals(0xFFF9F9FFL, light.background)
        assertEquals(0xFF495D92L, light.primary)
    }

    @Test
    fun `custom background presets resolve distinct light and dark colors with high contrast`() {
        val lightValues = CustomThemeConfig.BACKGROUND_PRESETS.map { (_, rawBg) ->
            val darkBg = ThemeColorMath.resolveCustomBackground(rawBg, isDark = true)
            val lightBg = ThemeColorMath.resolveCustomBackground(rawBg, isDark = false)

            assertTrue(ThemeColorMath.relativeLuminance(darkBg) < 0.05)
            assertTrue(lightBg != darkBg)
            assertTrue(ThemeColorMath.relativeLuminance(lightBg) > 0.7)

            val onLight = ThemeColorMath.bestOnColor(lightBg)
            val onDark = ThemeColorMath.bestOnColor(darkBg)
            assertTrue(ThemeColorMath.contrastRatio(lightBg, onLight) >= 4.5)
            assertTrue(ThemeColorMath.contrastRatio(darkBg, onDark) >= 4.5)
            lightBg
        }
        assertEquals(CustomThemeConfig.BACKGROUND_PRESETS.size, lightValues.toSet().size)
    }
}
