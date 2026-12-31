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

    @Test
    fun `calculator supports custom nth root editing, cube root, fx ops, and Ans`() {
        val calc = DesktopCalculatorController()

        // Cube root
        calc.onCubeRootTap()
        calc.onDigitTap('2')
        calc.onDigitTap('7')
        assertEquals("3", (calc.uiState.value.evalResult as CalcEvalResult.Success).formattedQuotient)

        // Custom nth root index editing (4th root of 16 = 2)
        calc.onClear()
        calc.onStartOrCommitNthRoot()
        assertTrue(calc.uiState.value.isEditingRootIndex)
        calc.onDigitTap('4')
        calc.onStartOrCommitNthRoot()
        assertEquals("⁴√", calc.uiState.value.expression)
        calc.onDigitTap('1')
        calc.onDigitTap('6')
        assertEquals("2", (calc.uiState.value.evalResult as CalcEvalResult.Success).formattedQuotient)

        // Save Ans and reuse with scientific mode in degrees (DEG is the default!)
        calc.onEquals()
        assertEquals("2", calc.uiState.value.lastAnswer)
        assertTrue(calc.uiState.value.useDegrees)
        calc.onClear()
        calc.onToggleFx()
        assertTrue(calc.uiState.value.isFxExpanded)
        calc.onFunctionTap("sin")
        calc.onDigitTap('9')
        calc.onDigitTap('0')
        calc.onParenthesisTap()
        calc.onOperatorTap(CalcOperator.ADD)
        calc.onAnsTap()
        assertEquals("3", (calc.uiState.value.evalResult as CalcEvalResult.Success).formattedQuotient)

        // Bitwise XOR works directly without switching sub-tabs
        calc.onClear()
        calc.onDigitTap('6')
        calc.onOperatorTap(CalcOperator.BIT_XOR)
        calc.onDigitTap('3')
        assertEquals("5", (calc.uiState.value.evalResult as CalcEvalResult.Success).formattedQuotient)
    }

    @Test
    fun `converter and calculator support mid-input cursor editing`() = runTest {
        val converter = DesktopRadixController(
            scope = backgroundScope,
            prefs = InMemoryRadixPreferences(source = 10, target = 16)
        )
        converter.onPaste("13")
        advanceUntilIdle()
        converter.onMoveCursorLeft()
        converter.onDigitTap('2')
        advanceUntilIdle()
        assertEquals("123", converter.uiState.value.inputText)
        assertEquals(2, converter.uiState.value.cursorIndex)
        converter.onBackspace()
        advanceUntilIdle()
        assertEquals("13", converter.uiState.value.inputText)

        val calc = DesktopCalculatorController()
        calc.onPaste("1+3")
        calc.onSetCursorIndex(1)
        calc.onDigitTap('0')
        assertEquals("10+3", calc.uiState.value.expression)
        assertEquals("13", (calc.uiState.value.evalResult as CalcEvalResult.Success).formattedQuotient)
        calc.onBackspace()
        assertEquals("1+3", calc.uiState.value.expression)
        assertEquals("4", (calc.uiState.value.evalResult as CalcEvalResult.Success).formattedQuotient)
    }

    @Test
    fun `calculator reuses irrational history entries and preserves suffix on paste`() {
        val calc = DesktopCalculatorController()
        calc.onSqrtTap()
        calc.onDigitTap('2')
        calc.onEquals()
        val entry = calc.uiState.value.history.first()
        assertTrue(entry.result.startsWith("≈ "))
        assertTrue(!entry.plainResult.startsWith("≈"))

        calc.onClear()
        calc.onUseHistoryEntry(entry)
        assertTrue(calc.uiState.value.evalResult is CalcEvalResult.Success)

        // Switching base also works cleanly when reusing irrational history entry
        calc.onSelectBase(16)
        calc.onUseHistoryEntry(entry)
        assertTrue(calc.uiState.value.evalResult is CalcEvalResult.Success)
        assertTrue(!calc.uiState.value.expression.contains('≈'))
        assertTrue(!calc.uiState.value.expression.contains('…'))

        // Mid-expression paste clamps inserted chunk instead of slicing suffix
        calc.onClear()
        calc.onPaste("1+2")
        calc.onSetCursorIndex(1)
        calc.onPaste("9".repeat(200))
        assertTrue(calc.uiState.value.expression.endsWith("+2"))
    }
}

