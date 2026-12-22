package com.example.domain

import java.math.BigInteger

enum class CalcOperator(
    val symbol: Char,
    val displaySymbol: String,
    val precedence: Int,
    val rightAssociative: Boolean = false
) {
    ADD('+', "+", 1),
    SUB('-', "−", 1),
    MUL('*', "×", 2),
    DIV('/', "/", 2),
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

enum class DivisionDisplayMode {
    FRACTION,
    RADIX,
    REMAINDER
}

/**
 * Display segment for rendering calculator expressions with real stacked common fractions.
 */
sealed interface ExprSegment {
    data class Text(val text: String) : ExprSegment
    data class Fraction(val numerator: String, val denominator: String) : ExprSegment
}

/**
 * Exact arbitrary-precision rational number (`numerator / denominator`),
 * always stored in lowest terms with `denominator > 0`.
 */
data class Rational(val numerator: BigInteger, val denominator: BigInteger) {
    init {
        require(denominator.signum() > 0) { "Denominator must be positive" }
    }

    val isInteger: Boolean get() = denominator == BigInteger.ONE
    val isZero: Boolean get() = numerator.signum() == 0
    val isNegative: Boolean get() = numerator.signum() < 0

    operator fun plus(other: Rational): Rational =
        of(
            numerator.multiply(other.denominator).add(other.numerator.multiply(denominator)),
            denominator.multiply(other.denominator)
        )

    operator fun minus(other: Rational): Rational =
        of(
            numerator.multiply(other.denominator).subtract(other.numerator.multiply(denominator)),
            denominator.multiply(other.denominator)
        )

    operator fun times(other: Rational): Rational =
        of(
            numerator.multiply(other.numerator),
            denominator.multiply(other.denominator)
        )

    operator fun div(other: Rational): Rational {
        if (other.isZero) throw ArithmeticException("Cannot divide by zero")
        return of(
            numerator.multiply(other.denominator),
            denominator.multiply(other.numerator)
        )
    }

    fun remainder(other: Rational): Rational {
        if (other.isZero) throw ArithmeticException("Cannot modulo by zero")
        val q = this.div(other).truncToBigInteger()
        return this.minus(other.times(of(q)))
    }

    fun negate(): Rational = Rational(numerator.negate(), denominator)

    fun truncToBigInteger(): BigInteger = numerator.divide(denominator)

    fun pow(exponent: Int): Rational = when {
        exponent == 0 -> ONE
        exponent > 0 -> Rational(numerator.pow(exponent), denominator.pow(exponent))
        else -> {
            if (isZero) throw ArithmeticException("Cannot raise zero to a negative power")
            val pos = -exponent
            of(denominator.pow(pos), numerator.pow(pos))
        }
    }

    companion object {
        val ZERO = Rational(BigInteger.ZERO, BigInteger.ONE)
        val ONE = Rational(BigInteger.ONE, BigInteger.ONE)

        fun of(value: BigInteger): Rational = Rational(value, BigInteger.ONE)

        fun of(numerator: BigInteger, denominator: BigInteger): Rational {
            if (denominator.signum() == 0) throw ArithmeticException("Cannot divide by zero")
            if (numerator.signum() == 0) return ZERO
            val sign = if (denominator.signum() < 0) -1 else 1
            val n = if (sign < 0) numerator.negate() else numerator
            val d = if (sign < 0) denominator.negate() else denominator
            val g = n.abs().gcd(d)
            return if (g == BigInteger.ONE) Rational(n, d) else Rational(n.divide(g), d.divide(g))
        }
    }
}

sealed interface CalcEvalResult {
    data class Success(
        val rational: Rational,
        val base: Int,
        /** Exact integer value when [rational.isInteger], otherwise truncated quotient. */
        val value: BigInteger,
        /** Truncated quotient formatted in [base], e.g. `"3"` for `10/3`. */
        val formattedQuotient: String,
        /** Exact radix ("base-imal") string with repeating cycle parentheses if repeating, e.g. `"3.(3)"` or `"0.11"`. */
        val formattedRadix: String,
        /** Plain radix string without parentheses for chaining/copying, e.g. `"3.33333333"` or `"0.11"`. */
        val plainRadixResult: String,
        /** Whether [formattedRadix] has a repeating cycle or was truncated at max fractional precision. */
        val isRepeatingOrTruncated: Boolean,
        /** Reduced common fraction in [base], e.g. `"7/3"`, or `null` if exact integer. */
        val formattedFraction: String? = null,
        /** Mixed fraction parts `(wholePart, fracNumerator, fracDenominator)` in [base] when `|num| > den`, e.g. `("2", "1", "3")`. */
        val formattedMixedFraction: String? = null,
        /** Base-10 equivalent (integer or decimal with repeating cycle if fractional). */
        val decimalText: String,
        /** Non-zero remainder when dividing (from top-level `A/B` or from `rational.numerator % rational.denominator`). */
        val remainder: BigInteger? = null,
        /** Formatted non-zero remainder in [base]. */
        val formattedRemainder: String? = null,
        /** Divisor formatted in [base] corresponding to [remainder] (usually reduced denominator or original divisor). */
        val formattedDivisor: String? = null,
        /** True when the result came from an irrational root approximation (e.g. `√2`, `2^(1/3)`). */
        val isIrrational: Boolean = false
    ) : CalcEvalResult {
        val hasFractionalPart: Boolean get() = !rational.isInteger
        val hasRemainder: Boolean get() = !isIrrational && remainder != null && remainder.signum() != 0
        /** Alias kept for compatibility — exact value in radix representation when integer or plain radix otherwise. */
        val formattedResult: String get() = if (rational.isInteger && !isIrrational) formattedQuotient else plainRadixResult
    }

    data class Error(val message: String) : CalcEvalResult
    data object Empty : CalcEvalResult
}

data class CalcHistoryEntry(
    val id: Long,
    val base: Int,
    val expression: String,
    val result: String,
    val decimalResult: String,
    val isEridian: Boolean = false,
    val exactFraction: String? = null
)

object BaseCalculatorEngine {

    private const val MAX_EXPONENT = 1024
    private const val MAX_ROOT_DEGREE = 64
    private const val MAX_RESULT_BITS = 4096
    private const val MAX_FRACTION_DIGITS = 16
    private const val PLAIN_COPY_FRACTION_DIGITS = 12
    private const val MIN_ROOT_SCALE_BITS = 100
    const val SQRT_SYMBOL: Char = '√'

    /**
     * Converts every number token (including fractional base-imal numbers with `.`)
     * in [expression] from [oldBase] to [newBase], preserving operators and parentheses.
     */
    fun convertExpressionBase(expression: String, oldBase: Int, newBase: Int): String {
        if (expression.isEmpty() || oldBase == newBase) return expression
        val out = StringBuilder(expression.length)
        var i = 0
        while (i < expression.length) {
            val ch = expression[i]
            if (isOperandChar(ch, oldBase) || ch == '.') {
                val start = i
                var seenDot = false
                while (i < expression.length) {
                    val c = expression[i]
                    if (isOperandChar(c, oldBase)) {
                        i++
                    } else if (c == '.' && !seenDot) {
                        seenDot = true
                        i++
                    } else {
                        break
                    }
                }
                val token = expression.substring(start, i)
                val parsed = runCatching { parseNumberInBase(token, oldBase) }.getOrNull()
                if (parsed != null) {
                    if (parsed.isInteger) {
                        out.append(formatBigIntInBase(parsed.numerator, newBase))
                    } else {
                        val (plain, _) = formatRationalPlainInBase(parsed, newBase, PLAIN_COPY_FRACTION_DIGITS)
                        out.append(plain)
                    }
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
     * Recognizes Eridian Unicode symbols when [base] == 6, plus `.` / `,` as radix point.
     */
    fun sanitizeExpressionForBase(raw: String, base: Int): Pair<String, Boolean> {
        var sawEridian = false
        val out = StringBuilder()
        for (ch in raw) {
            val op = CalcOperator.fromChar(ch)
            when {
                op != null -> out.append(op.symbol)
                ch == SQRT_SYMBOL -> out.append(SQRT_SYMBOL)
                ch == '(' || ch == ')' -> out.append(ch)
                ch == '.' || ch == ',' -> out.append('.')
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
     * Parses [expression] into alternating [ExprSegment.Text] and [ExprSegment.Fraction] pieces
     * so `3/5 + 7/4` renders as stacked vertical fractions.
     * Supports numbers (including `.`), hex/base-36 digits, parenthesized groups `(a+b)/(c+d)`,
     * and incomplete live input like `3/`.
     */
    fun parseDisplaySegments(expression: String, base: Int): List<ExprSegment> {
        if (expression.isEmpty()) return emptyList()
        val segments = mutableListOf<ExprSegment>()
        val textBuf = StringBuilder()

        fun flushText() {
            if (textBuf.isNotEmpty()) {
                val formatted = formatDisplayExpression(textBuf.toString())
                if (formatted.isNotEmpty()) {
                    // Keep natural spacing around stacked fractions
                    val needsLeadingSpace = textBuf.first() == ' ' || CalcOperator.fromChar(textBuf.first()) != null
                    val needsTrailingSpace = textBuf.last() == ' ' || CalcOperator.fromChar(textBuf.last()) != null
                    val prefix = if (segments.isNotEmpty() && needsLeadingSpace && !formatted.startsWith(" ")) " " else ""
                    val suffix = if (needsTrailingSpace && !formatted.endsWith(" ")) " " else ""
                    segments += ExprSegment.Text("$prefix$formatted$suffix")
                }
                textBuf.clear()
            }
        }

        var i = 0
        while (i < expression.length) {
            val ch = expression[i]
            if (ch == '/') {
                // Extract the numerator directly before '/' from textBuf
                val num = extractTrailingFractionOperand(textBuf, base)
                if (num != null) {
                    val (trimmedBefore, numStr) = num
                    textBuf.clear()
                    textBuf.append(trimmedBefore)
                    flushText()

                    // Extract the denominator right after '/'
                    val (denStr, nextIdx) = readLeadingFractionOperand(expression, i + 1, base)
                    segments += ExprSegment.Fraction(
                        numerator = stripOuterParensIfBalanced(numStr),
                        denominator = stripOuterParensIfBalanced(denStr)
                    )
                    i = nextIdx
                    continue
                }
            }
            textBuf.append(ch)
            i++
        }
        flushText()
        return segments
    }

    private fun extractTrailingFractionOperand(buf: StringBuilder, base: Int): Pair<String, String>? {
        var end = buf.length
        while (end > 0 && buf[end - 1].isWhitespace()) end--
        if (end == 0) return null

        val start: Int = if (buf[end - 1] == ')') {
            var depth = 0
            var idx = end - 1
            while (idx >= 0) {
                when (buf[idx]) {
                    ')' -> depth++
                    '(' -> {
                        depth--
                        if (depth == 0) break
                    }
                }
                idx--
            }
            if (depth != 0) return null
            idx
        } else {
            var idx = end - 1
            while (idx >= 0 && (isOperandChar(buf[idx], base) || buf[idx] == '.')) {
                idx--
            }
            while (idx >= 0 && buf[idx] == SQRT_SYMBOL) {
                idx--
            }
            val opStart = idx + 1
            if (opStart == end) return null
            opStart
        }

        val before = buf.substring(0, start)
        val operand = buf.substring(start, end)
        return before to operand
    }

    private fun readLeadingFractionOperand(expression: String, startIndex: Int, base: Int): Pair<String, Int> {
        var i = startIndex
        while (i < expression.length && expression[i].isWhitespace()) i++
        if (i >= expression.length) return "" to i

        val start = i
        while (i < expression.length && expression[i] == SQRT_SYMBOL) i++
        if (i < expression.length && expression[i] == '(') {
            var depth = 0
            while (i < expression.length) {
                when (expression[i]) {
                    '(' -> depth++
                    ')' -> {
                        depth--
                        if (depth == 0) {
                            i++
                            break
                        }
                    }
                }
                i++
            }
            return expression.substring(start, i) to i
        }

        while (i < expression.length && (isOperandChar(expression[i], base) || expression[i] == '.')) {
            i++
        }
        return expression.substring(start, i) to i
    }

    private fun stripOuterParensIfBalanced(raw: String): String {
        val s = raw.trim()
        if (s.length < 2 || s.first() != '(' || s.last() != ')') return s
        var depth = 0
        for (i in s.indices) {
            when (s[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0 && i < s.lastIndex) return s
                }
            }
        }
        return if (depth == 0) s.substring(1, s.lastIndex) else s
    }

    /**
     * Formats an expression with nice math symbols (`−`, `×`, `/`) for human display.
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
     * Formats a base-6 value (possibly negative, fractional, repeating, or fraction)
     * using canonical Eridian symbols for digits `0`–`5`.
     */
    fun formatValueAsEridian(valueText: String): String =
        buildString(valueText.length) {
            for (ch in valueText) {
                when (ch) {
                    '-' -> append('−')
                    in '0'..'5' -> append(BaseConverter.formatAsEridian(ch.toString()))
                    else -> append(ch)
                }
            }
        }

    fun formatBigIntInBase(value: BigInteger, base: Int): String {
        val raw = value.abs().toString(base).uppercase()
        return if (value.signum() < 0) "-$raw" else raw
    }

    /**
     * Formats a [Rational] in [base] with exact repeating-cycle parentheses when repeating,
     * e.g. `1/3` in base 10 -> `("0.(3)", true)`, `1/3` in base 6 -> `("0.2", false)`.
     */
    fun formatRationalInBase(
        value: Rational,
        base: Int,
        maxFractionDigits: Int = MAX_FRACTION_DIGITS
    ): Pair<String, Boolean> {
        val absNum = value.numerator.abs()
        val den = value.denominator
        val sign = if (value.isNegative) "-" else ""
        val intPart = absNum.divide(den)
        var rem = absNum.remainder(den)
        if (rem.signum() == 0) {
            return "$sign${intPart.toString(base).uppercase()}" to false
        }

        val bigBase = BigInteger.valueOf(base.toLong())
        val seenRemainders = HashMap<BigInteger, Int>()
        val digits = StringBuilder()
        var repeatStart = -1

        while (rem.signum() != 0 && digits.length < maxFractionDigits) {
            val prevPos = seenRemainders[rem]
            if (prevPos != null) {
                repeatStart = prevPos
                break
            }
            seenRemainders[rem] = digits.length
            val scaled = rem.multiply(bigBase)
            val digitVal = scaled.divide(den).toInt()
            digits.append(BaseConverter.charForDigit(digitVal))
            rem = scaled.remainder(den)
        }

        val intText = intPart.toString(base).uppercase()
        return when {
            repeatStart >= 0 -> {
                val nonRepeat = digits.substring(0, repeatStart)
                val repeat = digits.substring(repeatStart)
                "$sign$intText.$nonRepeat($repeat)" to true
            }
            rem.signum() != 0 -> {
                "$sign$intText.$digits…" to true
            }
            else -> {
                "$sign$intText.$digits" to false
            }
        }
    }

    /**
     * Formats a [Rational] in [base] as a plain parseable radix string (no parentheses or ellipsis).
     */
    fun formatRationalPlainInBase(
        value: Rational,
        base: Int,
        maxFractionDigits: Int = PLAIN_COPY_FRACTION_DIGITS
    ): Pair<String, Boolean> {
        val absNum = value.numerator.abs()
        val den = value.denominator
        val sign = if (value.isNegative) "-" else ""
        val intPart = absNum.divide(den)
        var rem = absNum.remainder(den)
        if (rem.signum() == 0) {
            return "$sign${intPart.toString(base).uppercase()}" to false
        }

        val bigBase = BigInteger.valueOf(base.toLong())
        val digits = StringBuilder()
        while (rem.signum() != 0 && digits.length < maxFractionDigits) {
            val scaled = rem.multiply(bigBase)
            val digitVal = scaled.divide(den).toInt()
            digits.append(BaseConverter.charForDigit(digitVal))
            rem = scaled.remainder(den)
        }
        val trimmed = digits.toString().trimEnd('0')
        val intText = intPart.toString(base).uppercase()
        return if (trimmed.isEmpty()) {
            "$sign$intText" to (rem.signum() != 0)
        } else {
            "$sign$intText.$trimmed" to (rem.signum() != 0)
        }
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
            if (lastOp == CalcOperator.SUB && isUnaryPosition(expression, expression.lastIndex)) {
                expression
            } else {
                expression.dropLast(1) + op.symbol
            }
        } else {
            val cleaned = if (last == '.') "${expression}0" else expression
            cleaned + op.symbol
        }
    }

    /**
     * Appends a radix point `.` to the current number token if it doesn't already have one.
     * Automatically prepends `0` after empty, `(`, or an operator (e.g. `.5` -> `0.5`).
     */
    fun appendDecimalPoint(expression: String, base: Int): String {
        if (expression.isEmpty()) return "0."
        val last = expression.last()
        if (last == '(' || last == SQRT_SYMBOL || CalcOperator.isOperatorChar(last)) {
            return "${expression}0."
        }
        if (last == ')') {
            return "$expression*0."
        }
        // Check if current operand already contains '.'
        var i = expression.lastIndex
        while (i >= 0) {
            val ch = expression[i]
            if (ch == '.') return expression
            if (!isOperandChar(ch, base)) break
            i--
        }
        return "$expression."
    }

    /**
     * Appends the square-root prefix operator `√`.
     * Automatically appends `0` if a trailing radix point was left unfinished.
     */
    fun appendSqrt(expression: String): String {
        if (expression.isEmpty()) return SQRT_SYMBOL.toString()
        val last = expression.last()
        val cleaned = if (last == '.') "${expression}0" else expression
        return "$cleaned$SQRT_SYMBOL"
    }

    /**
     * Smart parenthesis insertion: inserts '(' after empty/operator/'('/'√', else ')' when unclosed.
     */
    fun appendSmartParenthesis(expression: String): String {
        val openCount = expression.count { it == '(' }
        val closeCount = expression.count { it == ')' }
        val last = expression.lastOrNull()
        val shouldOpen = last == null || last == '(' || last == SQRT_SYMBOL || CalcOperator.isOperatorChar(last)
        return if (shouldOpen || openCount <= closeCount) {
            "$expression("
        } else {
            "$expression)"
        }
    }

    /**
     * Label describing the positional fraction system of [base], e.g. `"Decimal"`, `"Senary"`, `"Binary"`.
     */
    fun radixModeLabel(base: Int): String = when (base) {
        2 -> "Binary"
        6 -> "Senary"
        8 -> "Octal"
        10 -> "Decimal"
        12 -> "Duodecimal"
        16 -> "Hex"
        else -> "Base $base"
    }

    /**
     * Evaluates [expression] in [base] (2..36) using exact rational ([Rational]) arithmetic
     * with standard operator precedence, parentheses, radix-point numbers, and negative integer exponents.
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

        val simpleIntDiv = computeTopLevelIntDivisionIfApplicable(tokens)

        val rpn = try {
            toRpn(tokens)
        } catch (e: IllegalArgumentException) {
            return CalcEvalResult.Error(e.message ?: "Invalid syntax")
        }

        val evalOutput = try {
            evalRpn(rpn, base)
        } catch (e: ArithmeticException) {
            return CalcEvalResult.Error(e.message ?: "Math error")
        } catch (e: IllegalArgumentException) {
            return CalcEvalResult.Error(e.message ?: "Invalid expression")
        }

        val rational = evalOutput.rational
        val isIrrational = evalOutput.isIrrational

        val quotient = rational.truncToBigInteger()
        val formattedQuotient = formatBigIntInBase(quotient, base)
        val (formattedRadixRaw, isRepeatingOrTruncRaw) = formatRationalInBase(rational, base, MAX_FRACTION_DIGITS)
        val formattedRadix = if (isIrrational && !formattedRadixRaw.endsWith("…")) {
            "$formattedRadixRaw…"
        } else {
            formattedRadixRaw
        }
        val isRepeatingOrTrunc = isIrrational || isRepeatingOrTruncRaw
        val (plainRadix, _) = formatRationalPlainInBase(rational, base, PLAIN_COPY_FRACTION_DIGITS)
        val (decTextRaw, _) = formatRationalInBase(rational, 10, MAX_FRACTION_DIGITS)
        val decText = if (isIrrational && !decTextRaw.endsWith("…")) "$decTextRaw…" else decTextRaw

        val (formattedFraction, formattedMixed) = if (!isIrrational && !rational.isInteger) {
            val nStr = formatBigIntInBase(rational.numerator, base)
            val dStr = formatBigIntInBase(rational.denominator, base)
            val frac = "$nStr/$dStr"
            val absWhole = rational.numerator.abs().divide(rational.denominator)
            val absRem = rational.numerator.abs().remainder(rational.denominator)
            val mixed = if (absWhole.signum() > 0 && absRem.signum() > 0) {
                val signPrefix = if (rational.isNegative) "-" else ""
                "$signPrefix${absWhole.toString(base).uppercase()} ${absRem.toString(base).uppercase()}/$dStr"
            } else {
                null
            }
            frac to mixed
        } else {
            null to null
        }

        // Compute clear integer remainder: prefer original A / B divisor if simple integer division,
        // otherwise use reduced rational remainder (`numerator % denominator`).
        val (remBigInt, divBigInt) = when {
            isIrrational -> null to null
            simpleIntDiv != null && simpleIntDiv.second.signum() != 0 ->
                simpleIntDiv.second to simpleIntDiv.first
            !rational.isInteger ->
                rational.numerator.remainder(rational.denominator) to rational.denominator
            else ->
                null to null
        }

        val nonZeroRem = remBigInt?.takeIf { it.signum() != 0 }
        return CalcEvalResult.Success(
            rational = rational,
            base = base,
            value = quotient,
            formattedQuotient = formattedQuotient,
            formattedRadix = formattedRadix,
            plainRadixResult = plainRadix,
            isRepeatingOrTruncated = isRepeatingOrTrunc,
            formattedFraction = formattedFraction,
            formattedMixedFraction = formattedMixed,
            decimalText = decText,
            remainder = nonZeroRem,
            formattedRemainder = nonZeroRem?.let { formatBigIntInBase(it, base) },
            formattedDivisor = if (nonZeroRem != null && divBigInt != null) {
                formatBigIntInBase(divBigInt.abs(), base)
            } else {
                null
            },
            isIrrational = isIrrational
        )
    }

    private data class EvalValue(
        val rational: Rational,
        val isIrrational: Boolean = false
    )

    private sealed interface Token {
        data class NumberToken(val value: Rational) : Token
        data class OpToken(val op: CalcOperator) : Token
        data object SqrtToken : Token
        data object LParen : Token
        data object RParen : Token
    }

    private fun isOperandChar(ch: Char, base: Int): Boolean =
        BaseConverter.isValidCharForBase(ch, base)

    private fun isUnaryPosition(expression: String, index: Int): Boolean {
        if (index == 0) return true
        val prev = expression[index - 1]
        return prev == '(' || prev == SQRT_SYMBOL || CalcOperator.isOperatorChar(prev)
    }

    private fun parseNumberInBase(raw: String, base: Int): Rational {
        val dotIndex = raw.indexOf('.')
        if (dotIndex < 0) {
            return Rational.of(BigInteger(raw, base))
        }
        val intPartStr = raw.substring(0, dotIndex)
        val fracPartStr = raw.substring(dotIndex + 1)
        if (intPartStr.isEmpty() && fracPartStr.isEmpty()) {
            throw IllegalArgumentException("Invalid number '.'")
        }
        val intVal = if (intPartStr.isEmpty()) BigInteger.ZERO else BigInteger(intPartStr, base)
        if (fracPartStr.isEmpty()) {
            return Rational.of(intVal)
        }
        val fracVal = BigInteger(fracPartStr, base)
        val scale = BigInteger.valueOf(base.toLong()).pow(fracPartStr.length)
        return Rational.of(intVal.multiply(scale).add(fracVal), scale)
    }

    private fun tokenize(expression: String, base: Int): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < expression.length) {
            val ch = expression[i]
            when {
                ch.isWhitespace() -> i++
                ch == '(' -> {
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
                ch == SQRT_SYMBOL -> {
                    val prev = tokens.lastOrNull()
                    if (prev is Token.NumberToken || prev is Token.RParen) {
                        tokens += Token.OpToken(CalcOperator.MUL)
                    }
                    tokens += Token.SqrtToken
                    i++
                }
                else -> {
                    val op = CalcOperator.fromChar(ch)
                    if (op != null) {
                        val prev = tokens.lastOrNull()
                        val isUnaryMinus = op == CalcOperator.SUB &&
                            (prev == null || prev is Token.LParen || prev is Token.OpToken || prev is Token.SqrtToken)
                        if (isUnaryMinus) {
                            if (i + 1 < expression.length && (isOperandChar(expression[i + 1], base) || expression[i + 1] == '.')) {
                                i++
                                val (num, nextIdx) = readNumberToken(expression, i, base)
                                tokens += Token.NumberToken(num.negate())
                                i = nextIdx
                            } else if (i + 1 < expression.length && (expression[i + 1] == '(' || expression[i + 1] == SQRT_SYMBOL)) {
                                tokens += Token.NumberToken(Rational.ONE.negate())
                                tokens += Token.OpToken(CalcOperator.MUL)
                                i++
                            } else {
                                throw IllegalArgumentException("Incomplete expression")
                            }
                        } else {
                            tokens += Token.OpToken(op)
                            i++
                        }
                    } else if (isOperandChar(ch, base) || ch == '.') {
                        val prev = tokens.lastOrNull()
                        if (prev is Token.RParen) {
                            tokens += Token.OpToken(CalcOperator.MUL)
                        }
                        val (num, nextIdx) = readNumberToken(expression, i, base)
                        tokens += Token.NumberToken(num)
                        i = nextIdx
                    } else {
                        throw IllegalArgumentException("Invalid character '$ch' for Base $base")
                    }
                }
            }
        }
        return tokens
    }

    private fun readNumberToken(expression: String, startIndex: Int, base: Int): Pair<Rational, Int> {
        var i = startIndex
        var seenDot = false
        while (i < expression.length) {
            val c = expression[i]
            if (isOperandChar(c, base)) {
                i++
            } else if (c == '.') {
                if (seenDot) throw IllegalArgumentException("Multiple radix points in number")
                seenDot = true
                i++
            } else {
                break
            }
        }
        val raw = expression.substring(startIndex, i)
        return parseNumberInBase(raw, base) to i
    }

    private fun toRpn(tokens: List<Token>): List<Token> {
        val output = mutableListOf<Token>()
        val ops = ArrayDeque<Token>()
        for (token in tokens) {
            when (token) {
                is Token.NumberToken -> output += token
                Token.SqrtToken -> ops.addLast(token)
                is Token.OpToken -> {
                    while (ops.isNotEmpty()) {
                        val top = ops.last()
                        when (top) {
                            Token.SqrtToken -> {
                                // Unary prefix root binds tighter than all binary operators
                                output += ops.removeLast()
                            }
                            is Token.OpToken -> {
                                val higher = top.op.precedence > token.op.precedence
                                val equalLeft = top.op.precedence == token.op.precedence && !token.op.rightAssociative
                                if (higher || equalLeft) {
                                    output += ops.removeLast()
                                } else {
                                    break
                                }
                            }
                            else -> break
                        }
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
                continue
            }
            output += popped
        }
        return output
    }

    private fun evalRpn(rpn: List<Token>, base: Int): EvalValue {
        val stack = ArrayDeque<EvalValue>()
        for (token in rpn) {
            when (token) {
                is Token.NumberToken -> stack.addLast(EvalValue(token.value, isIrrational = false))
                Token.SqrtToken -> {
                    if (stack.isEmpty()) {
                        throw IllegalArgumentException("Incomplete expression")
                    }
                    val operand = stack.removeLast()
                    val result = computeRationalRoot(operand.rational, 2, base)
                    stack.addLast(
                        EvalValue(
                            rational = result.rational,
                            isIrrational = operand.isIrrational || result.isIrrational
                        )
                    )
                }
                is Token.OpToken -> {
                    if (stack.size < 2) {
                        throw IllegalArgumentException("Incomplete expression")
                    }
                    val right = stack.removeLast()
                    val left = stack.removeLast()
                    val combinedIrrational = left.isIrrational || right.isIrrational
                    val result: EvalValue = when (token.op) {
                        CalcOperator.ADD -> EvalValue(left.rational + right.rational, combinedIrrational)
                        CalcOperator.SUB -> EvalValue(left.rational - right.rational, combinedIrrational)
                        CalcOperator.MUL -> {
                            if (left.rational.numerator.bitLength() + right.rational.numerator.bitLength() > MAX_RESULT_BITS ||
                                left.rational.denominator.bitLength() + right.rational.denominator.bitLength() > MAX_RESULT_BITS
                            ) {
                                throw ArithmeticException("Result too large")
                            }
                            EvalValue(left.rational * right.rational, combinedIrrational)
                        }
                        CalcOperator.DIV -> {
                            if (right.rational.isZero) throw ArithmeticException("Cannot divide by zero")
                            EvalValue(left.rational / right.rational, combinedIrrational)
                        }
                        CalcOperator.MOD -> {
                            if (right.rational.isZero) throw ArithmeticException("Cannot modulo by zero")
                            EvalValue(left.rational.remainder(right.rational), combinedIrrational)
                        }
                        CalcOperator.POW -> {
                            val expRat = right.rational
                            if (expRat.isInteger) {
                                val expBig = expRat.numerator
                                if (expBig.abs() > BigInteger.valueOf(MAX_EXPONENT.toLong())) {
                                    throw ArithmeticException("Exponent too large (max $MAX_EXPONENT)")
                                }
                                val exp = expBig.toInt()
                                val maxOperandBits = maxOf(left.rational.numerator.bitLength(), left.rational.denominator.bitLength())
                                if (maxOperandBits > 1 && maxOperandBits.toLong() * kotlin.math.abs(exp) > MAX_RESULT_BITS) {
                                    throw ArithmeticException("Result too large")
                                }
                                EvalValue(left.rational.pow(exp), combinedIrrational)
                            } else {
                                if (expRat.denominator > BigInteger.valueOf(MAX_ROOT_DEGREE.toLong())) {
                                    throw ArithmeticException("Root degree too large (max $MAX_ROOT_DEGREE)")
                                }
                                val pBig = expRat.numerator
                                if (pBig.abs() > BigInteger.valueOf(MAX_EXPONENT.toLong())) {
                                    throw ArithmeticException("Exponent too large (max $MAX_EXPONENT)")
                                }
                                val degree = expRat.denominator.toInt()
                                val power = pBig.toInt()
                                val rootVal = computeRationalRoot(left.rational, degree, base)
                                val maxRootBits = maxOf(rootVal.rational.numerator.bitLength(), rootVal.rational.denominator.bitLength())
                                if (maxRootBits > 1 && maxRootBits.toLong() * kotlin.math.abs(power) > MAX_RESULT_BITS) {
                                    throw ArithmeticException("Result too large")
                                }
                                val powered = rootVal.rational.pow(power)
                                EvalValue(powered, combinedIrrational || rootVal.isIrrational)
                            }
                        }
                    }
                    if (result.rational.numerator.bitLength() > MAX_RESULT_BITS ||
                        result.rational.denominator.bitLength() > MAX_RESULT_BITS
                    ) {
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

    /**
     * Computes the exact real `n`-th root of [value] when both numerator and denominator are exact
     * `n`-th powers; otherwise returns a high-precision rational approximation with `isIrrational = true`.
     */
    private fun computeRationalRoot(value: Rational, n: Int, base: Int): EvalValue {
        require(n >= 2) { "Root degree must be at least 2" }
        if (value.isZero) return EvalValue(Rational.ZERO, isIrrational = false)
        if (value.isNegative) {
            if (n % 2 == 0) {
                val label = if (n == 2) "square root" else "even root"
                throw ArithmeticException("Cannot take $label of a negative number")
            }
        }

        val isNeg = value.isNegative
        val absNum = value.numerator.abs()
        val den = value.denominator

        val exactNum = exactNthRoot(absNum, n)
        val exactDen = exactNthRoot(den, n)
        if (exactNum != null && exactDen != null) {
            val signedNum = if (isNeg) exactNum.negate() else exactNum
            return EvalValue(Rational.of(signedNum, exactDen), isIrrational = false)
        }

        // Approximate using a power of `base` giving >= 24 digits in `base` and >= 100 bits precision
        val bigBase = BigInteger.valueOf(base.toLong())
        var scaleDigits = MAX_FRACTION_DIGITS + 8
        var scale = bigBase.pow(scaleDigits)
        while (scale.bitLength() < MIN_ROOT_SCALE_BITS) {
            scaleDigits += 4
            scale = bigBase.pow(scaleDigits)
        }

        // floor( (absNum * scale^n) / den )^(1/n)
        val scalePowN = scale.pow(n)
        val scaledInteger = absNum.multiply(scalePowN).divide(den)
        val approxNum = integerNthRootFloor(scaledInteger, n)
        val signedApprox = if (isNeg) approxNum.negate() else approxNum
        return EvalValue(Rational.of(signedApprox, scale), isIrrational = true)
    }

    private fun exactNthRoot(value: BigInteger, n: Int): BigInteger? {
        val root = integerNthRootFloor(value, n)
        return if (root.pow(n) == value) root else null
    }

    private fun integerNthRootFloor(value: BigInteger, n: Int): BigInteger {
        if (value.signum() <= 0) return BigInteger.ZERO
        if (value == BigInteger.ONE) return BigInteger.ONE
        if (n == 2) return integerSqrtFloor(value)

        val nBig = BigInteger.valueOf(n.toLong())
        val nMinusOne = BigInteger.valueOf((n - 1).toLong())
        // Initial upper guess strictly >= floor(value^(1/n))
        val initialBits = (value.bitLength() + n - 1) / n
        var x = BigInteger.ONE.shiftLeft(initialBits)
        while (true) {
            val xPow = x.pow(n - 1)
            val next = x.multiply(nMinusOne).add(value.divide(xPow)).divide(nBig)
            if (next >= x) return x
            x = next
        }
    }

    private fun integerSqrtFloor(value: BigInteger): BigInteger {
        if (value.signum() <= 0) return BigInteger.ZERO
        var x = BigInteger.ONE.shiftLeft((value.bitLength() + 1) / 2)
        while (true) {
            val next = x.add(value.divide(x)).shiftRight(1)
            if (next >= x) return x
            x = next
        }
    }

    /** Returns `(divisor, remainder)` for a simple top-level integer division `A / B`. */
    private fun computeTopLevelIntDivisionIfApplicable(tokens: List<Token>): Pair<BigInteger, BigInteger>? {
        if (tokens.size == 3 &&
            tokens[0] is Token.NumberToken &&
            tokens[1] is Token.OpToken &&
            (tokens[1] as Token.OpToken).op == CalcOperator.DIV &&
            tokens[2] is Token.NumberToken
        ) {
            val left = (tokens[0] as Token.NumberToken).value
            val right = (tokens[2] as Token.NumberToken).value
            if (left.isInteger && right.isInteger && !right.isZero) {
                return right.numerator to left.numerator.remainder(right.numerator)
            }
        }
        return null
    }
}
