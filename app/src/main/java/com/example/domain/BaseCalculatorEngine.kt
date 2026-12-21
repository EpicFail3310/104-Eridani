package com.example.domain

import java.math.BigInteger

enum class CalcOperator(val symbol: Char, val displaySymbol: String, val precedence: Int, val rightAssociative: Boolean = false) {
    ADD('+', "+", 1),
    SUB('-', "−", 1),
    MUL('*', "×", 2),
    DIV('/', "÷", 2),
    MOD('%', "%", 2),
    POW('^', "^", 3, rightAssociative = true);

    companion object {
        fun fromChar(ch: Char): CalcOperator? = when (ch) {
            '+' -> ADD
            '-', '−' -> SUB
            '*', '×', '·' -> MUL
            '/', '÷' -> DIV
            '%' -> MOD
            '^' -> POW
            else -> null
        }

        fun isOperatorChar(ch: Char): Boolean = fromChar(ch) != null
    }
}

sealed interface CalcEvalResult {
    data class Success(
        val value: BigInteger,
        val formattedResult: String,
        val decimalText: String,
        val remainder: BigInteger? = null,
        val formattedRemainder: String? = null
    ) : CalcEvalResult

    data class Error(val message: String) : CalcEvalResult
    data object Empty : CalcEvalResult
}

data class CalcHistoryEntry(
    val id: Long,
    val base: Int,
    val expression: String,
    val result: String,
    val decimalResult: String,
    val isEridian: Boolean = false
)

object BaseCalculatorEngine {

    private const val MAX_EXPONENT = 1024
    private const val MAX_RESULT_BITS = 4096

    /**
     * Converts every number token in [expression] from [oldBase] to [newBase],
     * preserving operators and parentheses.
     */
    fun convertExpressionBase(expression: String, oldBase: Int, newBase: Int): String {
        if (expression.isEmpty() || oldBase == newBase) return expression
        val out = StringBuilder(expression.length)
        var i = 0
        while (i < expression.length) {
            val ch = expression[i]
            if (isOperandChar(ch, oldBase)) {
                val start = i
                while (i < expression.length && isOperandChar(expression[i], oldBase)) {
                    i++
                }
                val token = expression.substring(start, i)
                val parsed = runCatching { BigInteger(token, oldBase) }.getOrNull()
                if (parsed != null) {
                    out.append(parsed.toString(newBase).uppercase())
                } else {
                    out.append(token)
                }
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }

    /**
     * Normalizes pasted clipboard text into a clean calculator expression for [base].
     * Recognizes Eridian Unicode symbols when [base] == 6.
     */
    fun sanitizeExpressionForBase(raw: String, base: Int): Pair<String, Boolean> {
        var sawEridian = false
        val out = StringBuilder()
        for (ch in raw) {
            val op = CalcOperator.fromChar(ch)
            when {
                op != null -> out.append(op.symbol)
                ch == '(' || ch == ')' -> out.append(ch)
                ch.isWhitespace() -> Unit
                base == 6 -> {
                    val senary = BaseConverter.sanitizeSenaryInput(ch.toString())
                    if (senary.digits.isNotEmpty()) {
                        out.append(senary.digits)
                        if (senary.containedEridianSymbols) sawEridian = true
                    }
                }
                else -> {
                    val upper = ch.uppercaseChar()
                    if (BaseConverter.isValidCharForBase(upper, base)) {
                        out.append(upper)
                    }
                }
            }
        }
        return out.toString() to sawEridian
    }

    /**
     * Formats an expression with nice math symbols (`−`, `×`, `÷`) for human display.
     */
    fun formatDisplayExpression(expression: String): String {
        val out = StringBuilder(expression.length + 8)
        for (i in expression.indices) {
            val ch = expression[i]
            val op = CalcOperator.fromChar(ch)
            if (op != null) {
                val isUnaryMinus = op == CalcOperator.SUB && isUnaryPosition(expression, i)
                if (isUnaryMinus) {
                    out.append('−')
                } else {
                    if (out.isNotEmpty() && out.last() != ' ' && out.last() != '(') {
                        out.append(' ')
                    }
                    out.append(op.displaySymbol)
                    out.append(' ')
                }
            } else {
                out.append(ch)
            }
        }
        return out.toString().trim()
    }

    /**
     * Formats a base-6 result (possibly negative) as canonical Eridian symbols.
     */
    fun formatValueAsEridian(valueText: String): String {
        val negative = valueText.startsWith("-") || valueText.startsWith("−")
        val absText = if (negative) valueText.substring(1) else valueText
        val eridian = BaseConverter.formatAsEridian(absText)
        return if (negative) "−$eridian" else eridian
    }

    fun formatBigIntInBase(value: BigInteger, base: Int): String {
        val raw = value.abs().toString(base).uppercase()
        return if (value.signum() < 0) "-$raw" else raw
    }

    /**
     * Appends an operator token cleanly (replacing a trailing binary operator if needed).
     */
    fun appendOperator(expression: String, op: CalcOperator): String {
        if (expression.isEmpty()) {
            return if (op == CalcOperator.SUB) "-" else ""
        }
        val last = expression.last()
        if (last == '(') {
            return if (op == CalcOperator.SUB) "$expression-" else expression
        }
        val lastOp = CalcOperator.fromChar(last)
        return if (lastOp != null) {
            // Avoid stripping a unary minus after '(' or operator
            if (lastOp == CalcOperator.SUB && isUnaryPosition(expression, expression.lastIndex)) {
                expression
            } else {
                expression.dropLast(1) + op.symbol
            }
        } else {
            expression + op.symbol
        }
    }

    /**
     * Smart parenthesis insertion: inserts '(' after empty/operator/'(', else ')' when unclosed.
     */
    fun appendSmartParenthesis(expression: String): String {
        val openCount = expression.count { it == '(' }
        val closeCount = expression.count { it == ')' }
        val last = expression.lastOrNull()
        val shouldOpen = last == null || last == '(' || CalcOperator.isOperatorChar(last)
        return if (shouldOpen || openCount <= closeCount) {
            "$expression("
        } else {
            "$expression)"
        }
    }

    /**
     * Evaluates [expression] in [base] (2..36) using exact BigInteger arithmetic
     * with standard operator precedence and parentheses.
     *
     * When the top-level operation is a single division `A / B` with non-zero remainder,
     * also returns the remainder in the result for extra clarity.
     */
    fun evaluate(expression: String, base: Int): CalcEvalResult {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return CalcEvalResult.Empty

        val tokens = try {
            tokenize(trimmed, base)
        } catch (e: IllegalArgumentException) {
            return CalcEvalResult.Error(e.message ?: "Invalid expression")
        }
        if (tokens.isEmpty()) return CalcEvalResult.Empty

        // Check for a top-level simple A / B division so we can report the remainder
        val simpleDivRemainder = computeTopLevelRemainderIfApplicable(tokens)

        val rpn = try {
            toRpn(tokens)
        } catch (e: IllegalArgumentException) {
            return CalcEvalResult.Error(e.message ?: "Invalid syntax")
        }

        val value = try {
            evalRpn(rpn)
        } catch (e: ArithmeticException) {
            return CalcEvalResult.Error(e.message ?: "Math error")
        } catch (e: IllegalArgumentException) {
            return CalcEvalResult.Error(e.message ?: "Invalid expression")
        }

        val formatted = formatBigIntInBase(value, base)
        val decText = value.toString(10)
        val nonZeroRem = simpleDivRemainder?.takeIf { it.signum() != 0 }
        return CalcEvalResult.Success(
            value = value,
            formattedResult = formatted,
            decimalText = decText,
            remainder = nonZeroRem,
            formattedRemainder = nonZeroRem?.let { formatBigIntInBase(it, base) }
        )
    }

    private sealed interface Token {
        data class NumberToken(val value: BigInteger) : Token
        data class OpToken(val op: CalcOperator) : Token
        data object LParen : Token
        data object RParen : Token
    }

    private fun isOperandChar(ch: Char, base: Int): Boolean =
        BaseConverter.isValidCharForBase(ch, base)

    private fun isUnaryPosition(expression: String, index: Int): Boolean {
        if (index == 0) return true
        val prev = expression[index - 1]
        return prev == '(' || CalcOperator.isOperatorChar(prev)
    }

    private fun tokenize(expression: String, base: Int): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < expression.length) {
            val ch = expression[i]
            when {
                ch.isWhitespace() -> i++
                ch == '(' -> {
                    // Implicit multiplication for e.g. 2(3+4) or )(
                    val prev = tokens.lastOrNull()
                    if (prev is Token.NumberToken || prev is Token.RParen) {
                        tokens += Token.OpToken(CalcOperator.MUL)
                    }
                    tokens += Token.LParen
                    i++
                }
                ch == ')' -> {
                    tokens += Token.RParen
                    i++
                }
                else -> {
                    val op = CalcOperator.fromChar(ch)
                    if (op != null) {
                        val prev = tokens.lastOrNull()
                        val isUnaryMinus = op == CalcOperator.SUB &&
                            (prev == null || prev is Token.LParen || prev is Token.OpToken)
                        if (isUnaryMinus) {
                            // If followed immediately by digits, parse as negative literal
                            if (i + 1 < expression.length && isOperandChar(expression[i + 1], base)) {
                                i++
                                val start = i
                                while (i < expression.length && isOperandChar(expression[i], base)) {
                                    i++
                                }
                                val raw = expression.substring(start, i)
                                tokens += Token.NumberToken(BigInteger(raw, base).negate())
                            } else if (i + 1 < expression.length && expression[i + 1] == '(') {
                                // Represent -(...) as (0 - 1) * (...)
                                tokens += Token.NumberToken(BigInteger.ONE.negate())
                                tokens += Token.OpToken(CalcOperator.MUL)
                                i++
                            } else {
                                throw IllegalArgumentException("Incomplete expression")
                            }
                        } else {
                            tokens += Token.OpToken(op)
                            i++
                        }
                    } else if (isOperandChar(ch, base)) {
                        val prev = tokens.lastOrNull()
                        if (prev is Token.RParen) {
                            tokens += Token.OpToken(CalcOperator.MUL)
                        }
                        val start = i
                        while (i < expression.length && isOperandChar(expression[i], base)) {
                            i++
                        }
                        val raw = expression.substring(start, i)
                        tokens += Token.NumberToken(BigInteger(raw, base))
                    } else {
                        throw IllegalArgumentException("Invalid character '$ch' for Base $base")
                    }
                }
            }
        }
        return tokens
    }

    private fun toRpn(tokens: List<Token>): List<Token> {
        val output = mutableListOf<Token>()
        val ops = ArrayDeque<Token>()
        for (token in tokens) {
            when (token) {
                is Token.NumberToken -> output += token
                is Token.OpToken -> {
                    while (ops.isNotEmpty()) {
                        val top = ops.last()
                        if (top is Token.OpToken) {
                            val higher = top.op.precedence > token.op.precedence
                            val equalLeft = top.op.precedence == token.op.precedence && !token.op.rightAssociative
                            if (higher || equalLeft) {
                                output += ops.removeLast()
                                continue
                            }
                        }
                        break
                    }
                    ops.addLast(token)
                }
                Token.LParen -> ops.addLast(token)
                Token.RParen -> {
                    var matched = false
                    while (ops.isNotEmpty()) {
                        val popped = ops.removeLast()
                        if (popped is Token.LParen) {
                            matched = true
                            break
                        }
                        output += popped
                    }
                    if (!matched) {
                        throw IllegalArgumentException("Mismatched parentheses")
                    }
                }
            }
        }
        while (ops.isNotEmpty()) {
            val popped = ops.removeLast()
            if (popped is Token.LParen || popped is Token.RParen) {
                // Auto-close unmatched opening parenthesis for smooth live evaluation
                continue
            }
            output += popped
        }
        return output
    }

    private fun evalRpn(rpn: List<Token>): BigInteger {
        val stack = ArrayDeque<BigInteger>()
        for (token in rpn) {
            when (token) {
                is Token.NumberToken -> stack.addLast(token.value)
                is Token.OpToken -> {
                    if (stack.size < 2) {
                        throw IllegalArgumentException("Incomplete expression")
                    }
                    val right = stack.removeLast()
                    val left = stack.removeLast()
                    val result = when (token.op) {
                        CalcOperator.ADD -> left.add(right)
                        CalcOperator.SUB -> left.subtract(right)
                        CalcOperator.MUL -> {
                            if (left.bitLength() + right.bitLength() > MAX_RESULT_BITS) {
                                throw ArithmeticException("Result too large")
                            }
                            left.multiply(right)
                        }
                        CalcOperator.DIV -> {
                            if (right.signum() == 0) {
                                throw ArithmeticException("Cannot divide by zero")
                            }
                            left.divide(right)
                        }
                        CalcOperator.MOD -> {
                            if (right.signum() == 0) {
                                throw ArithmeticException("Cannot modulo by zero")
                            }
                            left.remainder(right)
                        }
                        CalcOperator.POW -> {
                            if (right.signum() < 0) {
                                throw ArithmeticException("Negative exponent not supported")
                            }
                            if (right > BigInteger.valueOf(MAX_EXPONENT.toLong())) {
                                throw ArithmeticException("Exponent too large (max $MAX_EXPONENT)")
                            }
                            val exp = right.toInt()
                            if (left.abs() > BigInteger.ONE && left.bitLength().toLong() * exp > MAX_RESULT_BITS) {
                                throw ArithmeticException("Result too large")
                            }
                            left.pow(exp)
                        }
                    }
                    if (result.bitLength() > MAX_RESULT_BITS) {
                        throw ArithmeticException("Result too large")
                    }
                    stack.addLast(result)
                }
                Token.LParen, Token.RParen -> Unit
            }
        }
        if (stack.size != 1) {
            throw IllegalArgumentException("Invalid expression")
        }
        return stack.last()
    }

    private fun computeTopLevelRemainderIfApplicable(tokens: List<Token>): BigInteger? {
        if (tokens.size == 3 &&
            tokens[0] is Token.NumberToken &&
            tokens[1] is Token.OpToken &&
            (tokens[1] as Token.OpToken).op == CalcOperator.DIV &&
            tokens[2] is Token.NumberToken
        ) {
            val left = (tokens[0] as Token.NumberToken).value
            val right = (tokens[2] as Token.NumberToken).value
            if (right.signum() != 0) {
                return left.remainder(right)
            }
        }
        return null
    }
}
