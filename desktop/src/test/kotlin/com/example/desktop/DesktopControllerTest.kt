package com.example.desktop

import com.example.domain.AppThemePreset
import com.example.domain.BaseConverter
import com.example.domain.CalcEvalResult
import com.example.domain.CalcOperator
import com.example.domain.CustomThemeConfig
import com.example.domain.DivisionDisplayMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DesktopControllerTest {

    @Test
    fun `converts decimal to eridian base 6 and copies canonical unicode symbols`() = runTest {
        val controller = DesktopRadixController(
            scope = backgroundScope,
            prefs = InMemoryRadixPreferences(source = 10, target = 6, eridianMode = true)
        )
        controller.onPaste("40")
        advanceUntilIdle()

        assertEquals("104", controller.uiState.value.targetResultText)
        assertEquals("ǀℓ+", controller.uiState.value.copyableOutputText)
    }

    @Test
    fun `supports typing eridian symbols directly into base 6`() = runTest {
        val controller = DesktopRadixController(
            scope = backgroundScope,
            prefs = InMemoryRadixPreferences(source = 6, target = 10)
        )
        controller.onDigitTap('ǀ')
        controller.onDigitTap('ℓ')
        controller.onDigitTap('+')
        controller.onDigitTap('⩝')
        advanceUntilIdle()

        assertTrue(controller.uiState.value.isSourceEridianActive)
        assertEquals("1045", controller.uiState.value.inputText)
        assertEquals("245", controller.uiState.value.targetResultText)
    }

    @Test
    fun `theme mode persists and max base 36 converts accurately`() = runTest {
        val prefs = InMemoryRadixPreferences(source = 36, target = 2, themeMode = DesktopThemeMode.DARK)
        val controller = DesktopRadixController(scope = backgroundScope, prefs = prefs)

        controller.onSelectThemeMode(DesktopThemeMode.LIGHT)
        assertEquals(DesktopThemeMode.LIGHT, prefs.getThemeMode())

        val max36 = "Z".repeat(BaseConverter.BASE36_MAX_INPUT_LENGTH)
        controller.onPaste(max36)
        advanceUntilIdle()
        assertEquals(BaseConverter.convert(max36, 36, 2).targetText, controller.uiState.value.targetResultText)
    }

    @Test
    fun `calculator evaluates hex expression, converts base, and records history`() {
        val calc = DesktopCalculatorController()
        calc.onSelectBase(16)
        calc.onPaste("A + F * 2")
        val eval = calc.uiState.value.evalResult as CalcEvalResult.Success
        assertEquals("28", eval.formattedResult)
        assertEquals("40", eval.decimalText)

        calc.onEquals()
        assertEquals("28", calc.uiState.value.expression)
        assertEquals(1, calc.uiState.value.history.size)

        calc.onSelectBase(6)
        calc.onSetEridianMode(true)
        assertEquals("104", calc.uiState.value.expression)
        assertEquals("ǀℓ+", calc.uiState.value.copyableResultText)

        calc.onOperatorTap(CalcOperator.ADD)
        calc.onDigitTap('ǀ')
        assertEquals("105", (calc.uiState.value.evalResult as CalcEvalResult.Success).formattedResult)
    }

    @Test
    fun `calculator cycles between fraction, base-imal, and remainder modes`() {
        val calc = DesktopCalculatorController()
        calc.onPaste("10/3")
        val res = calc.uiState.value.evalResult as CalcEvalResult.Success
        assertEquals("3.(3)", res.formattedRadix)
        assertEquals("10/3", res.formattedFraction)
        assertEquals("3 1/3", res.formattedMixedFraction)
        // Default mode is FRACTION
        assertEquals("10/3", calc.uiState.value.copyableResultText)

        calc.onToggleDivisionMode() // -> RADIX
        assertEquals("3.(3)", calc.uiState.value.copyableResultText)

        calc.onToggleDivisionMode() // -> REMAINDER
        assertEquals("3 R 1", calc.uiState.value.copyableResultText)

        calc.onSelectBase(6)
        calc.onPaste("1/3")
        calc.onSelectDivisionMode(DivisionDisplayMode.RADIX)
        assertEquals("0.2", calc.uiState.value.copyableResultText)
    }

    @Test
    fun `calculator computes exact and irrational square roots`() {
        val calc = DesktopCalculatorController()
        calc.onSqrtTap()
        calc.onDigitTap('9')
        val exact = calc.uiState.value.evalResult as CalcEvalResult.Success
        assertEquals("3", exact.formattedQuotient)
        assertEquals("3", calc.uiState.value.copyableResultText)

        calc.onClear()
        calc.onSqrtTap()
        calc.onDigitTap('2')
        val approx = calc.uiState.value.evalResult as CalcEvalResult.Success
        assertTrue(approx.isIrrational)
        assertTrue(calc.uiState.value.copyableResultText.startsWith("1.41421356"))
        calc.onEquals()
        assertTrue(calc.uiState.value.history.first().result.startsWith("≈ 1.41421356"))
    }

    @Test
    fun `theme presets and custom palette persist and reset`() = runTest {
        val prefs = InMemoryRadixPreferences()
        val controller = DesktopRadixController(scope = backgroundScope, prefs = prefs)

        controller.onSelectThemePreset(AppThemePreset.OUTER_WILDS)
        assertEquals(AppThemePreset.OUTER_WILDS, controller.uiState.value.themePreset)
        assertEquals(AppThemePreset.OUTER_WILDS, prefs.getThemePreset())

        val custom = CustomThemeConfig(
            primaryArgb = 0xFF6DD9A8L,
            accentArgb = 0xFFFF6BA8L,
            backgroundArgb = 0xFF0E1714L
        )
        controller.onUpdateCustomTheme(custom)
        assertEquals(AppThemePreset.CUSTOM, controller.uiState.value.themePreset)
        assertEquals(custom, prefs.getCustomThemeConfig())

        controller.onResetCustomTheme()
        assertEquals(CustomThemeConfig(), controller.uiState.value.customThemeConfig)
        assertEquals(CustomThemeConfig(), prefs.getCustomThemeConfig())
    }
}
