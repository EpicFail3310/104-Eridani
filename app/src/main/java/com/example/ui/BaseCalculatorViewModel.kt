package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.domain.BaseCalculatorEngine
import com.example.domain.BaseConverter
import com.example.domain.CalcEvalResult
import com.example.domain.CalcHistoryEntry
import com.example.domain.CalcOperator
import com.example.domain.DivisionDisplayMode
import com.example.domain.FxTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BaseCalculatorUiState(
    val base: Int = 10,
    val expression: String = "",
    val cursorIndex: Int = 0,
    val evalResult: CalcEvalResult = CalcEvalResult.Empty,
    val divisionMode: DivisionDisplayMode = DivisionDisplayMode.FRACTION,
    val isEridianMode: Boolean = false,
    val isFxExpanded: Boolean = false,
    val selectedFxTab: FxTab = FxTab.SCI,
    val useDegrees: Boolean = true,
    val lastAnswer: String = "",
    val isEditingRootIndex: Boolean = false,
    val pendingRootIndex: String = "",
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
        if (current.isEditingRootIndex) {
            val resolvedDigit = if (current.base == 6) {
                val senary = BaseConverter.sanitizeSenaryInput(digit.toString())
                if (senary.digits.length == 1 && !senary.hadInvalidChars) senary.digits[0] else digit
            } else digit
            if (resolvedDigit in '0'..'9') {
                val candidate = current.pendingRootIndex + resolvedDigit
                val parsed = candidate.toIntOrNull()
                if (candidate.length <= 2 && parsed != null && parsed <= BaseCalculatorEngine.MAX_ROOT_DEGREE) {
                    _uiState.update { it.copy(pendingRootIndex = candidate, statusNotice = null) }
                }
                return
            }
            // Non-decimal digit commits the pending root index first and continues
            commitPendingRootIndexInternal()
        }

        val stateAfter = _uiState.value
        val resolved = if (stateAfter.base == 6) {
            val senary = BaseConverter.sanitizeSenaryInput(digit.toString())
            if (senary.digits.length == 1 && !senary.hadInvalidChars) {
                if (senary.containedEridianSymbols && !stateAfter.isEridianMode) {
                    _uiState.update { it.copy(isEridianMode = true) }
                }
                senary.digits[0]
            } else {
                digit
            }
        } else {
            digit
        }
        if (!BaseConverter.isValidCharForBase(resolved, stateAfter.base)) return
        if (stateAfter.expression.length >= MAX_EXPRESSION_LENGTH) return

        insertRawAtCursor(resolved.uppercaseChar().toString())
    }

    fun onDecimalPointTap() {
        commitIfEditingRootIndex()
        val current = _uiState.value
        if (current.expression.length >= MAX_EXPRESSION_LENGTH) return
        applyTransformAtCursor { before -> BaseCalculatorEngine.appendDecimalPoint(before, current.base) }
    }

    fun onOperatorTap(op: CalcOperator) {
        commitIfEditingRootIndex()
        applyTransformAtCursor { before -> BaseCalculatorEngine.appendOperator(before, op) }
    }

    fun onSqrtTap() {
        commitIfEditingRootIndex()
        if (_uiState.value.expression.length >= MAX_EXPRESSION_LENGTH) return
        applyTransformAtCursor { before -> BaseCalculatorEngine.appendSqrt(before) }
    }

    fun onCubeRootTap() {
        commitIfEditingRootIndex()
        if (_uiState.value.expression.length >= MAX_EXPRESSION_LENGTH) return
        applyTransformAtCursor { before -> BaseCalculatorEngine.appendNthRoot(before, 3) }
    }

    fun onStartOrCommitNthRoot() {
        val current = _uiState.value
        if (current.isEditingRootIndex) {
            commitPendingRootIndexInternal()
        } else {
            if (current.expression.length >= MAX_EXPRESSION_LENGTH) return
            _uiState.update { it.copy(isEditingRootIndex = true, pendingRootIndex = "", statusNotice = null) }
        }
    }

    fun onQuickRootDegree(degree: Int) {
        val clamped = degree.coerceIn(2, BaseCalculatorEngine.MAX_ROOT_DEGREE)
        val current = _uiState.value
        if (current.expression.length >= MAX_EXPRESSION_LENGTH) return
        _uiState.update { it.copy(isEditingRootIndex = false, pendingRootIndex = "") }
        applyTransformAtCursor { before -> BaseCalculatorEngine.appendNthRoot(before, clamped) }
    }

    fun onCancelRootIndex() {
        _uiState.update { it.copy(isEditingRootIndex = false, pendingRootIndex = "") }
    }

    fun onSquareTap() {
        commitIfEditingRootIndex()
        if (_uiState.value.expression.length >= MAX_EXPRESSION_LENGTH) return
        applyTransformAtCursor { before -> BaseCalculatorEngine.appendSquare(before) }
    }

    fun onCubeTap() {
        commitIfEditingRootIndex()
        if (_uiState.value.expression.length >= MAX_EXPRESSION_LENGTH) return
        applyTransformAtCursor { before -> BaseCalculatorEngine.appendCube(before) }
    }

    fun onReciprocalTap() {
        commitIfEditingRootIndex()
        val current = _uiState.value
        if (current.expression.length >= MAX_EXPRESSION_LENGTH) return
        applyTransformAtCursor { before -> BaseCalculatorEngine.appendReciprocal(before, current.base) }
    }

    fun onNegateTap() {
        commitIfEditingRootIndex()
        val current = _uiState.value
        if (current.expression.length >= MAX_EXPRESSION_LENGTH) return
        applyTransformAtCursor { before -> BaseCalculatorEngine.toggleSign(before, current.base) }
    }

    fun onFunctionTap(funcName: String) {
        commitIfEditingRootIndex()
        val current = _uiState.value
        if (current.expression.length >= MAX_EXPRESSION_LENGTH) return
        applyTransformAtCursor { before -> BaseCalculatorEngine.wrapOrAppendFunction(before, funcName, current.base) }
    }

    fun onConstantTap(symbol: Char) {
        commitIfEditingRootIndex()
        if (_uiState.value.expression.length >= MAX_EXPRESSION_LENGTH) return
        applyTransformAtCursor { before -> BaseCalculatorEngine.appendConstant(before, symbol) }
    }

    fun onPostfixTap(symbol: Char) {
        commitIfEditingRootIndex()
        if (_uiState.value.expression.length >= MAX_EXPRESSION_LENGTH) return
        applyTransformAtCursor { before -> BaseCalculatorEngine.appendPostfix(before, symbol) }
    }

    fun onAnsTap() {
        commitIfEditingRootIndex()
        val current = _uiState.value
        if (current.lastAnswer.isEmpty()) return
        if (current.expression.length >= MAX_EXPRESSION_LENGTH) return
        insertRawAtCursor(current.lastAnswer)
    }

    fun onToggleFx() {
        _uiState.update { it.copy(isFxExpanded = !it.isFxExpanded) }
    }

    fun onSelectFxTab(tab: FxTab) {
        _uiState.update { it.copy(selectedFxTab = tab) }
    }

    fun onToggleAngleMode() {
        val nextDeg = !_uiState.value.useDegrees
        _uiState.update {
            it.copy(
                useDegrees = nextDeg,
                evalResult = BaseCalculatorEngine.evaluate(it.expression, it.base, nextDeg)
            )
        }
    }

    fun onParenthesisTap() {
        commitIfEditingRootIndex()
        if (_uiState.value.expression.length >= MAX_EXPRESSION_LENGTH) return
        applyTransformAtCursor { before -> BaseCalculatorEngine.appendSmartParenthesis(before) }
    }

    fun onSetCursorIndex(index: Int) {
        _uiState.update {
            it.copy(cursorIndex = index.coerceIn(0, it.expression.length))
        }
    }

    fun onMoveCursorLeft() {
        _uiState.update {
            it.copy(cursorIndex = BaseCalculatorEngine.stepCursorLeft(it.expression, it.cursorIndex))
        }
    }

    fun onMoveCursorRight() {
        _uiState.update {
            it.copy(cursorIndex = BaseCalculatorEngine.stepCursorRight(it.expression, it.cursorIndex))
        }
    }

    fun onBackspace() {
        val current = _uiState.value
        if (current.isEditingRootIndex) {
            if (current.pendingRootIndex.isNotEmpty()) {
                _uiState.update { it.copy(pendingRootIndex = it.pendingRootIndex.dropLast(1)) }
            } else {
                _uiState.update { it.copy(isEditingRootIndex = false) }
            }
            return
        }
        val cursor = current.cursorIndex.coerceIn(0, current.expression.length)
        if (cursor <= 0) return
        val before = current.expression.substring(0, cursor)
        val after = current.expression.substring(cursor)
        val newBefore = BaseCalculatorEngine.deleteLastToken(before)
        updateExpression(newBefore + after, newCursorIndex = newBefore.length)
    }

    fun onClear() {
        _uiState.update {
            it.copy(
                expression = "",
                cursorIndex = 0,
                evalResult = CalcEvalResult.Empty,
                isEditingRootIndex = false,
                pendingRootIndex = "",
                statusNotice = null
            )
        }
    }

    fun onEquals() {
        val current = _uiState.value
        if (current.isEditingRootIndex) {
            commitPendingRootIndexInternal()
            return
        }
        val res = BaseCalculatorEngine.evaluate(current.expression, current.base, current.useDegrees)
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
                exactFraction = res.formattedFraction,
                plainResult = res.plainRadixResult
            )
            val updatedHistory = (listOf(entry) + current.history).take(MAX_HISTORY_SIZE)
            _uiState.update {
                it.copy(
                    expression = nextExpression,
                    cursorIndex = nextExpression.length,
                    lastAnswer = res.plainRadixResult,
                    evalResult = BaseCalculatorEngine.evaluate(nextExpression, current.base, current.useDegrees),
                    history = updatedHistory,
                    statusNotice = null
                )
            }
        } else {
            _uiState.update { it.copy(evalResult = res) }
        }
    }

    fun onPaste(rawClipboard: String) {
        commitIfEditingRootIndex()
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
        val cursor = current.cursorIndex.coerceIn(0, current.expression.length)
        val insertInMiddle = current.expression.isNotEmpty() && cursor < current.expression.length
        val (combined, nextCursor) = if (insertInMiddle) {
            val available = (MAX_EXPRESSION_LENGTH - current.expression.length).coerceAtLeast(0)
            val chunk = sanitized.take(available)
            val merged = current.expression.substring(0, cursor) + chunk + current.expression.substring(cursor)
            merged to (cursor + chunk.length)
        } else {
            val next = sanitized.take(MAX_EXPRESSION_LENGTH)
            next to next.length
        }
        val nextEridian = if (current.base == 6 && sawEridian) true else current.isEridianMode
        _uiState.update {
            it.copy(
                isEridianMode = nextEridian,
                expression = combined,
                cursorIndex = nextCursor,
                evalResult = BaseCalculatorEngine.evaluate(combined, current.base, current.useDegrees),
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
        val convertedAns = if (current.lastAnswer.isNotEmpty()) {
            BaseCalculatorEngine.convertExpressionBase(current.lastAnswer, current.base, clamped)
        } else {
            ""
        }
        _uiState.update {
            it.copy(
                base = clamped,
                expression = convertedExpr,
                cursorIndex = convertedExpr.length,
                lastAnswer = convertedAns,
                evalResult = BaseCalculatorEngine.evaluate(convertedExpr, clamped, current.useDegrees),
                isEditingRootIndex = false,
                pendingRootIndex = "",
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
        val sourceExpr = (entry.exactFraction ?: entry.plainResult)
            .removePrefix("≈ ")
            .removePrefix("≈")
            .trimEnd('…')
            .trim()
        val valueInCurrentBase = BaseCalculatorEngine.convertExpressionBase(
            expression = sourceExpr,
            oldBase = entry.base,
            newBase = current.base
        )
        _uiState.update {
            it.copy(
                expression = valueInCurrentBase,
                cursorIndex = valueInCurrentBase.length,
                evalResult = BaseCalculatorEngine.evaluate(valueInCurrentBase, current.base, current.useDegrees),
                isEditingRootIndex = false,
                pendingRootIndex = "",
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

    private fun commitIfEditingRootIndex() {
        if (_uiState.value.isEditingRootIndex) {
            commitPendingRootIndexInternal()
        }
    }

    private fun commitPendingRootIndexInternal() {
        val current = _uiState.value
        val raw = current.pendingRootIndex
        val degree = (raw.toIntOrNull() ?: 3).coerceIn(2, BaseCalculatorEngine.MAX_ROOT_DEGREE)
        val cursor = current.cursorIndex.coerceIn(0, current.expression.length)
        val before = current.expression.substring(0, cursor)
        val after = current.expression.substring(cursor)
        val newBefore = BaseCalculatorEngine.appendNthRoot(before, degree)
        val nextExpr = newBefore + after
        _uiState.update {
            it.copy(
                expression = nextExpr,
                cursorIndex = newBefore.length,
                evalResult = BaseCalculatorEngine.evaluate(nextExpr, it.base, it.useDegrees),
                isEditingRootIndex = false,
                pendingRootIndex = "",
                statusNotice = null
            )
        }
    }

    private fun insertRawAtCursor(text: String) {
        val current = _uiState.value
        val cursor = current.cursorIndex.coerceIn(0, current.expression.length)
        val nextExpr = current.expression.substring(0, cursor) + text + current.expression.substring(cursor)
        updateExpression(nextExpr, newCursorIndex = cursor + text.length)
    }

    private fun applyTransformAtCursor(transform: (String) -> String) {
        val current = _uiState.value
        val cursor = current.cursorIndex.coerceIn(0, current.expression.length)
        val before = current.expression.substring(0, cursor)
        val after = current.expression.substring(cursor)
        val newBefore = transform(before)
        if (newBefore == before) return
        updateExpression(newBefore + after, newCursorIndex = newBefore.length)
    }

    private fun updateExpression(nextExpr: String, newCursorIndex: Int = nextExpr.length) {
        val current = _uiState.value
        _uiState.update {
            it.copy(
                expression = nextExpr,
                cursorIndex = newCursorIndex.coerceIn(0, nextExpr.length),
                evalResult = BaseCalculatorEngine.evaluate(nextExpr, current.base, current.useDegrees),
                statusNotice = null
            )
        }
    }

    private companion object {
        const val MAX_EXPRESSION_LENGTH = 256
        const val MAX_HISTORY_SIZE = 15
    }
}
