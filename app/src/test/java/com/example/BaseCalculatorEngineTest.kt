package com.example

import com.example.domain.BaseCalculatorEngine
import com.example.domain.CalcEvalResult
import com.example.domain.CalcOperator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BaseCalculatorEngineTest {

    @Test
    fun `evaluates arithmetic in binary hex and base 36 with precedence`() {
        val hex = BaseCalculatorEngine.evaluate("A+F*2", 16) as CalcEvalResult.Success
        assertEquals("28", hex.formattedResult) // 10 + 15*2 = 40 = 0x28
        assertEquals("40", hex.decimalText)

        val bin = BaseCalculatorEngine.evaluate("(101+11)*10", 2) as CalcEvalResult.Success
        assertEquals("10000", bin.formattedResult) // (5+3)*2 = 16
        assertEquals("16", bin.decimalText)

        val b36 = BaseCalculatorEngine.evaluate("Z+1", 36) as CalcEvalResult.Success
        assertEquals("10", b36.formattedResult)
        assertEquals("36", b36.decimalText)
    }

    @Test
    fun `reports remainder, common fraction, mixed fraction, and repeating radix`() {
        val div = BaseCalculatorEngine.evaluate("10/3", 10) as CalcEvalResult.Success
        assertEquals("3", div.formattedQuotient)
        assertEquals("1", div.formattedRemainder)
        assertEquals("3", div.formattedDivisor)
        assertEquals("10/3", div.formattedFraction)
        assertEquals("3 1/3", div.formattedMixedFraction)
        assertEquals("3.(3)", div.formattedRadix)
        assertTrue(div.isRepeatingOrTruncated)

        val sub = BaseCalculatorEngine.evaluate("5-12", 10) as CalcEvalResult.Success
        assertEquals("-7", sub.formattedResult)
        assertEquals("-7", sub.decimalText)

        val eridianNeg = BaseCalculatorEngine.formatValueAsEridian("-105.2")
        assertEquals("−ǀℓ⩝.V", eridianNeg)
    }

    @Test
    fun `exact rational arithmetic handles fractions and base-imal termination`() {
        val sum10 = BaseCalculatorEngine.evaluate("1/2+1/3", 10) as CalcEvalResult.Success
        assertEquals("5/6", sum10.formattedFraction)
        assertEquals("0.8(3)", sum10.formattedRadix)

        // 1/3 terminates cleanly as 0.2 in base 6!
        val thirdB6 = BaseCalculatorEngine.evaluate("1/3", 6) as CalcEvalResult.Success
        assertEquals("0.2", thirdB6.formattedRadix)
        assertFalse(thirdB6.isRepeatingOrTruncated)

        // 1/3 repeats as 0.(01) in binary!
        val thirdB2 = BaseCalculatorEngine.evaluate("1/11", 2) as CalcEvalResult.Success
        assertEquals("0.(01)", thirdB2.formattedRadix)
        assertTrue(thirdB2.isRepeatingOrTruncated)

        // Radix input in hex: 1.A = 1 + 10/16 = 1.625
        val hexFrac = BaseCalculatorEngine.evaluate("1.A", 16) as CalcEvalResult.Success
        assertEquals("1.625", hexFrac.decimalText)
        assertEquals("D/8", hexFrac.formattedFraction)

        // Negative integer exponent
        val negPow = BaseCalculatorEngine.evaluate("2^-3", 10) as CalcEvalResult.Success
        assertEquals("1/8", negPow.formattedFraction)
        assertEquals("0.125", negPow.formattedRadix)
    }

    @Test
    fun `converts expression operands including fractions across bases`() {
        val converted = BaseCalculatorEngine.convertExpressionBase("10+15*2", 10, 16)
        assertEquals("A+F*2", converted)

        val backToBin = BaseCalculatorEngine.convertExpressionBase("(A+5)", 16, 2)
        assertEquals("(1010+101)", backToBin)

        val fracToB2 = BaseCalculatorEngine.convertExpressionBase("1.5+0.25", 10, 2)
        assertEquals("1.1+0.01", fracToB2)

        val fracToB6 = BaseCalculatorEngine.convertExpressionBase("1.5", 10, 6)
        assertEquals("1.3", fracToB6)
    }

    @Test
    fun `sanitizes pasted eridian expressions in base 6 including radix point`() {
        val (expr, sawEridian) = BaseCalculatorEngine.sanitizeExpressionForBase("ǀℓ.V+⩝", 6)
        assertEquals("10.2+5", expr)
        assertTrue(sawEridian)

        val res = BaseCalculatorEngine.evaluate(expr, 6) as CalcEvalResult.Success
        assertEquals("15.2", res.formattedRadix)
    }

    @Test
    fun `rejects division by zero and huge exponents safely`() {
        val divZero = BaseCalculatorEngine.evaluate("10/0", 10)
        assertTrue(divZero is CalcEvalResult.Error)

        val hugePow = BaseCalculatorEngine.evaluate("9^9999", 10)
        assertTrue(hugePow is CalcEvalResult.Error)
    }

    @Test
    fun `appendOperator and appendDecimalPoint behave cleanly`() {
        val replaced = BaseCalculatorEngine.appendOperator("12+", CalcOperator.MUL)
        assertEquals("12*", replaced)

        val unary = BaseCalculatorEngine.appendOperator("", CalcOperator.SUB)
        assertEquals("-", unary)

        assertEquals("0.", BaseCalculatorEngine.appendDecimalPoint("", 10))
        assertEquals("12.3", BaseCalculatorEngine.appendDecimalPoint("12.3", 10))
        assertEquals("12.3+0.", BaseCalculatorEngine.appendDecimalPoint("12.3+", 10))
        assertEquals("1.A", BaseCalculatorEngine.appendDecimalPoint("1.A", 16))
    }

    @Test
    fun `parses common fractions for stacked display and uses slash for division`() {
        assertEquals("/", CalcOperator.DIV.displaySymbol)
        assertEquals("3 / 5", BaseCalculatorEngine.formatDisplayExpression("3/5"))

        val segments = BaseCalculatorEngine.parseDisplaySegments("3/5+7/4", 10)
        assertEquals(3, segments.size)
        assertEquals(com.example.domain.ExprSegment.Fraction("3", "5"), segments[0])
        assertEquals(com.example.domain.ExprSegment.Text(" + "), segments[1])
        assertEquals(com.example.domain.ExprSegment.Fraction("7", "4"), segments[2])

        val paren = BaseCalculatorEngine.parseDisplaySegments("(1+2)/(3+4)", 10)
        assertEquals(listOf(com.example.domain.ExprSegment.Fraction("1+2", "3+4")), paren)

        val partial = BaseCalculatorEngine.parseDisplaySegments("3/", 10)
        assertEquals(listOf(com.example.domain.ExprSegment.Fraction("3", "")), partial)

        val sqrtFrac = BaseCalculatorEngine.parseDisplaySegments("1/√4+√9/3", 10)
        assertEquals(3, sqrtFrac.size)
        assertEquals(com.example.domain.ExprSegment.Fraction("1", "√4"), sqrtFrac[0])
        assertEquals(com.example.domain.ExprSegment.Fraction("√9", "3"), sqrtFrac[2])
    }

    @Test
    fun `evaluates exact and approximate square roots and nth roots across bases`() {
        val exactInt = BaseCalculatorEngine.evaluate("√9", 10) as CalcEvalResult.Success
        assertEquals("3", exactInt.formattedQuotient)
        assertFalse(exactInt.isIrrational)
        assertTrue(exactInt.rational.isInteger)

        val exactFrac = BaseCalculatorEngine.evaluate("√(9/4)", 10) as CalcEvalResult.Success
        assertEquals("3/2", exactFrac.formattedFraction)
        assertEquals("1.5", exactFrac.formattedRadix)
        assertFalse(exactFrac.isIrrational)

        // 100 in base 6 is 36 -> sqrt is 6 = 10 in base 6
        val b6 = BaseCalculatorEngine.evaluate("√100", 6) as CalcEvalResult.Success
        assertEquals("10", b6.formattedQuotient)
        assertEquals("6", b6.decimalText)
        assertFalse(b6.isIrrational)

        // 100 in base 16 is 256 -> sqrt is 16 = 10 in base 16
        val b16 = BaseCalculatorEngine.evaluate("√100", 16) as CalcEvalResult.Success
        assertEquals("10", b16.formattedQuotient)
        assertEquals("16", b16.decimalText)
        assertFalse(b16.isIrrational)

        // Implicit multiplication and nested roots
        assertEquals("6", (BaseCalculatorEngine.evaluate("2√9", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("-3", (BaseCalculatorEngine.evaluate("-√9", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("2", (BaseCalculatorEngine.evaluate("√√16", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("6", (BaseCalculatorEngine.evaluate("√(9+16)+1", 10) as CalcEvalResult.Success).formattedQuotient)

        // Irrational square root
        val sqrt2 = BaseCalculatorEngine.evaluate("√2", 10) as CalcEvalResult.Success
        assertTrue(sqrt2.isIrrational)
        assertTrue(sqrt2.isRepeatingOrTruncated)
        assertTrue(sqrt2.formattedRadix.startsWith("1.41421356"))
        assertFalse(sqrt2.hasRemainder)

        // Negative square root rejected
        assertTrue(BaseCalculatorEngine.evaluate("√-4", 10) is CalcEvalResult.Error)
        assertTrue(BaseCalculatorEngine.evaluate("(-4)^(1/2)", 10) is CalcEvalResult.Error)

        // Rational nth roots via exponent
        val cubeExact = BaseCalculatorEngine.evaluate("8^(1/3)", 10) as CalcEvalResult.Success
        assertEquals("2", cubeExact.formattedQuotient)
        assertFalse(cubeExact.isIrrational)

        val cubeNeg = BaseCalculatorEngine.evaluate("(-8)^(1/3)", 10) as CalcEvalResult.Success
        assertEquals("-2", cubeNeg.formattedQuotient)
        assertFalse(cubeNeg.isIrrational)

        val twoThirds = BaseCalculatorEngine.evaluate("27^(2/3)", 10) as CalcEvalResult.Success
        assertEquals("9", twoThirds.formattedQuotient)
        assertFalse(twoThirds.isIrrational)

        val cubeApprox = BaseCalculatorEngine.evaluate("2^(1/3)", 10) as CalcEvalResult.Success
        assertTrue(cubeApprox.isIrrational)
        assertTrue(cubeApprox.formattedRadix.startsWith("1.25992104"))

        // appendSqrt helper & sanitization
        assertEquals("√", BaseCalculatorEngine.appendSqrt(""))
        assertEquals("2√", BaseCalculatorEngine.appendSqrt("2"))
        assertEquals("1.0√", BaseCalculatorEngine.appendSqrt("1."))
        assertEquals("√100", BaseCalculatorEngine.sanitizeExpressionForBase("√100", 6).first)
    }

    @Test
    fun `parses superscript power and indexed root display segments`() {
        val pow = BaseCalculatorEngine.parseDisplaySegments("2^3", 10)
        assertEquals(listOf(com.example.domain.ExprSegment.Power("2", "3")), pow)

        val partialPow = BaseCalculatorEngine.parseDisplaySegments("2^", 10)
        assertEquals(listOf(com.example.domain.ExprSegment.Power("2", "")), partialPow)

        val groupedPow = BaseCalculatorEngine.parseDisplaySegments("2^(3+1)", 10)
        assertEquals(listOf(com.example.domain.ExprSegment.Power("2", "3+1")), groupedPow)

        val powFrac = BaseCalculatorEngine.parseDisplaySegments("2^3/4", 10)
        assertEquals(listOf(com.example.domain.ExprSegment.Fraction("2^3", "4")), powFrac)

        val sqrt = BaseCalculatorEngine.parseDisplaySegments("√9", 10)
        assertEquals(listOf(com.example.domain.ExprSegment.Root(null, "9")), sqrt)

        val cbrt = BaseCalculatorEngine.parseDisplaySegments("∛27", 10)
        assertEquals(listOf(com.example.domain.ExprSegment.Root("3", "27")), cbrt)

        val fourthRoot = BaseCalculatorEngine.parseDisplaySegments("⁴√16", 10)
        assertEquals(listOf(com.example.domain.ExprSegment.Root("4", "16")), fourthRoot)

        val partialRoot = BaseCalculatorEngine.parseDisplaySegments("³√", 10)
        assertEquals(listOf(com.example.domain.ExprSegment.Root("3", "")), partialRoot)
    }

    @Test
    fun `evaluates indexed roots, scientific functions, constants, factorial, and bitwise ops`() {
        assertEquals("3", (BaseCalculatorEngine.evaluate("∛27", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("-3", (BaseCalculatorEngine.evaluate("∛-27", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("2", (BaseCalculatorEngine.evaluate("⁴√16", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("2", (BaseCalculatorEngine.evaluate("⁵√32", 10) as CalcEvalResult.Success).formattedQuotient)

        assertEquals("0", (BaseCalculatorEngine.evaluate("sin(0)", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("1", (BaseCalculatorEngine.evaluate("sin(90)", 10, useDegrees = true) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("1", (BaseCalculatorEngine.evaluate("cos(0)", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("0", (BaseCalculatorEngine.evaluate("ln(1)", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("2", (BaseCalculatorEngine.evaluate("log(100)", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("3", (BaseCalculatorEngine.evaluate("log2(8)", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("5", (BaseCalculatorEngine.evaluate("abs(-5)", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("3", (BaseCalculatorEngine.evaluate("floor(3.9)", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("4", (BaseCalculatorEngine.evaluate("ceil(3.1)", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("120", (BaseCalculatorEngine.evaluate("5!", 10) as CalcEvalResult.Success).formattedQuotient)

        val pi = BaseCalculatorEngine.evaluate("π", 10) as CalcEvalResult.Success
        assertTrue(pi.isIrrational)
        assertTrue(pi.formattedRadix.startsWith("3.14159265"))

        // Bitwise operators
        assertEquals("10", (BaseCalculatorEngine.evaluate("12&10", 16) as CalcEvalResult.Success).formattedQuotient) // 0x12 & 0x10 = 0x10
        assertEquals("16", (BaseCalculatorEngine.evaluate("12|4", 16) as CalcEvalResult.Success).formattedQuotient) // 0x12 | 0x04 = 0x16
        assertEquals("6", (BaseCalculatorEngine.evaluate("10⊕12", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("1010", (BaseCalculatorEngine.evaluate("101≪1", 2) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("10", (BaseCalculatorEngine.evaluate("101≫1", 2) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("-6", (BaseCalculatorEngine.evaluate("~(5)", 10) as CalcEvalResult.Success).formattedQuotient)
    }

    @Test
    fun `wraps trailing operand for abs, floor, and ceil while keeping prefix mode otherwise`() {
        assertEquals("abs(", BaseCalculatorEngine.wrapOrAppendFunction("", "abs", 10))
        assertEquals("2+abs(", BaseCalculatorEngine.wrapOrAppendFunction("2+", "abs", 10))
        assertEquals("abs(-5)", BaseCalculatorEngine.wrapOrAppendFunction("-5", "abs", 10))
        assertEquals("5", (BaseCalculatorEngine.evaluate("abs(-5)", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("2+abs(-5)", BaseCalculatorEngine.wrapOrAppendFunction("2+-5", "abs", 10))
        assertEquals("7", (BaseCalculatorEngine.evaluate("2+abs(-5)", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("abs(3-9)", BaseCalculatorEngine.wrapOrAppendFunction("(3-9)", "abs", 10))
        assertEquals("6", (BaseCalculatorEngine.evaluate("abs(3-9)", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("A", (BaseCalculatorEngine.evaluate("abs(-A)", 16) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("floor(-3.2)", BaseCalculatorEngine.wrapOrAppendFunction("-3.2", "floor", 10))
        assertEquals("-4", (BaseCalculatorEngine.evaluate("floor(-3.2)", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("ceil(3.2)", BaseCalculatorEngine.wrapOrAppendFunction("3.2", "ceil", 10))
        assertEquals("4", (BaseCalculatorEngine.evaluate("ceil(3.2)", 10) as CalcEvalResult.Success).formattedQuotient)
        assertEquals("2sin(", BaseCalculatorEngine.wrapOrAppendFunction("2", "sin", 10))
    }

    @Test
    fun `parses editable segments with exact source indices and steps cursor over tokens`() {
        val expr = "3/5+2^3+⁴√16"
        val segs = BaseCalculatorEngine.parseEditableSegments(expr, 10)
        assertEquals(5, segs.size)

        val frac = segs[0] as com.example.domain.EditableSegment.Fraction
        assertEquals("3", expr.substring(frac.numStart, frac.numEnd))
        assertEquals("5", expr.substring(frac.denStart, frac.denEnd))
        assertEquals('/', expr[frac.slashIndex])

        val pow = segs[2] as com.example.domain.EditableSegment.Power
        assertEquals("2", expr.substring(pow.baseStart, pow.baseEnd))
        assertEquals("3", expr.substring(pow.expStart, pow.expEnd))
        assertEquals('^', expr[pow.caretIndex])

        val root = segs[4] as com.example.domain.EditableSegment.Root
        assertEquals("4", root.index)
        assertEquals("16", expr.substring(root.radicandStart, root.radicandEnd))
        assertEquals('√', expr[root.prefixEnd - 1])

        // Cursor stepping skips inside sin( and ⁴√ prefixes
        val fnExpr = "sin(90)+⁴√16"
        assertEquals(4, BaseCalculatorEngine.stepCursorRight(fnExpr, 0))
        assertEquals(0, BaseCalculatorEngine.stepCursorLeft(fnExpr, 4))
        assertEquals(10, BaseCalculatorEngine.stepCursorRight(fnExpr, 8))
        assertEquals(8, BaseCalculatorEngine.stepCursorLeft(fnExpr, 10))
    }

    @Test
    fun `computes high-degree irrational roots in large bases without hanging`() {
        val start = System.currentTimeMillis()
        val result = BaseCalculatorEngine.evaluate("⁶⁴√2", 36)
        val elapsedMs = System.currentTimeMillis() - start
        assertTrue("Expected fast evaluation (<2000ms), got ${elapsedMs}ms", elapsedMs < 2000L)
        assertTrue(result is CalcEvalResult.Success)
        val ok = result as CalcEvalResult.Success
        assertTrue(ok.isIrrational)
        val expected = Math.pow(2.0, 1.0 / 64.0)
        assertEquals(expected, ok.rational.toDouble(), 1e-6)
    }
}

