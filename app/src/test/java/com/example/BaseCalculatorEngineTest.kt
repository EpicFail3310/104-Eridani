package com.example

import com.example.domain.BaseCalculatorEngine
import com.example.domain.CalcEvalResult
import com.example.domain.CalcOperator
import org.junit.Assert.assertEquals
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
    fun `reports remainder on simple division and handles negative results`() {
        val div = BaseCalculatorEngine.evaluate("10/3", 10) as CalcEvalResult.Success
        assertEquals("3", div.formattedResult)
        assertEquals("1", div.formattedRemainder)

        val sub = BaseCalculatorEngine.evaluate("5-12", 10) as CalcEvalResult.Success
        assertEquals("-7", sub.formattedResult)
        assertEquals("-7", sub.decimalText)

        val eridianNeg = BaseCalculatorEngine.formatValueAsEridian("-105")
        assertEquals("−ǀℓ⩝", eridianNeg)
    }

    @Test
    fun `converts expression operands across bases accurately`() {
        val converted = BaseCalculatorEngine.convertExpressionBase("10+15*2", 10, 16)
        assertEquals("A+F*2", converted)

        val backToBin = BaseCalculatorEngine.convertExpressionBase("(A+5)", 16, 2)
        assertEquals("(1010+101)", backToBin)
    }

    @Test
    fun `sanitizes pasted eridian expressions in base 6`() {
        val (expr, sawEridian) = BaseCalculatorEngine.sanitizeExpressionForBase("ǀℓ+⩝", 6)
        assertEquals("10+5", expr)
        assertTrue(sawEridian)

        val res = BaseCalculatorEngine.evaluate(expr, 6) as CalcEvalResult.Success
        assertEquals("15", res.formattedResult) // 6 + 5 = 11 = 15 base 6
        assertEquals("11", res.decimalText)
    }

    @Test
    fun `rejects division by zero and huge exponents safely`() {
        val divZero = BaseCalculatorEngine.evaluate("10/0", 10)
        assertTrue(divZero is CalcEvalResult.Error)

        val hugePow = BaseCalculatorEngine.evaluate("9^9999", 10)
        assertTrue(hugePow is CalcEvalResult.Error)
    }

    @Test
    fun `appendOperator replaces trailing binary operator cleanly`() {
        val replaced = BaseCalculatorEngine.appendOperator("12+", CalcOperator.MUL)
        assertEquals("12*", replaced)

        val unary = BaseCalculatorEngine.appendOperator("", CalcOperator.SUB)
        assertEquals("-", unary)
    }
}
