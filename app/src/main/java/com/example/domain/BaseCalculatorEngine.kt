package com.example.domain

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

enum class CalcOperator(
    val symbol: Char,
    val displaySymbol: String,
    val precedence: Int,
    val rightAssociative: Boolean = false
) {
    BIT_OR('|', "|", 1),
    BIT_XOR('⊕', "⊕", 2),
    BIT_AND('&', "&", 3),
    SHL('≪', "≪", 4),
    SHR('≫', "≫", 4),
    ADD('+', "+", 5),
    SUB('-', "−", 5),
    MUL('*', "×", 6),
    DIV('/', "/", 6),
    MOD('%', "%", 6),
    POW('^', "^", 7, rightAssociative = true);

    val isBitwise: Boolean
        get() = this == BIT_OR || this == BIT_XOR || this == BIT_AND || this == SHL || this == SHR

    companion object {
        fun fromChar(ch: Char): CalcOperator? = when (ch) {
            '+' -> ADD
            '-', '−' -> SUB
            '*', '×', '·' -> MUL
            '/', '÷' -> DIV
            '%' -> MOD
            '^' -> POW
            '&' -> BIT_AND
            '|' -> BIT_OR
            '⊕' -> BIT_XOR
            '≪' -> SHL
            '≫' -> SHR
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

enum class FxTab {
    SCI,
    BIT
}

/**
 * Display segment for rendering calculator expressions with stacked fractions,
 * superscript powers (`2³`), and indexed roots (`³√27`).
 */
sealed interface ExprSegment {
    data class Text(val text: String) : ExprSegment
    data class Fraction(val numerator: String, val denominator: String) : ExprSegment
    data class Power(val base: String, val exponent: String) : ExprSegment
    data class Root(val index: String?, val radicand: String) : ExprSegment
}

/**
 * Display segment paired with exact source character spans inside the expression string,
 * enabling mid-expression cursor placement and editing even inside nested fractions/powers/roots.
 */
sealed interface EditableSegment {
    val startIndex: Int
    val endIndex: Int

    data class Text(
        val text: String,
        val raw: String,
        override val startIndex: Int,
        override val endIndex: Int
    ) : EditableSegment

    data class Fraction(
        val numerator: String,
        val numStart: Int,
        val numEnd: Int,
        val denominator: String,
        val denStart: Int,
        val denEnd: Int,
        val slashIndex: Int,
        override val startIndex: Int,
        override val endIndex: Int
    ) : EditableSegment

    data class Power(
        val base: String,
        val baseStart: Int,
        val baseEnd: Int,
        val exponent: String,
        val expStart: Int,
        val expEnd: Int,
        val caretIndex: Int,
        override val startIndex: Int,
        override val endIndex: Int
    ) : EditableSegment

    data class Root(
        val index: String?,
        val radicand: String,
        val radicandStart: Int,
        val radicandEnd: Int,
        val prefixEnd: Int,
        override val startIndex: Int,
        override val endIndex: Int
    ) : EditableSegment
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

    fun abs(): Rational = if (isNegative) negate() else this

    fun truncToBigInteger(): BigInteger = numerator.divide(denominator)

    fun floorToBigInteger(): BigInteger {
        if (isInteger) return numerator
        val q = numerator.divide(denominator)
        return if (isNegative) q.subtract(BigInteger.ONE) else q
    }

    fun ceilToBigInteger(): BigInteger {
        if (isInteger) return numerator
        val q = numerator.divide(denominator)
        return if (isNegative) q else q.add(BigInteger.ONE)
    }

    fun toDouble(): Double {
        if (isZero) return 0.0
        val n = BigDecimal(numerator)
        val d = BigDecimal(denominator)
        return n.divide(d, MathContext.DECIMAL128).toDouble()
    }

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

        fun fromDouble(raw: Double): Rational {
            if (!raw.isFinite()) throw ArithmeticException("Result is undefined")
            if (abs(raw) < 1e-12) return ZERO
            val nearest = raw.roundToLong()
            if (abs(raw) < 9e15 && abs(raw - nearest.toDouble()) < 1e-12) {
                return of(BigInteger.valueOf(nearest))
            }
            val bd = BigDecimal(raw, MathContext(15)).stripTrailingZeros()
            val scale = bd.scale()
            return if (scale <= 0) {
                of(bd.toBigInteger())
            } else {
                val den = BigInteger.TEN.pow(scale)
                of(bd.unscaledValue(), den)
            }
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
        /** Mixed fraction parts in [base] when `|num| > den`, e.g. `"2 1/3"`. */
        val formattedMixedFraction: String? = null,
        /** Base-10 equivalent (integer or decimal with repeating cycle if fractional). */
        val decimalText: String,
        /** Non-zero remainder when dividing. */
        val remainder: BigInteger? = null,
        /** Formatted non-zero remainder in [base]. */
        val formattedRemainder: String? = null,
        /** Divisor formatted in [base] corresponding to [remainder]. */
        val formattedDivisor: String? = null,
        /** True when the result came from an irrational/transcendental approximation. */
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
    val exactFraction: String? = null,
    val plainResult: String = result
)

object BaseCalculatorEngine {

    private const val MAX_EXPONENT = 1024
    private const val MAX_SHIFT = 1024
    const val MAX_ROOT_DEGREE = 64
    private const val MAX_FACTORIAL = 170
    private const val MAX_RESULT_BITS = 4096
    private const val MAX_FRACTION_DIGITS = 16
    private const val PLAIN_COPY_FRACTION_DIGITS = 12
    private const val MIN_ROOT_SCALE_BITS = 100
    private const val MAX_ROOT_SCALE_PRODUCT_BITS = 1536L

    const val SQRT_SYMBOL: Char = '√'
    const val CBRT_SYMBOL: Char = '∛'
    const val PI_SYMBOL: Char = 'π'
    const val FACTORIAL_SYMBOL: Char = '!'
    const val BIT_NOT_SYMBOL: Char = '~'

    private val SUPERSCRIPT_DIGITS = charArrayOf('⁰', '¹', '²', '³', '⁴', '⁵', '⁶', '⁷', '⁸', '⁹')

    private val MATH_FUNCTIONS = listOf(
        "floor",
        "log2",
        "ceil",
        "sin",
        "cos",
        "tan",
        "log",
        "abs",
        "ln"
    )

    fun toSuperscriptDigits(value: Int): String =
        value.toString().map { ch ->
            val idx = ch - '0'
            if (idx in 0..9) SUPERSCRIPT_DIGITS[idx] else ch
        }.joinToString("")

    fun fromSuperscriptChar(ch: Char): Int? {
        val idx = SUPERSCRIPT_DIGITS.indexOf(ch)
        return if (idx >= 0) idx else null
    }

    fun isSuperscriptDigit(ch: Char): Boolean = fromSuperscriptChar(ch) != null

    fun formatRootPrefix(degree: Int): String = when (degree) {
        2 -> SQRT_SYMBOL.toString()
        3 -> CBRT_SYMBOL.toString()
        else -> "${toSuperscriptDigits(degree)}$SQRT_SYMBOL"
    }

    private fun isRootPrefixSymbol(ch: Char): Boolean = ch == SQRT_SYMBOL || ch == CBRT_SYMBOL

    /**
     * Converts every number token (including fractional base-imal numbers with `.`)
     * in [expression] from [oldBase] to [newBase], preserving operators, functions,
     * superscript root indices, constants, and parentheses.
     */
    fun convertExpressionBase(expression: String, oldBase: Int, newBase: Int): String {
        if (expression.isEmpty() || oldBase == newBase) return expression
        val out = StringBuilder(expression.length)
        var i = 0
        while (i < expression.length) {
            val funcMatch = matchFunctionAt(expression, i)
            if (funcMatch != null) {
                out.append(funcMatch)
                i += funcMatch.length
                continue
            }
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
     * Recognizes Eridian Unicode symbols when [base] == 6, plus `.` / `,` as radix point,
     * superscript root prefixes, `∛`, `π`, `!`, bitwise symbols, and known lowercase functions.
     */
    fun sanitizeExpressionForBase(raw: String, base: Int): Pair<String, Boolean> {
        var sawEridian = false
        val out = StringBuilder()
        var i = 0
        while (i < raw.length) {
            val funcMatch = matchFunctionAt(raw, i)
            if (funcMatch != null) {
                out.append(funcMatch)
                i += funcMatch.length
                continue
            }
            val ch = raw[i]
            val op = CalcOperator.fromChar(ch)
            when {
                op != null -> out.append(op.symbol)
                ch == SQRT_SYMBOL || ch == CBRT_SYMBOL || ch == PI_SYMBOL ||
                    ch == FACTORIAL_SYMBOL || ch == BIT_NOT_SYMBOL -> out.append(ch)
                isSuperscriptDigit(ch) -> out.append(ch)
                ch == '(' || ch == ')' -> out.append(ch)
                ch == '.' || ch == ',' -> out.append('.')
                ch == '<' && i + 1 < raw.length && raw[i + 1] == '<' -> {
                    out.append(CalcOperator.SHL.symbol)
                    i++
                }
                ch == '>' && i + 1 < raw.length && raw[i + 1] == '>' -> {
                    out.append(CalcOperator.SHR.symbol)
                    i++
                }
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
            i++
        }
        return out.toString() to sawEridian
    }

    /**
     * Parses [expression] into structured display segments supporting:
     * - Stacked vertical common fractions (`3/5` -> `Fraction("3", "5")`)
     * - Superscript exponents (`2^3` -> `Power("2", "3")`, live `2^` -> `Power("2", "")`)
     * - Indexed roots (`√9` -> `Root(null, "9")`, `∛27` -> `Root("3", "27")`, `⁴√16` -> `Root("4", "16")`)
     *
     * Note: nested expressions (e.g., `2^(1/3)` or `2^3/4`) preserve inner source text so UI
     * components can recursively call `parseDisplaySegments` on child segments.
     */
    fun parseDisplaySegments(expression: String, base: Int): List<ExprSegment> {
        if (expression.isEmpty()) return emptyList()

        data class RawPiece(val raw: String, val segment: ExprSegment)

        val pieces = mutableListOf<RawPiece>()
        val textBuf = StringBuilder()

        fun flushText() {
            if (textBuf.isNotEmpty()) {
                val raw = textBuf.toString()
                val formatted = formatDisplayExpression(raw)
                if (formatted.isNotEmpty()) {
                    val firstNonSpace = raw.firstOrNull { !it.isWhitespace() }
                    val lastNonSpace = raw.lastOrNull { !it.isWhitespace() }
                    val needsLeadingSpace = raw.first() == ' ' ||
                        (firstNonSpace != null && CalcOperator.fromChar(firstNonSpace) != null)
                    val needsTrailingSpace = raw.last() == ' ' ||
                        (lastNonSpace != null && CalcOperator.fromChar(lastNonSpace) != null)
                    val prefix = if (pieces.isNotEmpty() && needsLeadingSpace && !formatted.startsWith(" ")) " " else ""
                    val suffix = if (needsTrailingSpace && !formatted.endsWith(" ")) " " else ""
                    val text = "$prefix$formatted$suffix"
                    pieces += RawPiece(raw, ExprSegment.Text(text))
                }
                textBuf.clear()
            }
        }

        fun popTrailingOperand(): String? {
            var end = textBuf.length
            while (end > 0 && textBuf[end - 1].isWhitespace()) end--
            if (end == 0) {
                // Allow chaining off a previous structured Power/Root/Fraction segment
                val prev = pieces.lastOrNull() ?: return null
                if (prev.segment is ExprSegment.Text) return null
                pieces.removeAt(pieces.lastIndex)
                return prev.raw
            }
            val operandStart = findTrailingOperandStart(textBuf, end, base) ?: return null
            val before = textBuf.substring(0, operandStart)
            val operand = textBuf.substring(operandStart, end)
            textBuf.clear()
            textBuf.append(before)
            return operand
        }

        var i = 0
        while (i < expression.length) {
            val ch = expression[i]

            // 1. Check indexed root (`∛...`, `³√...`, or `√...`)
            val rootPrefix = readRootPrefixAt(expression, i)
            if (rootPrefix != null) {
                val (degreeStr, afterRootIdx) = rootPrefix
                flushText()
                val (radicandRaw, nextIdx) = readRootRadicand(expression, afterRootIdx, base)
                val fullRaw = expression.substring(i, nextIdx)
                pieces += RawPiece(
                    raw = fullRaw,
                    segment = ExprSegment.Root(
                        index = degreeStr,
                        radicand = stripOuterParensIfBalanced(radicandRaw)
                    )
                )
                i = nextIdx
                continue
            }

            // 2. Check power (`base^exponent`)
            if (ch == '^') {
                val baseRaw = popTrailingOperand()
                if (baseRaw != null) {
                    flushText()
                    val (expRaw, nextIdx) = readLeadingPowerExponent(expression, i + 1, base)
                    val fullRaw = "$baseRaw^$expRaw"
                    pieces += RawPiece(
                        raw = fullRaw,
                        segment = ExprSegment.Power(
                            base = stripOuterParensIfBalanced(baseRaw),
                            exponent = stripOuterParensIfBalanced(expRaw)
                        )
                    )
                    i = nextIdx
                    continue
                }
            }

            // 3. Check stacked common fraction (`numerator/denominator`)
            if (ch == '/') {
                val numRaw = popTrailingOperand()
                if (numRaw != null) {
                    flushText()
                    val (denRaw, nextIdx) = readLeadingFractionOperand(expression, i + 1, base)
                    val fullRaw = "$numRaw/$denRaw"
                    pieces += RawPiece(
                        raw = fullRaw,
                        segment = ExprSegment.Fraction(
                            numerator = stripOuterParensIfBalanced(numRaw),
                            denominator = stripOuterParensIfBalanced(denRaw)
                        )
                    )
                    i = nextIdx
                    continue
                }
            }

            textBuf.append(ch)
            i++
        }
        flushText()
        return pieces.map { it.segment }
    }

    /**
     * Parses [expression] into structured [EditableSegment]s carrying exact source offsets in
     * [expression] so tapping anywhere inside digits, fractions, exponents, or roots places
     * the cursor accurately.
     */
    fun parseEditableSegments(expression: String, base: Int): List<EditableSegment> {
        if (expression.isEmpty()) return emptyList()

        data class RawEditable(val raw: String, val start: Int, val end: Int, val segment: EditableSegment)

        val pieces = mutableListOf<RawEditable>()
        val textBuf = StringBuilder()
        var textBufStart = 0

        fun flushText() {
            if (textBuf.isNotEmpty()) {
                val raw = textBuf.toString()
                val formatted = formatDisplayExpression(raw)
                if (formatted.isNotEmpty()) {
                    pieces += RawEditable(
                        raw = raw,
                        start = textBufStart,
                        end = textBufStart + raw.length,
                        segment = EditableSegment.Text(
                            text = formatted,
                            raw = raw,
                            startIndex = textBufStart,
                            endIndex = textBufStart + raw.length
                        )
                    )
                }
                textBuf.clear()
            }
        }

        fun popTrailingOperandWithRange(): Triple<String, Int, Int>? {
            var end = textBuf.length
            while (end > 0 && textBuf[end - 1].isWhitespace()) end--
            if (end == 0) {
                val prev = pieces.lastOrNull() ?: return null
                if (prev.segment is EditableSegment.Text) return null
                pieces.removeAt(pieces.lastIndex)
                return Triple(prev.raw, prev.start, prev.end)
            }
            val operandStart = findTrailingOperandStart(textBuf, end, base) ?: return null
            val before = textBuf.substring(0, operandStart)
            val operand = textBuf.substring(operandStart, end)
            val absStart = textBufStart + operandStart
            val absEnd = textBufStart + end
            textBuf.clear()
            textBuf.append(before)
            return Triple(operand, absStart, absEnd)
        }

        fun strippedRange(raw: String, absStart: Int, absEnd: Int): Triple<String, Int, Int> {
            val trimmedLeading = raw.indexOfFirst { !it.isWhitespace() }
            if (trimmedLeading < 0) return Triple("", absStart, absStart)
            val trimmedTrailing = raw.indexOfLast { !it.isWhitespace() }
            val tStart = absStart + trimmedLeading
            val tEnd = absStart + trimmedTrailing + 1
            val s = expression.substring(tStart, tEnd)
            val stripped = stripOuterParensIfBalanced(s)
            return if (stripped.length == s.length - 2 && s.startsWith('(') && s.endsWith(')')) {
                Triple(stripped, tStart + 1, tEnd - 1)
            } else {
                Triple(stripped, tStart, tEnd)
            }
        }

        var i = 0
        while (i < expression.length) {
            val ch = expression[i]

            val rootPrefix = readRootPrefixAt(expression, i)
            if (rootPrefix != null) {
                val (degreeStr, afterRootIdx) = rootPrefix
                flushText()
                val (radicandRaw, nextIdx) = readRootRadicand(expression, afterRootIdx, base)
                val (radText, radStart, radEnd) = if (radicandRaw.isEmpty()) {
                    Triple("", afterRootIdx, afterRootIdx)
                } else {
                    strippedRange(radicandRaw, afterRootIdx, nextIdx)
                }
                val fullRaw = expression.substring(i, nextIdx)
                pieces += RawEditable(
                    raw = fullRaw,
                    start = i,
                    end = nextIdx,
                    segment = EditableSegment.Root(
                        index = degreeStr,
                        radicand = radText,
                        radicandStart = radStart,
                        radicandEnd = radEnd,
                        prefixEnd = afterRootIdx,
                        startIndex = i,
                        endIndex = nextIdx
                    )
                )
                i = nextIdx
                continue
            }

            if (ch == '^') {
                val baseTriple = popTrailingOperandWithRange()
                if (baseTriple != null) {
                    val (baseRaw, baseAbsStart, baseAbsEnd) = baseTriple
                    flushText()
                    val (expRaw, nextIdx) = readLeadingPowerExponent(expression, i + 1, base)
                    val (baseText, bStart, bEnd) = strippedRange(baseRaw, baseAbsStart, baseAbsEnd)
                    val (expText, eStart, eEnd) = if (expRaw.isEmpty()) {
                        Triple("", i + 1, i + 1)
                    } else {
                        strippedRange(expRaw, i + 1, nextIdx)
                    }
                    val fullRaw = expression.substring(baseAbsStart, nextIdx)
                    pieces += RawEditable(
                        raw = fullRaw,
                        start = baseAbsStart,
                        end = nextIdx,
                        segment = EditableSegment.Power(
                            base = baseText,
                            baseStart = bStart,
                            baseEnd = bEnd,
                            exponent = expText,
                            expStart = eStart,
                            expEnd = eEnd,
                            caretIndex = i,
                            startIndex = baseAbsStart,
                            endIndex = nextIdx
                        )
                    )
                    i = nextIdx
                    continue
                }
            }

            if (ch == '/') {
                val numTriple = popTrailingOperandWithRange()
                if (numTriple != null) {
                    val (numRaw, numAbsStart, numAbsEnd) = numTriple
                    flushText()
                    val (denRaw, nextIdx) = readLeadingFractionOperand(expression, i + 1, base)
                    val (numText, nStart, nEnd) = strippedRange(numRaw, numAbsStart, numAbsEnd)
                    val (denText, dStart, dEnd) = if (denRaw.isEmpty()) {
                        Triple("", i + 1, i + 1)
                    } else {
                        strippedRange(denRaw, i + 1, nextIdx)
                    }
                    val fullRaw = expression.substring(numAbsStart, nextIdx)
                    pieces += RawEditable(
                        raw = fullRaw,
                        start = numAbsStart,
                        end = nextIdx,
                        segment = EditableSegment.Fraction(
                            numerator = numText,
                            numStart = nStart,
                            numEnd = nEnd,
                            denominator = denText,
                            denStart = dStart,
                            denEnd = dEnd,
                            slashIndex = i,
                            startIndex = numAbsStart,
                            endIndex = nextIdx
                        )
                    )
                    i = nextIdx
                    continue
                }
            }

            if (textBuf.isEmpty()) {
                textBufStart = i
            }
            textBuf.append(ch)
            i++
        }
        flushText()
        return pieces.map { it.segment }
    }

    private fun readRootPrefixAt(expression: String, startIndex: Int): Pair<String?, Int>? {
        val ch = expression[startIndex]
        if (ch == CBRT_SYMBOL) return "3" to (startIndex + 1)
        if (ch == SQRT_SYMBOL) return null to (startIndex + 1)
        if (isSuperscriptDigit(ch)) {
            var idx = startIndex
            val digits = StringBuilder()
            while (idx < expression.length) {
                val d = fromSuperscriptChar(expression[idx]) ?: break
                digits.append(d)
                idx++
            }
            if (idx < expression.length && expression[idx] == SQRT_SYMBOL) {
                return digits.toString() to (idx + 1)
            }
        }
        return null
    }

    private fun findTrailingOperandStart(buf: StringBuilder, end: Int, base: Int): Int? {
        if (end <= 0) return null
        var idx = end - 1
        // Include trailing postfix '!'
        while (idx >= 0 && buf[idx] == FACTORIAL_SYMBOL) idx--
        if (idx < 0) return null

        val start: Int = if (buf[idx] == ')') {
            var depth = 0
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
            // Include any leading lowercase function name or '~' before '('
            var fnStart = idx
            while (fnStart > 0 && (buf[fnStart - 1].isLowerCase() || buf[fnStart - 1] == '2' && fnStart >= 4 && buf.substring(fnStart - 4, fnStart) == "log2")) {
                if (buf[fnStart - 1] == '2') {
                    fnStart -= 4
                    break
                }
                fnStart--
            }
            if (fnStart > 0 && buf[fnStart - 1] == BIT_NOT_SYMBOL) fnStart--
            if (fnStart < idx) {
                val candidate = buf.substring(fnStart, idx + 1)
                if (MATH_FUNCTIONS.any { "$it(" == candidate } || candidate == "~(") {
                    fnStart
                } else {
                    idx
                }
            } else {
                idx
            }
        } else {
            while (idx >= 0 && (isOperandChar(buf[idx], base) || buf[idx] == '.' || buf[idx] == PI_SYMBOL)) {
                idx--
            }
            // Include leading root prefix if attached
            while (idx >= 0 && (isRootPrefixSymbol(buf[idx]) || isSuperscriptDigit(buf[idx]))) {
                idx--
            }
            val opStart = idx + 1
            if (opStart == end) return null
            opStart
        }
        return start
    }

    private fun readRootRadicand(expression: String, startIndex: Int, base: Int): Pair<String, Int> {
        var i = startIndex
        while (i < expression.length && expression[i].isWhitespace()) i++
        if (i >= expression.length) return "" to i
        val start = i
        if (expression[i] == '(') {
            return readBalancedGroup(expression, i)
        }
        if (expression[i] == '-' || expression[i] == '−') i++
        val nestedRoot = if (i < expression.length) readRootPrefixAt(expression, i) else null
        if (nestedRoot != null) {
            val (_, nextIdx) = readRootRadicand(expression, nestedRoot.second, base)
            return expression.substring(start, nextIdx) to nextIdx
        }
        while (i < expression.length && (isOperandChar(expression[i], base) || expression[i] == '.' || expression[i] == PI_SYMBOL)) {
            i++
        }
        while (i < expression.length && expression[i] == FACTORIAL_SYMBOL) i++
        return expression.substring(start, i) to i
    }

    private fun readLeadingPowerExponent(expression: String, startIndex: Int, base: Int): Pair<String, Int> {
        var i = startIndex
        while (i < expression.length && expression[i].isWhitespace()) i++
        if (i >= expression.length) return "" to i
        val start = i
        if (expression[i] == '(') {
            return readBalancedGroup(expression, i)
        }
        val funcMatch = matchFunctionAt(expression, i)
        if (funcMatch != null) {
            val parenIdx = i + funcMatch.length - 1
            val (_, endIdx) = readBalancedGroup(expression, parenIdx)
            return expression.substring(start, endIdx) to endIdx
        }
        if (expression[i] == '-' || expression[i] == '−') i++
        val rootPrefix = if (i < expression.length) readRootPrefixAt(expression, i) else null
        if (rootPrefix != null) {
            val (_, endIdx) = readRootRadicand(expression, rootPrefix.second, base)
            return expression.substring(start, endIdx) to endIdx
        }
        while (i < expression.length && (isOperandChar(expression[i], base) || expression[i] == '.' || expression[i] == PI_SYMBOL)) {
            i++
        }
        while (i < expression.length && expression[i] == FACTORIAL_SYMBOL) i++
        return expression.substring(start, i) to i
    }

    private fun readLeadingFractionOperand(expression: String, startIndex: Int, base: Int): Pair<String, Int> {
        var i = startIndex
        while (i < expression.length && expression[i].isWhitespace()) i++
        if (i >= expression.length) return "" to i

        val start = i
        val funcMatch = matchFunctionAt(expression, i)
        if (funcMatch != null) {
            val parenIdx = i + funcMatch.length - 1
            val (_, endIdx) = readBalancedGroup(expression, parenIdx)
            return readOptionalPowerSuffix(expression, start, endIdx, base)
        }
        val rootPrefix = readRootPrefixAt(expression, i)
        if (rootPrefix != null) {
            val (_, endIdx) = readRootRadicand(expression, rootPrefix.second, base)
            return readOptionalPowerSuffix(expression, start, endIdx, base)
        }
        if (expression[i] == '(') {
            val (_, endIdx) = readBalancedGroup(expression, i)
            return readOptionalPowerSuffix(expression, start, endIdx, base)
        }
        while (i < expression.length && (isOperandChar(expression[i], base) || expression[i] == '.' || expression[i] == PI_SYMBOL)) {
            i++
        }
        while (i < expression.length && expression[i] == FACTORIAL_SYMBOL) i++
        return readOptionalPowerSuffix(expression, start, i, base)
    }

    private fun readOptionalPowerSuffix(expression: String, start: Int, currentEnd: Int, base: Int): Pair<String, Int> {
        if (currentEnd < expression.length && expression[currentEnd] == '^') {
            val (_, expEnd) = readLeadingPowerExponent(expression, currentEnd + 1, base)
            return expression.substring(start, expEnd) to expEnd
        }
        return expression.substring(start, currentEnd) to currentEnd
    }

    private fun readBalancedGroup(expression: String, openIndex: Int): Pair<String, Int> {
        var i = openIndex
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
        return expression.substring(openIndex, i) to i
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
     * Formats an expression with clean math symbols (`−`, `×`, `/`, `≪`, `≫`, `⊕`, `&`, `|`) for display.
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

    fun appendDecimalPoint(expression: String, base: Int): String {
        if (expression.isEmpty()) return "0."
        val last = expression.last()
        if (last == '(' || isRootPrefixSymbol(last) || CalcOperator.isOperatorChar(last)) {
            return "${expression}0."
        }
        if (last == ')' || last == PI_SYMBOL || last == FACTORIAL_SYMBOL) {
            return "$expression*0."
        }
        var i = expression.lastIndex
        while (i >= 0) {
            val ch = expression[i]
            if (ch == '.') return expression
            if (!isOperandChar(ch, base)) break
            i--
        }
        return "$expression."
    }

    fun appendSqrt(expression: String): String {
        if (expression.isEmpty()) return SQRT_SYMBOL.toString()
        val last = expression.last()
        val cleaned = if (last == '.') "${expression}0" else expression
        return "$cleaned$SQRT_SYMBOL"
    }

    fun appendNthRoot(expression: String, degree: Int): String {
        val clamped = degree.coerceIn(2, MAX_ROOT_DEGREE)
        val prefix = formatRootPrefix(clamped)
        if (expression.isEmpty()) return prefix
        val last = expression.last()
        val cleaned = if (last == '.') "${expression}0" else expression
        return "$cleaned$prefix"
    }

    fun appendFunction(expression: String, funcName: String): String {
        val token = if (funcName.endsWith('(')) funcName else "$funcName("
        if (expression.isEmpty()) return token
        val last = expression.last()
        val cleaned = if (last == '.') "${expression}0" else expression
        return "$cleaned$token"
    }

    /**
     * Wraps the trailing operand (including a leading unary `-`) for unary value wrappers
     * (`abs`, `floor`, `ceil`) when invoked right after a value (e.g. `-5` -> `abs(-5)`).
     * When the expression is empty or ends with an operator / `(`, inserts prefix form (`abs(`).
     */
    fun wrapOrAppendFunction(expression: String, funcName: String, base: Int): String {
        if (funcName != "abs" && funcName != "floor" && funcName != "ceil") {
            return appendFunction(expression, funcName)
        }
        val token = "$funcName("
        if (expression.isEmpty()) return token
        val last = expression.last()
        if (last == '(' || isRootPrefixSymbol(last) || CalcOperator.isOperatorChar(last)) {
            return "$expression$token"
        }
        val cleaned = if (last == '.') "${expression}0" else expression
        val buf = StringBuilder(cleaned)
        var start = findTrailingOperandStart(buf, buf.length, base) ?: return "$cleaned$token"
        if (start > 0 && cleaned[start - 1] == '-' && isUnaryPosition(cleaned, start - 1)) {
            start--
        }
        val before = cleaned.substring(0, start)
        val inner = stripOuterParensIfBalanced(cleaned.substring(start))
        return "$before$funcName($inner)"
    }

    fun appendConstant(expression: String, symbol: Char): String {
        if (expression.isEmpty()) return symbol.toString()
        val last = expression.last()
        val cleaned = if (last == '.') "${expression}0" else expression
        return "$cleaned$symbol"
    }

    fun appendPostfix(expression: String, symbol: Char): String {
        if (expression.isEmpty()) return ""
        val last = expression.last()
        if (last == '(' || isRootPrefixSymbol(last) || CalcOperator.isOperatorChar(last)) {
            return expression
        }
        val cleaned = if (last == '.') "${expression}0" else expression
        return "$cleaned$symbol"
    }

    fun appendSquare(expression: String): String {
        if (expression.isEmpty()) return ""
        val last = expression.last()
        if (last == '(' || isRootPrefixSymbol(last) || CalcOperator.isOperatorChar(last)) return expression
        val cleaned = if (last == '.') "${expression}0" else expression
        return "$cleaned^2"
    }

    fun appendCube(expression: String): String {
        if (expression.isEmpty()) return ""
        val last = expression.last()
        if (last == '(' || isRootPrefixSymbol(last) || CalcOperator.isOperatorChar(last)) return expression
        val cleaned = if (last == '.') "${expression}0" else expression
        return "$cleaned^3"
    }

    fun appendReciprocal(expression: String, base: Int): String {
        if (expression.isEmpty()) return "1/("
        val last = expression.last()
        if (last == '(' || isRootPrefixSymbol(last) || CalcOperator.isOperatorChar(last)) {
            return "${expression}1/("
        }
        val buf = StringBuilder(expression)
        val start = findTrailingOperandStart(buf, buf.length, base) ?: return "1/($expression)"
        val before = expression.substring(0, start)
        val target = expression.substring(start)
        return "${before}1/($target)"
    }

    fun toggleSign(expression: String, base: Int): String {
        if (expression.isEmpty()) return "-"
        if (expression == "-") return ""
        val buf = StringBuilder(expression)
        val start = findTrailingOperandStart(buf, buf.length, base)
        if (start == null) {
            return if (expression.endsWith("-")) expression.dropLast(1) else "$expression-"
        }
        return if (start > 0 && expression[start - 1] == '-' && isUnaryPosition(expression, start - 1)) {
            expression.substring(0, start - 1) + expression.substring(start)
        } else {
            expression.substring(0, start) + "-" + expression.substring(start)
        }
    }

    /**
     * Deletes the last logical token (e.g. `sin(`, `log2(`, `~(` or `³√`) or single character.
     */
    fun deleteLastToken(expression: String): String {
        if (expression.isEmpty()) return ""
        if (expression.endsWith('(')) {
            if (expression.endsWith("~(")) return expression.dropLast(2)
            for (fn in MATH_FUNCTIONS) {
                val call = "$fn("
                if (expression.endsWith(call)) {
                    return expression.dropLast(call.length)
                }
            }
        }
        if (expression.endsWith(SQRT_SYMBOL)) {
            var idx = expression.lastIndex - 1
            while (idx >= 0 && isSuperscriptDigit(expression[idx])) idx--
            return expression.substring(0, idx + 1)
        }
        return expression.dropLast(1)
    }

    /**
     * Steps a cursor one logical token to the left (skipping inside `sin(`, `³√`, etc.).
     */
    fun stepCursorLeft(expression: String, cursor: Int): Int {
        val clamped = cursor.coerceIn(0, expression.length)
        if (clamped == 0) return 0
        return deleteLastToken(expression.substring(0, clamped)).length
    }

    /**
     * Steps a cursor one logical token to the right (skipping inside `sin(`, `³√`, etc.).
     */
    fun stepCursorRight(expression: String, cursor: Int): Int {
        val clamped = cursor.coerceIn(0, expression.length)
        if (clamped >= expression.length) return expression.length
        val fn = matchFunctionAt(expression, clamped)
        if (fn != null) return (clamped + fn.length).coerceAtMost(expression.length)
        val root = readRootPrefixAt(expression, clamped)
        if (root != null) return root.second.coerceAtMost(expression.length)
        return (clamped + 1).coerceAtMost(expression.length)
    }

    fun appendSmartParenthesis(expression: String): String {
        val openCount = expression.count { it == '(' }
        val closeCount = expression.count { it == ')' }
        val last = expression.lastOrNull()
        val shouldOpen = last == null || last == '(' || isRootPrefixSymbol(last) || CalcOperator.isOperatorChar(last)
        return if (shouldOpen || openCount <= closeCount) {
            "$expression("
        } else {
            "$expression)"
        }
    }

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
     * Evaluates [expression] in [base] (2..36) using exact rational arithmetic for core ops,
     * indexed roots, exact `BigInteger` bitwise operations, factorials, and high-precision
     * scientific functions.
     */
    fun evaluate(expression: String, base: Int, useDegrees: Boolean = false): CalcEvalResult {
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
            evalRpn(rpn, base, useDegrees)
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
        data class NumberToken(val value: Rational, val isIrrational: Boolean = false) : Token
        data class OpToken(val op: CalcOperator) : Token
        data class RootToken(val degree: Int) : Token
        data class FuncToken(val name: String) : Token
        data object FactorialToken : Token
        data object LParen : Token
        data object RParen : Token
    }

    private fun isOperandChar(ch: Char, base: Int): Boolean =
        BaseConverter.isValidCharForBase(ch, base)

    private fun isUnaryPosition(expression: String, index: Int): Boolean {
        if (index == 0) return true
        val prev = expression[index - 1]
        return prev == '(' || isRootPrefixSymbol(prev) || CalcOperator.isOperatorChar(prev)
    }

    private fun matchFunctionAt(expression: String, index: Int): String? {
        if (expression[index] == BIT_NOT_SYMBOL &&
            index + 1 < expression.length &&
            expression[index + 1] == '('
        ) {
            return "~("
        }
        for (fn in MATH_FUNCTIONS) {
            val call = "$fn("
            if (expression.startsWith(call, startIndex = index)) {
                return call
            }
        }
        return null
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

        fun maybeInsertImplicitMul() {
            val prev = tokens.lastOrNull()
            if (prev is Token.NumberToken || prev is Token.RParen || prev is Token.FactorialToken) {
                tokens += Token.OpToken(CalcOperator.MUL)
            }
        }

        while (i < expression.length) {
            val ch = expression[i]
            if (ch.isWhitespace()) {
                i++
                continue
            }

            val funcCall = matchFunctionAt(expression, i)
            if (funcCall != null) {
                maybeInsertImplicitMul()
                val name = funcCall.dropLast(1)
                tokens += Token.FuncToken(name)
                tokens += Token.LParen
                i += funcCall.length
                continue
            }

            val rootPrefix = readRootPrefixAt(expression, i)
            if (rootPrefix != null) {
                maybeInsertImplicitMul()
                val deg = rootPrefix.first?.toIntOrNull() ?: 2
                if (deg < 2 || deg > MAX_ROOT_DEGREE) {
                    throw IllegalArgumentException("Root degree must be 2–$MAX_ROOT_DEGREE")
                }
                tokens += Token.RootToken(deg)
                i = rootPrefix.second
                continue
            }

            when {
                ch == '(' -> {
                    maybeInsertImplicitMul()
                    tokens += Token.LParen
                    i++
                }
                ch == ')' -> {
                    tokens += Token.RParen
                    i++
                }
                ch == PI_SYMBOL -> {
                    maybeInsertImplicitMul()
                    tokens += Token.NumberToken(Rational.fromDouble(Math.PI), isIrrational = true)
                    i++
                }
                ch == FACTORIAL_SYMBOL -> {
                    tokens += Token.FactorialToken
                    i++
                }
                ch == '<' && i + 1 < expression.length && expression[i + 1] == '<' -> {
                    tokens += Token.OpToken(CalcOperator.SHL)
                    i += 2
                }
                ch == '>' && i + 1 < expression.length && expression[i + 1] == '>' -> {
                    tokens += Token.OpToken(CalcOperator.SHR)
                    i += 2
                }
                else -> {
                    val op = CalcOperator.fromChar(ch)
                    if (op != null) {
                        val prev = tokens.lastOrNull()
                        val isUnaryMinus = op == CalcOperator.SUB &&
                            (prev == null || prev is Token.LParen || prev is Token.OpToken || prev is Token.RootToken)
                        if (isUnaryMinus) {
                            if (i + 1 < expression.length &&
                                (isOperandChar(expression[i + 1], base) || expression[i + 1] == '.')
                            ) {
                                i++
                                val (num, nextIdx) = readNumberToken(expression, i, base)
                                tokens += Token.NumberToken(num.negate())
                                i = nextIdx
                            } else if (i + 1 < expression.length &&
                                (expression[i + 1] == '(' ||
                                    expression[i + 1] == PI_SYMBOL ||
                                    readRootPrefixAt(expression, i + 1) != null ||
                                    matchFunctionAt(expression, i + 1) != null)
                            ) {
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
                        if (prev is Token.RParen || prev is Token.FactorialToken) {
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
                Token.FactorialToken -> output += token
                is Token.RootToken -> ops.addLast(token)
                is Token.FuncToken -> ops.addLast(token)
                is Token.OpToken -> {
                    while (ops.isNotEmpty()) {
                        val top = ops.last()
                        when (top) {
                            is Token.RootToken -> output += ops.removeLast()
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
                    if (ops.isNotEmpty() && ops.last() is Token.FuncToken) {
                        output += ops.removeLast()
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

    private fun evalRpn(rpn: List<Token>, base: Int, useDegrees: Boolean): EvalValue {
        val stack = ArrayDeque<EvalValue>()
        for (token in rpn) {
            when (token) {
                is Token.NumberToken -> stack.addLast(EvalValue(token.value, token.isIrrational))
                Token.FactorialToken -> {
                    if (stack.isEmpty()) throw IllegalArgumentException("Incomplete expression")
                    val operand = stack.removeLast()
                    if (operand.isIrrational || !operand.rational.isInteger) {
                        throw ArithmeticException("Factorial requires a whole number")
                    }
                    val nBig = operand.rational.numerator
                    if (nBig.signum() < 0) throw ArithmeticException("Factorial requires a non-negative integer")
                    if (nBig > BigInteger.valueOf(MAX_FACTORIAL.toLong())) {
                        throw ArithmeticException("Factorial too large (max $MAX_FACTORIAL!)")
                    }
                    var acc = BigInteger.ONE
                    for (k in 2..nBig.toInt()) {
                        acc = acc.multiply(BigInteger.valueOf(k.toLong()))
                    }
                    stack.addLast(EvalValue(Rational.of(acc), isIrrational = false))
                }
                is Token.RootToken -> {
                    if (stack.isEmpty()) throw IllegalArgumentException("Incomplete expression")
                    val operand = stack.removeLast()
                    val result = computeRationalRoot(operand.rational, token.degree, base)
                    stack.addLast(
                        EvalValue(
                            rational = result.rational,
                            isIrrational = operand.isIrrational || result.isIrrational
                        )
                    )
                }
                is Token.FuncToken -> {
                    if (stack.isEmpty()) throw IllegalArgumentException("Incomplete expression")
                    val operand = stack.removeLast()
                    stack.addLast(evalFunction(token.name, operand, useDegrees))
                }
                is Token.OpToken -> {
                    if (stack.size < 2) throw IllegalArgumentException("Incomplete expression")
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
                        CalcOperator.BIT_AND -> {
                            val (a, b) = requireIntPair(left, right, "AND")
                            EvalValue(Rational.of(a.and(b)), isIrrational = false)
                        }
                        CalcOperator.BIT_OR -> {
                            val (a, b) = requireIntPair(left, right, "OR")
                            EvalValue(Rational.of(a.or(b)), isIrrational = false)
                        }
                        CalcOperator.BIT_XOR -> {
                            val (a, b) = requireIntPair(left, right, "XOR")
                            EvalValue(Rational.of(a.xor(b)), isIrrational = false)
                        }
                        CalcOperator.SHL -> {
                            val (a, b) = requireIntPair(left, right, "Shift")
                            if (b.signum() < 0 || b > BigInteger.valueOf(MAX_SHIFT.toLong())) {
                                throw ArithmeticException("Shift must be 0–$MAX_SHIFT")
                            }
                            EvalValue(Rational.of(a.shiftLeft(b.toInt())), isIrrational = false)
                        }
                        CalcOperator.SHR -> {
                            val (a, b) = requireIntPair(left, right, "Shift")
                            if (b.signum() < 0 || b > BigInteger.valueOf(MAX_SHIFT.toLong())) {
                                throw ArithmeticException("Shift must be 0–$MAX_SHIFT")
                            }
                            EvalValue(Rational.of(a.shiftRight(b.toInt())), isIrrational = false)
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
                                if (maxOperandBits > 1 && maxOperandBits.toLong() * abs(exp) > MAX_RESULT_BITS) {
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
                                if (maxRootBits > 1 && maxRootBits.toLong() * abs(power) > MAX_RESULT_BITS) {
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
        if (stack.size != 1) throw IllegalArgumentException("Invalid expression")
        return stack.last()
    }

    private fun requireIntPair(left: EvalValue, right: EvalValue, opName: String): Pair<BigInteger, BigInteger> {
        if (left.isIrrational || right.isIrrational || !left.rational.isInteger || !right.rational.isInteger) {
            throw ArithmeticException("$opName requires whole numbers")
        }
        return left.rational.numerator to right.rational.numerator
    }

    private fun evalFunction(name: String, operand: EvalValue, useDegrees: Boolean): EvalValue {
        return when (name) {
            "abs" -> EvalValue(operand.rational.abs(), operand.isIrrational)
            "floor" -> EvalValue(Rational.of(operand.rational.floorToBigInteger()), false)
            "ceil" -> EvalValue(Rational.of(operand.rational.ceilToBigInteger()), false)
            "~" -> {
                if (operand.isIrrational || !operand.rational.isInteger) {
                    throw ArithmeticException("NOT requires a whole number")
                }
                EvalValue(Rational.of(operand.rational.numerator.not()), false)
            }
            "sin" -> {
                val x = operand.rational.toDouble()
                val rad = if (useDegrees) Math.toRadians(x) else x
                val res = sin(rad)
                val rat = Rational.fromDouble(res)
                EvalValue(rat, isIrrational = !rat.isInteger)
            }
            "cos" -> {
                val x = operand.rational.toDouble()
                val rad = if (useDegrees) Math.toRadians(x) else x
                val res = cos(rad)
                val rat = Rational.fromDouble(res)
                EvalValue(rat, isIrrational = !rat.isInteger)
            }
            "tan" -> {
                val x = operand.rational.toDouble()
                val rad = if (useDegrees) Math.toRadians(x) else x
                val c = cos(rad)
                if (abs(c) < 1e-12) throw ArithmeticException("Undefined (tan asymptote)")
                val rat = Rational.fromDouble(tan(rad))
                EvalValue(rat, isIrrational = !rat.isInteger)
            }
            "ln" -> {
                val x = operand.rational.toDouble()
                if (x <= 0.0) throw ArithmeticException("ln requires a positive number")
                val rat = Rational.fromDouble(ln(x))
                EvalValue(rat, isIrrational = !rat.isInteger)
            }
            "log" -> {
                val x = operand.rational.toDouble()
                if (x <= 0.0) throw ArithmeticException("log requires a positive number")
                val rat = Rational.fromDouble(log10(x))
                EvalValue(rat, isIrrational = !rat.isInteger)
            }
            "log2" -> {
                val x = operand.rational.toDouble()
                if (x <= 0.0) throw ArithmeticException("log₂ requires a positive number")
                val rat = Rational.fromDouble(log2(x))
                EvalValue(rat, isIrrational = !rat.isInteger)
            }
            else -> throw IllegalArgumentException("Unknown function '$name'")
        }
    }

    private fun computeRationalRoot(value: Rational, n: Int, base: Int): EvalValue {
        require(n >= 2) { "Root degree must be at least 2" }
        if (value.isZero) return EvalValue(Rational.ZERO, isIrrational = false)
        if (value.isNegative && n % 2 == 0) {
            val label = if (n == 2) "square root" else "even root"
            throw ArithmeticException("Cannot take $label of a negative number")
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

        val bigBase = BigInteger.valueOf(base.toLong())
        var scaleDigits = MAX_FRACTION_DIGITS + 8
        var scale = bigBase.pow(scaleDigits)
        while (scale.bitLength() < MIN_ROOT_SCALE_BITS) {
            scaleDigits += 4
            scale = bigBase.pow(scaleDigits)
        }

        // Guard against astronomical BigInteger allocations for high-degree roots (e.g. 64√x in Base 36)
        if (scale.bitLength().toLong() * n.toLong() > MAX_ROOT_SCALE_PRODUCT_BITS) {
            val absDouble = value.abs().toDouble()
            val rootDouble = if (absDouble.isFinite() && absDouble > 0.0) {
                absDouble.pow(1.0 / n.toDouble())
            } else {
                val logAbsNum = lnBigInteger(absNum)
                val logDen = lnBigInteger(den)
                exp((logAbsNum - logDen) / n.toDouble())
            }
            val signedDouble = if (isNeg) -rootDouble else rootDouble
            return EvalValue(Rational.fromDouble(signedDouble), isIrrational = true)
        }

        val scalePowN = scale.pow(n)
        val scaledInteger = absNum.multiply(scalePowN).divide(den)
        val approxNum = integerNthRootFloor(scaledInteger, n)
        val signedApprox = if (isNeg) approxNum.negate() else approxNum
        return EvalValue(Rational.of(signedApprox, scale), isIrrational = true)
    }

    private fun lnBigInteger(value: BigInteger): Double {
        val bits = value.bitLength()
        if (bits <= 1000) return ln(value.toDouble())
        val shift = bits - 53
        val top = value.shiftRight(shift).toDouble()
        return ln(top) + shift * ln(2.0)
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
