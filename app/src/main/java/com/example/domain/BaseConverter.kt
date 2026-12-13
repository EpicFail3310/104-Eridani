package com.example.domain

import java.math.BigInteger

object BaseConverter {
    const val MIN_BASE = 2
    const val MAX_BASE = 36
    const val BASE36_MAX_INPUT_LENGTH = 24
    const val ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"

    private val MAX_BASE36_VALUE: BigInteger =
        BigInteger("Z".repeat(BASE36_MAX_INPUT_LENGTH), MAX_BASE)

    val STANDARD_BASES = listOf(2, 6, 8, 10, 12, 16, 32, 36)

    fun maxInputLengthForBase(base: Int): Int {
        val clamped = base.coerceIn(MIN_BASE, MAX_BASE)
        return MAX_BASE36_VALUE.toString(clamped).length
    }

    data class ConversionResult(
        val inputNormalized: String,
        val targetText: String,
        val decimalText: String,
        val isValid: Boolean
    )

    fun digitValue(ch: Char): Int {
        val upper = ch.uppercaseChar()
        return ALPHABET.indexOf(upper)
    }

    fun charForDigit(value: Int): Char {
        require(value in 0 until MAX_BASE) { "Digit value $value out of range 0..35" }
        return ALPHABET[value]
    }

    fun isValidCharForBase(ch: Char, base: Int): Boolean {
        if (base !in MIN_BASE..MAX_BASE) return false
        val value = digitValue(ch)
        return value in 0 until base
    }

    fun sanitizeForBase(raw: String, base: Int): String {
        if (base !in MIN_BASE..MAX_BASE) return ""
        return raw.uppercase().filter { isValidCharForBase(it, base) }
    }

    fun isValidForBase(input: String, base: Int): Boolean {
        if (base !in MIN_BASE..MAX_BASE || input.isEmpty()) return false
        return input.all { isValidCharForBase(it, base) }
    }

    fun convert(input: String, sourceBase: Int, targetBase: Int): ConversionResult {
        require(sourceBase in MIN_BASE..MAX_BASE) { "Invalid source base: $sourceBase" }
        require(targetBase in MIN_BASE..MAX_BASE) { "Invalid target base: $targetBase" }

        val clean = sanitizeForBase(input, sourceBase)
        if (clean.isEmpty()) {
            return ConversionResult(
                inputNormalized = "",
                targetText = "",
                decimalText = "",
                isValid = true
            )
        }

        val value = BigInteger(clean, sourceBase)
        val converted = value.toString(targetBase).uppercase()
        val decimal = value.toString(10)

        return ConversionResult(
            inputNormalized = clean,
            targetText = converted,
            decimalText = decimal,
            isValid = clean.length == input.trim().length
        )
    }

    fun baseName(base: Int): String = when (base) {
        2 -> "Binary"
        3 -> "Ternary"
        4 -> "Quaternary"
        5 -> "Quinary"
        6 -> "Senary"
        7 -> "Septenary"
        8 -> "Octal"
        9 -> "Nonary"
        10 -> "Decimal"
        11 -> "Undecimal"
        12 -> "Duodecimal"
        16 -> "Hexadecimal"
        20 -> "Vigesimal"
        24 -> "Base 24"
        32 -> "Base 32"
        36 -> "Base 36"
        else -> "Base $base"
    }

    fun baseShortTag(base: Int): String = when (base) {
        2 -> "BIN"
        8 -> "OCT"
        10 -> "DEC"
        12 -> "DOZ"
        16 -> "HEX"
        else -> "B$base"
    }

    fun validDigitsHint(base: Int): String {
        val clamped = base.coerceIn(MIN_BASE, MAX_BASE)
        return when {
            clamped <= 10 -> "0–${ALPHABET[clamped - 1]}"
            clamped == 11 -> "0–9, A"
            else -> "0–9, A–${ALPHABET[clamped - 1]}"
        }
    }
}
