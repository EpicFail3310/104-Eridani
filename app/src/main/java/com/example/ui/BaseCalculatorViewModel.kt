package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.domain.BaseCalculatorEngine
import com.example.domain.BaseConverter
import com.example.domain.CalcEvalResult
import com.example.domain.CalcHistoryEntry
import com.example.domain.CalcOperator
import com.example.domain.DivisionDisplayMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BaseCalculatorUiState(
    val base: Int = 10,
    val expression: String = "",
    val evalResult: CalcEvalResult = CalcEvalResult.Empty,
    val divisionMode: DivisionDisplayMode = DivisionDisplayMode.FRACTION,
    val isEridianMode: Boolean = false,
    val showHistory: Boolean = false,
    val showBasePicker: Boolean = false,
    val history: List<CalcHistoryEntry> = emptyList(),
    val statusNotice: String? = null
) {
    val isEridianActive: Boolean
        get() = base == 6 && isEridianMode

    val copyableResultText: String
        get() = when (val res = evalResult) {
            is CalcEvalResult.Success -> {
                val raw = when {
                    res.isIrrational -> res.formattedRadix
                    res.rational.isInteger -> res.formattedQuotient
                    divisionMode == DivisionDisplayMode.FRACTION ->
                        res.formattedFraction ?: res.formattedQuotient
                    divisionMode == DivisionDisplayMode.REMAINDER && res.formattedRemainder != null ->
                        "${res.formattedQuotient} R ${res.formattedRemainder}"
                    else -> res.formattedRadix
                }
                if (isEridianActive) {
                    BaseCalculatorEngine.formatValueAsEridian(raw)
                } else {
                    raw
                }
            }
            else -> ""
        }
}

class BaseCalculatorViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(BaseCalculatorUiState())
    val uiState: StateFlow<BaseCalculatorUiState> = _uiState.asStateFlow()

    private var nextHistoryId = 1L

    fun onDigitTap(digit: Char) {
        val current = _uiState.value
        val resolved = if (current.base == 6) {
            val senary = BaseConverter.sanitizeSenaryInput(digit.toString())
            if (senary.digits.length == 1 && !senary.hadInvalidChars) {
                if (senary.containedEridianSymbols && !current.isEridianMode) {
                    _uiState.update { it.copy(isEridianMode = true) }
                }
                senary.digits[0]
            } else {
                digit
            }
        } else {
            digit
        }
        if (!BaseConverter.isValidCharForBase(resolved, current.base)) return
        if (current.expression.length >= MAX_EXPRESSION_LENGTH) return

        val nextExpr = current.expression + resolved.uppercaseChar()
        updateExpression(nextExpr)
    }

    fun onDecimalPointTap() {
        val current = _uiState.value
        if (current.expression.length >= MAX_EXPRESSION_LENGTH) return
        val nextExpr = BaseCalculatorEngine.appendDecimalPoint(current.expression, current.base)
        if (nextExpr == current.expression) return
        updateExpression(nextExpr)
    }

    fun onOperatorTap(op: CalcOperator) {
        val current = _uiState.value
        val nextExpr = BaseCalculatorEngine.appendOperator(current.expression, op)
        if (nextExpr == current.expression) return
        updateExpression(nextExpr)
    }

    fun onSqrtTap() {
        val current = _uiState.value
        if (current.expression.length >= MAX_EXPRESSION_LENGTH) return
        val nextExpr = BaseCalculatorEngine.appendSqrt(current.expression)
        updateExpression(nextExpr)
    }

    fun onParenthesisTap() {
        val current = _uiState.value
        if (current.expression.length >= MAX_EXPRESSION_LENGTH) return
        val nextExpr = BaseCalculatorEngine.appendSmartParenthesis(current.expression)
        updateExpression(nextExpr)
    }

    fun onBackspace() {
        val current = _uiState.value
        if (current.expression.isEmpty()) return
        updateExpression(current.expression.dropLast(1))
    }

    fun onClear() {
        _uiState.update {
            it.copy(
                expression = "",
                evalResult = CalcEvalResult.Empty,
                statusNotice = null
            )
        }
    }

    fun onEquals() {
        val current = _uiState.value
        val res = BaseCalculatorEngine.evaluate(current.expression, current.base)
        if (res is CalcEvalResult.Success) {
            val displaySummary = when {
                res.isIrrational -> "≈ ${res.formattedRadix}"
                res.rational.isInteger -> res.formattedQuotient
                current.divisionMode == DivisionDisplayMode.FRACTION ->
                    res.formattedFraction ?: res.formattedQuotient
                current.divisionMode == DivisionDisplayMode.REMAINDER && res.formattedRemainder != null ->
                    "${res.formattedQuotient} R ${res.formattedRemainder}"
                else -> res.formattedRadix
            }
            val nextExpression = when {
                res.isIrrational -> res.plainRadixResult
                res.rational.isInteger -> res.formattedQuotient
                current.divisionMode == DivisionDisplayMode.RADIX -> res.plainRadixResult
                else -> res.formattedFraction ?: res.plainRadixResult
            }
            val entry = CalcHistoryEntry(
                id = nextHistoryId++,
                base = current.base,
                expression = current.expression,
                result = displaySummary,
                decimalResult = res.decimalText,
                isEridian = current.isEridianActive,
                exactFraction = res.formattedFraction
            )
            val updatedHistory = (listOf(entry) + current.history).take(MAX_HISTORY_SIZE)
            _uiState.update {
                it.copy(
                    expression = nextExpression,
                    evalResult = BaseCalculatorEngine.evaluate(nextExpression, current.base),
                    history = updatedHistory,
                    statusNotice = null
                )
            }
        } else {
            _uiState.update { it.copy(evalResult = res) }
        }
    }

    fun onPaste(rawClipboard: String) {
        val current = _uiState.value
        val trimmed = rawClipboard.trim()
        if (trimmed.isEmpty()) return
        val (sanitized, sawEridian) = BaseCalculatorEngine.sanitizeExpressionForBase(trimmed, current.base)
        if (sanitized.isEmpty()) {
            _uiState.update {
                it.copy(statusNotice = "No valid Base ${current.base} expression in clipboard")
            }
            return
        }
        val clipped = sanitized.take(MAX_EXPRESSION_LENGTH)
        val nextEridian = if (current.base == 6 && sawEridian) true else current.isEridianMode
        _uiState.update {
            it.copy(
                isEridianMode = nextEridian,
                expression = clipped,
                evalResult = BaseCalculatorEngine.evaluate(clipped, current.base),
                statusNotice = null
            )
        }
    }

    fun onSelectBase(newBase: Int) {
        val clamped = newBase.coerceIn(BaseConverter.MIN_BASE, BaseConverter.MAX_BASE)
        val current = _uiState.value
        val convertedExpr = BaseCalculatorEngine.convertExpressionBase(
            expression = current.expression,
            oldBase = current.base,
            newBase = clamped
        )
        _uiState.update {
            it.copy(
                base = clamped,
                expression = convertedExpr,
                evalResult = BaseCalculatorEngine.evaluate(convertedExpr, clamped),
                showBasePicker = false,
                statusNotice = null
            )
        }
    }

    fun onSelectDivisionMode(mode: DivisionDisplayMode) {
        _uiState.update { it.copy(divisionMode = mode) }
    }

    fun onToggleDivisionMode() {
        _uiState.update {
            val next = when (it.divisionMode) {
                DivisionDisplayMode.FRACTION -> DivisionDisplayMode.RADIX
                DivisionDisplayMode.RADIX -> DivisionDisplayMode.REMAINDER
                DivisionDisplayMode.REMAINDER -> DivisionDisplayMode.FRACTION
            }
            it.copy(divisionMode = next)
        }
    }

    fun onToggleEridianMode() {
        val current = _uiState.value
        if (current.base != 6) return
        _uiState.update { it.copy(isEridianMode = !it.isEridianMode) }
    }

    fun onSetEridianMode(enabled: Boolean) {
        val current = _uiState.value
        if (current.base != 6) return
        _uiState.update { it.copy(isEridianMode = enabled) }
    }

    fun onOpenBasePicker() {
        _uiState.update { it.copy(showBasePicker = true) }
    }

    fun onDismissBasePicker() {
        _uiState.update { it.copy(showBasePicker = false) }
    }

    fun onToggleHistory() {
        _uiState.update { it.copy(showHistory = !it.showHistory) }
    }

    fun onUseHistoryEntry(entry: CalcHistoryEntry) {
        val current = _uiState.value
        val sourceExpr = entry.exactFraction ?: entry.result
        val valueInCurrentBase = BaseCalculatorEngine.convertExpressionBase(
            expression = sourceExpr,
            oldBase = entry.base,
            newBase = current.base
        )
        _uiState.update {
            it.copy(
                expression = valueInCurrentBase,
                evalResult = BaseCalculatorEngine.evaluate(valueInCurrentBase, current.base),
                showHistory = false,
                statusNotice = null
            )
        }
    }

    fun onClearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
    }

    fun clearStatusNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }

    private fun updateExpression(nextExpr: String) {
        val base = _uiState.value.base
        _uiState.update {
            it.copy(
                expression = nextExpr,
                evalResult = BaseCalculatorEngine.evaluate(nextExpr, base),
                statusNotice = null
            )
        }
    }

    private companion object {
        const val MAX_EXPRESSION_LENGTH = 256
        const val MAX_HISTORY_SIZE = 15
    }
}
