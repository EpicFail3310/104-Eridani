package com.example.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.desktop.components.BasePickerDialog
import com.example.desktop.components.CalculatorOperatorBar
import com.example.desktop.components.EridianGlyph
import com.example.desktop.components.RadixKeypad
import com.example.desktop.components.SlidingSegmentedBar
import com.example.desktop.theme.JetBrainsMonoFontFamily
import com.example.desktop.theme.LocalRadixColors
import com.example.desktop.theme.OxaniumFontFamily
import com.example.domain.BaseCalculatorEngine
import com.example.domain.BaseConverter
import com.example.domain.CalcEvalResult
import com.example.domain.CalcHistoryEntry
import com.example.domain.CalcOperator
import com.example.domain.DivisionDisplayMode
import com.example.domain.EditableSegment
import com.example.domain.FxTab

private val CALC_QUICK_BASES = listOf(2, 6, 8, 10, 12, 16, 36)

@Composable
fun DesktopCalculatorWorkspace(
    state: BaseCalculatorUiState,
    isQwertyBase36: Boolean,
    isWide: Boolean,
    onSelectBase: (Int) -> Unit,
    onOpenBasePicker: () -> Unit,
    onDismissBasePicker: () -> Unit,
    onDigitTap: (Char) -> Unit,
    onDecimalPointTap: () -> Unit,
    onOperatorTap: (CalcOperator) -> Unit,
    onSqrtTap: () -> Unit,
    onCubeRootTap: () -> Unit,
    onStartOrCommitNthRoot: () -> Unit,
    onQuickRootDegree: (Int) -> Unit,
    onCancelRootIndex: () -> Unit,
    onSquareTap: () -> Unit,
    onCubeTap: () -> Unit,
    onReciprocalTap: () -> Unit,
    onNegateTap: () -> Unit,
    onFunctionTap: (String) -> Unit,
    onConstantTap: (Char) -> Unit,
    onPostfixTap: (Char) -> Unit,
    onAnsTap: () -> Unit,
    onToggleFx: () -> Unit,
    onSelectFxTab: (FxTab) -> Unit,
    onToggleAngleMode: () -> Unit,
    onParenthesisTap: () -> Unit,
    onEqualsTap: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onPaste: () -> Unit,
    onCopy: () -> Unit,
    onSetCursorIndex: (Int) -> Unit,
    onSelectDivisionMode: (DivisionDisplayMode) -> Unit,
    onSetEridianMode: (Boolean) -> Unit,
    onSetQwertyBase36: (Boolean) -> Unit,
    onToggleHistory: () -> Unit,
    onUseHistoryEntry: (CalcHistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
    headerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val operatorBar: @Composable () -> Unit = {
        CalculatorOperatorBar(
            isFxExpanded = state.isFxExpanded,
            selectedFxTab = state.selectedFxTab,
            useDegrees = state.useDegrees,
            isEditingRootIndex = state.isEditingRootIndex,
            hasAnswer = state.lastAnswer.isNotEmpty(),
            onToggleFx = onToggleFx,
            onSelectFxTab = onSelectFxTab,
            onToggleAngleMode = onToggleAngleMode,
            onOperatorTap = onOperatorTap,
            onSqrtTap = onSqrtTap,
            onCubeRootTap = onCubeRootTap,
            onNthRootTap = onStartOrCommitNthRoot,
            onSquareTap = onSquareTap,
            onCubeTap = onCubeTap,
            onReciprocalTap = onReciprocalTap,
            onNegateTap = onNegateTap,
            onFunctionTap = onFunctionTap,
            onConstantTap = onConstantTap,
            onPostfixTap = onPostfixTap,
            onAnsTap = onAnsTap,
            onDecimalPointTap = onDecimalPointTap,
            onParenthesisTap = onParenthesisTap,
            onEqualsTap = onEqualsTap
        )
    }

    if (isWide) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 1120.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                headerContent()
                CalculatorCardsSection(
                    state = state,
                    onSelectBase = onSelectBase,
                    onOpenBasePicker = onOpenBasePicker,
                    onPaste = onPaste,
                    onCopy = onCopy,
                    onSetCursorIndex = onSetCursorIndex,
                    onSelectDivisionMode = onSelectDivisionMode,
                    onQuickRootDegree = onQuickRootDegree,
                    onCommitRootIndex = onStartOrCommitNthRoot,
                    onCancelRootIndex = onCancelRootIndex,
                    onToggleHistory = onToggleHistory,
                    onUseHistoryEntry = onUseHistoryEntry,
                    onClearHistory = onClearHistory
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
            ) {
                operatorBar()
                RadixKeypad(
                    sourceBase = state.base,
                    onDigitTap = onDigitTap,
                    onBackspace = onBackspace,
                    onClear = onClear,
                    isSourceEridianInput = state.isEridianMode,
                    onSelectSourceEridianInput = onSetEridianMode,
                    isQwertyBase36 = isQwertyBase36,
                    onSetQwertyBase36 = onSetQwertyBase36
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                headerContent()
                CalculatorCardsSection(
                    state = state,
                    showQuickBaseBar = !state.isFxExpanded,
                    onSelectBase = onSelectBase,
                    onOpenBasePicker = onOpenBasePicker,
                    onPaste = onPaste,
                    onCopy = onCopy,
                    onSetCursorIndex = onSetCursorIndex,
                    onSelectDivisionMode = onSelectDivisionMode,
                    onQuickRootDegree = onQuickRootDegree,
                    onCommitRootIndex = onStartOrCommitNthRoot,
                    onCancelRootIndex = onCancelRootIndex,
                    onToggleHistory = onToggleHistory,
                    onUseHistoryEntry = onUseHistoryEntry,
                    onClearHistory = onClearHistory
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                operatorBar()
                RadixKeypad(
                    sourceBase = state.base,
                    onDigitTap = onDigitTap,
                    onBackspace = onBackspace,
                    onClear = onClear,
                    isSourceEridianInput = state.isEridianMode,
                    onSelectSourceEridianInput = onSetEridianMode,
                    isQwertyBase36 = isQwertyBase36,
                    onSetQwertyBase36 = onSetQwertyBase36
                )
            }
        }
    }

    if (state.showBasePicker) {
        BasePickerDialog(
            title = "Select Base (2–36)",
            currentBase = state.base,
            onSelectBase = onSelectBase,
            onDismiss = onDismissBasePicker
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalculatorCardsSection(
    state: BaseCalculatorUiState,
    showQuickBaseBar: Boolean = true,
    onSelectBase: (Int) -> Unit,
    onOpenBasePicker: () -> Unit,
    onPaste: () -> Unit,
    onCopy: () -> Unit,
    onSetCursorIndex: (Int) -> Unit,
    onSelectDivisionMode: (DivisionDisplayMode) -> Unit,
    onQuickRootDegree: (Int) -> Unit,
    onCommitRootIndex: () -> Unit,
    onCancelRootIndex: () -> Unit,
    onToggleHistory: () -> Unit,
    onUseHistoryEntry: (CalcHistoryEntry) -> Unit,
    onClearHistory: () -> Unit
) {
    val extendedColors = LocalRadixColors.current

    Column {
        // Blended full-width standard base quick selector with sliding elastic pill
        AnimatedVisibility(
            visible = showQuickBaseBar,
            enter = expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
            ) + fadeIn(tween(durationMillis = 180, easing = FastOutSlowInEasing)),
            exit = shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(durationMillis = 140, easing = FastOutSlowInEasing))
        ) {
            SlidingSegmentedBar(
                itemCount = CALC_QUICK_BASES.size,
                selectedIndex = CALC_QUICK_BASES.indexOf(state.base),
                onSelect = { idx -> onSelectBase(CALC_QUICK_BASES[idx]) },
                height = 38.dp,
                cornerRadius = 11.dp,
                innerPadding = 3.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                trackBorder = null,
                indicatorColor = MaterialTheme.colorScheme.primary,
                indicatorElevation = 1.5.dp,
                dividerColor = extendedColors.cardBorder.copy(alpha = 0.45f),
                modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
            ) { idx, isSelected, contentColor ->
                Text(
                    text = BaseConverter.baseShortTag(CALC_QUICK_BASES[idx]),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    color = contentColor
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onOpenBasePicker,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Base:",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            )
                            Text(
                                text = "${state.base}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = BaseConverter.baseName(state.base),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = "Choose base",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleHistory) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = "Calculation history",
                                modifier = Modifier.size(19.dp),
                                tint = if (state.showHistory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onPaste) {
                            Icon(
                                Icons.Rounded.ContentPaste,
                                contentDescription = "Paste expression",
                                modifier = Modifier.size(19.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onCopy, enabled = state.copyableResultText.isNotEmpty()) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "Copy result",
                                modifier = Modifier.size(19.dp),
                                tint = if (state.copyableResultText.isNotEmpty()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(state.expression.length) {
                            detectTapGestures { onSetCursorIndex(state.expression.length) }
                        }
                ) {
                    if (state.expression.isEmpty() && !state.isEditingRootIndex) {
                        if (state.isEridianActive) {
                            EridianGlyph('0', extendedColors.morphGrey.copy(alpha = 0.45f), 28.sp)
                        } else {
                            Text(
                                text = "0",
                                fontFamily = OxaniumFontFamily,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = extendedColors.morphGrey.copy(alpha = 0.45f)
                            )
                        }
                    } else {
                        val exprFontSize = when {
                            state.expression.length <= 14 -> 26.sp
                            state.expression.length <= 26 -> 21.sp
                            else -> 17.sp
                        }
                        val caretColor = MaterialTheme.colorScheme.primary
                        val activeCursor = if (state.isEditingRootIndex) -1 else state.cursorIndex
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(1.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            EditableMathDisplay(
                                expression = state.expression,
                                sourceOffset = 0,
                                base = state.base,
                                fontSize = exprFontSize,
                                color = MaterialTheme.colorScheme.onSurface,
                                caretColor = caretColor,
                                cursorIndex = activeCursor,
                                isEridian = state.isEridianActive,
                                renderFractions = state.divisionMode == DivisionDisplayMode.FRACTION,
                                onCursorChange = onSetCursorIndex,
                                depth = 0
                            )
                            if (state.isEditingRootIndex) {
                                LiveRootIndexSlot(
                                    pendingIndex = state.pendingRootIndex,
                                    fontSize = exprFontSize,
                                    accentColor = caretColor
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = state.isEditingRootIndex) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Custom root",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            listOf(3, 4, 5).forEach { deg ->
                                Surface(
                                    onClick = { onQuickRootDegree(deg) },
                                    shape = RoundedCornerShape(7.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "${BaseCalculatorEngine.toSuperscriptDigits(deg)}√",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = onCommitRootIndex,
                                shape = RoundedCornerShape(7.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "OK",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(onClick = onCancelRootIndex, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }

                HorizontalDivider(color = extendedColors.cardBorder.copy(alpha = 0.7f))

                DivisionModeToggleBar(
                    selectedMode = state.divisionMode,
                    radixLabel = BaseCalculatorEngine.radixModeLabel(state.base),
                    onSelectMode = onSelectDivisionMode
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    when (val res = state.evalResult) {
                        CalcEvalResult.Empty -> {
                            Text(
                                text = "Digits: ${BaseConverter.validDigitsHint(state.base)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        is CalcEvalResult.Error -> {
                            Text(
                                text = res.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        is CalcEvalResult.Success -> {
                            when {
                                res.isIrrational -> {
                                    ResultValueText(res.formattedRadix, state.isEridianActive, isApprox = true)
                                }
                                state.divisionMode == DivisionDisplayMode.FRACTION -> {
                                    if (!res.rational.isInteger && res.formattedFraction != null) {
                                        val parts = res.formattedFraction.split('/')
                                        val numText = parts.getOrElse(0) { "" }.replace('-', '−')
                                        val denText = parts.getOrElse(1) { "" }
                                        val fracFontSize = when {
                                            maxOf(numText.length, denText.length) <= 4 -> 24.sp
                                            maxOf(numText.length, denText.length) <= 8 -> 19.sp
                                            else -> 15.sp
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "=",
                                                fontFamily = OxaniumFontFamily,
                                                fontSize = 28.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.align(Alignment.CenterVertically)
                                            )
                                            DisplayStackedFraction(
                                                numerator = numText,
                                                denominator = denText,
                                                fontSize = fracFontSize,
                                                color = MaterialTheme.colorScheme.primary,
                                                isEridian = state.isEridianActive,
                                                modifier = Modifier.align(Alignment.CenterVertically)
                                            )
                                            res.formattedMixedFraction?.let { mixed ->
                                                val spaceIdx = mixed.indexOf(' ')
                                                val slashIdx = mixed.indexOf('/')
                                                if (spaceIdx > 0 && slashIdx > spaceIdx) {
                                                    val whole = mixed.substring(0, spaceIdx).replace('-', '−')
                                                    val mNum = mixed.substring(spaceIdx + 1, slashIdx)
                                                    val mDen = mixed.substring(slashIdx + 1)
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                        modifier = Modifier
                                                            .align(Alignment.CenterVertically)
                                                            .padding(start = 4.dp)
                                                    ) {
                                                        Text("(", fontFamily = OxaniumFontFamily, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        if (state.isEridianActive) {
                                                            EridianExpressionText(whole, 16.sp, MaterialTheme.colorScheme.onSurfaceVariant, false)
                                                        } else {
                                                            Text(whole, fontFamily = OxaniumFontFamily, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                        DisplayStackedFraction(mNum, mDen, 12.sp, MaterialTheme.colorScheme.onSurfaceVariant, state.isEridianActive)
                                                        Text(")", fontFamily = OxaniumFontFamily, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        ResultValueText(res.formattedQuotient, state.isEridianActive)
                                    }
                                }
                                state.divisionMode == DivisionDisplayMode.RADIX -> {
                                    val mainText = if (res.rational.isInteger) res.formattedQuotient else res.formattedRadix
                                    ResultValueText(mainText, state.isEridianActive)
                                }
                                else -> {
                                    ResultValueText(res.formattedQuotient, state.isEridianActive)
                                    if (res.hasRemainder && res.formattedRemainder != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text("Remainder:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (state.isEridianActive) {
                                                EridianExpressionText(res.formattedRemainder, 15.sp, MaterialTheme.colorScheme.onSurface, false)
                                            } else {
                                                Text(res.formattedRemainder.replace('-', '−'), fontFamily = OxaniumFontFamily, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                            }
                                            res.formattedDivisor?.let { divText ->
                                                Text("(of $divText)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }

                            val showHumanBase6 = state.isEridianActive
                            val showDecEquiv = state.base != 10
                            if (showHumanBase6 || showDecEquiv) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (showHumanBase6) {
                                        val humanText = when {
                                            res.isIrrational -> "≈ ${res.formattedRadix}"
                                            res.rational.isInteger -> res.formattedQuotient
                                            state.divisionMode == DivisionDisplayMode.FRACTION -> res.formattedFraction ?: res.formattedQuotient
                                            state.divisionMode == DivisionDisplayMode.REMAINDER -> res.formattedQuotient
                                            else -> res.formattedRadix
                                        }
                                        ResultMetaChip("Base 6", humanText.replace('-', '−'))
                                    }
                                    if (showDecEquiv) {
                                        val decDisplay = if (res.isIrrational) "≈ ${res.decimalText}" else res.decimalText
                                        ResultMetaChip("Dec", decDisplay.replace('-', '−'))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = state.showHistory) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extendedColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        if (state.history.isNotEmpty()) {
                            TextButton(onClick = onClearHistory) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Clear", modifier = Modifier.padding(start = 4.dp))
                            }
                        }
                    }
                    if (state.history.isEmpty()) {
                        Text("Press = to save calculations", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        state.history.forEach { entry ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUseHistoryEntry(entry) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${BaseCalculatorEngine.formatDisplayExpression(entry.expression)}  (Base ${entry.base})",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (entry.result.startsWith("≈")) entry.result.replace('-', '−') else "= ${entry.result.replace('-', '−')}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeamlessRadicalBox(
    strokeColor: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val hookWidth = (fontSize.value * 0.56f).coerceAtLeast(10f).dp
    val strokeWidthDp = (fontSize.value * 0.085f).coerceIn(1.4f, 2.4f).dp

    Box(
        modifier = modifier
            .drawBehind {
                val strokePx = strokeWidthDp.toPx()
                val hookW = hookWidth.toPx()
                val h = size.height
                val w = size.width
                val topY = strokePx * 0.55f
                val path = Path().apply {
                    moveTo(0f, h * 0.60f)
                    lineTo(hookW * 0.24f, h * 0.50f)
                    lineTo(hookW * 0.56f, h - strokePx * 0.6f)
                    lineTo(hookW, topY)
                    lineTo(w, topY)
                }
                drawPath(
                    path = path,
                    color = strokeColor,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            .padding(
                start = hookWidth + 2.dp,
                top = strokeWidthDp + 2.dp,
                end = 3.dp,
                bottom = 1.dp
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        content()
    }
}

@Composable
private fun LiveRootIndexSlot(pendingIndex: String, fontSize: TextUnit, accentColor: Color) {
    val indexSize = (fontSize.value * 0.56f).coerceAtLeast(10f).sp
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(end = 1.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(accentColor.copy(alpha = 0.16f))
                .border(1.dp, accentColor, RoundedCornerShape(4.dp))
                .padding(horizontal = 3.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(pendingIndex.ifEmpty { "n" }, fontFamily = OxaniumFontFamily, fontSize = indexSize, fontWeight = FontWeight.Bold, color = accentColor)
        }
        SeamlessRadicalBox(
            strokeColor = accentColor,
            fontSize = fontSize,
            modifier = Modifier.padding(top = (fontSize.value * 0.18f).dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = (fontSize.value * 0.55f).dp, height = (fontSize.value * 0.85f).dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun ExpressionCaret(heightDp: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(2.dp)
            .height(heightDp.coerceIn(12f, 30f).dp)
            .clip(RoundedCornerShape(1.dp))
            .background(color)
    )
}

@Composable
private fun ResultValueText(value: String, isEridian: Boolean, isApprox: Boolean = false) {
    val prefix = if (isApprox) "≈" else "="
    val resultFontSize = when {
        value.length <= 12 -> 30.sp
        value.length <= 20 -> 23.sp
        else -> 17.sp
    }
    if (isEridian) {
        EridianExpressionText("$prefix $value", resultFontSize, MaterialTheme.colorScheme.primary)
    } else {
        Text(
            text = "$prefix ${value.replace('-', '−')}",
            fontFamily = OxaniumFontFamily,
            fontSize = resultFontSize,
            lineHeight = resultFontSize * 1.15f,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun DivisionModeToggleBar(
    selectedMode: DivisionDisplayMode,
    radixLabel: String,
    onSelectMode: (DivisionDisplayMode) -> Unit
) {
    val extendedColors = LocalRadixColors.current
    val options = listOf(
        DivisionDisplayMode.FRACTION to "Fraction",
        DivisionDisplayMode.RADIX to radixLabel,
        DivisionDisplayMode.REMAINDER to "Remainder"
    )
    SlidingSegmentedBar(
        itemCount = options.size,
        selectedIndex = options.indexOfFirst { it.first == selectedMode }.coerceAtLeast(0),
        onSelect = { idx -> onSelectMode(options[idx].first) },
        height = 34.dp,
        cornerRadius = 10.dp,
        innerPadding = 2.dp,
        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        indicatorElevation = 1.dp,
        dividerColor = extendedColors.cardBorder.copy(alpha = 0.45f),
        selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) { idx, isSelected, contentColor ->
        Text(
            text = options[idx].second,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = contentColor
        )
    }
}

private data class RawGlyphToken(
    val display: String,
    val startIndex: Int,
    val endIndex: Int
)

private val KNOWN_FUNC_TOKENS = listOf("log2(", "floor(", "ceil(", "sin(", "cos(", "tan(", "abs(", "log(", "ln(", "~(")

private fun splitRawForEditing(raw: String, sourceOffset: Int): List<RawGlyphToken> {
    val tokens = mutableListOf<RawGlyphToken>()
    var i = 0
    while (i < raw.length) {
        val fn = KNOWN_FUNC_TOKENS.firstOrNull { raw.startsWith(it, startIndex = i) }
        if (fn != null) {
            tokens += RawGlyphToken(fn, sourceOffset + i, sourceOffset + i + fn.length)
            i += fn.length
            continue
        }
        val ch = raw[i]
        val op = CalcOperator.fromChar(ch)
        val display = when {
            ch == '-' && (i == 0 || CalcOperator.isOperatorChar(raw[i - 1]) || raw[i - 1] == '(') -> "−"
            op != null -> " ${op.displaySymbol} "
            else -> ch.toString()
        }
        tokens += RawGlyphToken(display, sourceOffset + i, sourceOffset + i + 1)
        i++
    }
    return tokens
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditableMathDisplay(
    expression: String,
    sourceOffset: Int,
    base: Int,
    fontSize: TextUnit,
    color: Color,
    caretColor: Color,
    cursorIndex: Int,
    isEridian: Boolean,
    renderFractions: Boolean,
    onCursorChange: (Int) -> Unit,
    depth: Int = 0
) {
    if (expression.isEmpty()) {
        if (cursorIndex == sourceOffset) ExpressionCaret(fontSize.value * 0.95f, caretColor)
        return
    }
    val segments = if (depth > 3) {
        listOf(EditableSegment.Text(BaseCalculatorEngine.formatDisplayExpression(expression), expression, 0, expression.length))
    } else {
        BaseCalculatorEngine.parseEditableSegments(expression, base)
    }

    val fracSize = (fontSize.value * 0.72f).coerceAtLeast(11f).sp
    val expSize = (fontSize.value * 0.62f).coerceAtLeast(10f).sp
    val rootIndexSize = (fontSize.value * 0.56f).coerceAtLeast(10f).sp
    val caretHeight = fontSize.value * 0.95f

    val renderSegment: @Composable (EditableSegment, Boolean) -> Unit = { seg, isLast ->
        when (seg) {
            is EditableSegment.Text -> {
                val tokens = remember(seg.raw, seg.startIndex, sourceOffset) {
                    splitRawForEditing(seg.raw, sourceOffset + seg.startIndex)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    tokens.forEach { tok ->
                        var widthPx by remember(tok.startIndex, tok.endIndex, tok.display) {
                            mutableIntStateOf(0)
                        }
                        if (cursorIndex == tok.startIndex) ExpressionCaret(caretHeight, caretColor)
                        Box(
                            modifier = Modifier
                                .onSizeChanged { widthPx = it.width }
                                .pointerInput(tok.startIndex, tok.endIndex) {
                                    detectTapGestures { offset ->
                                        onCursorChange(if (widthPx > 0 && offset.x < widthPx / 2f) tok.startIndex else tok.endIndex)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isEridian && tok.display.length == 1 && tok.display[0] in '0'..'5') {
                                EridianGlyph(tok.display[0], color, fontSize)
                            } else {
                                Text(tok.display, fontFamily = OxaniumFontFamily, fontSize = fontSize, lineHeight = fontSize * 1.15f, fontWeight = FontWeight.SemiBold, color = color)
                            }
                        }
                    }
                    if (isLast && cursorIndex == sourceOffset + seg.endIndex) ExpressionCaret(caretHeight, caretColor)
                }
            }
            is EditableSegment.Fraction -> {
                val absStart = sourceOffset + seg.startIndex
                val absEnd = sourceOffset + seg.endIndex
                if (renderFractions) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (cursorIndex == absStart) ExpressionCaret(caretHeight, caretColor)
                        Column(
                            modifier = Modifier.padding(horizontal = 2.dp).width(IntrinsicSize.Max),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Box(
                                modifier = Modifier.widthIn(min = 18.dp).padding(horizontal = 3.dp)
                                    .pointerInput(seg.numEnd, sourceOffset) { detectTapGestures { onCursorChange(sourceOffset + seg.numEnd) } },
                                contentAlignment = Alignment.Center
                            ) {
                                EditableMathDisplay(seg.numerator, sourceOffset + seg.numStart, base, fracSize, color, caretColor, cursorIndex, isEridian, true, onCursorChange, depth + 1)
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(1.8.dp).background(color))
                            Box(
                                modifier = Modifier.widthIn(min = 18.dp).padding(horizontal = 3.dp)
                                    .pointerInput(seg.denEnd, sourceOffset) { detectTapGestures { onCursorChange(sourceOffset + seg.denEnd) } },
                                contentAlignment = Alignment.Center
                            ) {
                                if (seg.denominator.isEmpty()) {
                                    Box(Modifier.height((fracSize.value * 1.05f).dp), contentAlignment = Alignment.Center) {
                                        if (cursorIndex == sourceOffset + seg.denStart) ExpressionCaret(fracSize.value * 0.95f, caretColor)
                                    }
                                } else {
                                    EditableMathDisplay(seg.denominator, sourceOffset + seg.denStart, base, fracSize, color, caretColor, cursorIndex, isEridian, true, onCursorChange, depth + 1)
                                }
                            }
                        }
                        if (isLast && cursorIndex == absEnd && absEnd != sourceOffset + seg.denEnd) ExpressionCaret(caretHeight, caretColor)
                    }
                } else {
                    val slashAbs = sourceOffset + seg.slashIndex
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EditableMathDisplay(seg.numerator, sourceOffset + seg.numStart, base, fontSize, color, caretColor, cursorIndex, isEridian, false, onCursorChange, depth + 1)
                        Text(
                            " / ", fontFamily = OxaniumFontFamily, fontSize = fontSize, fontWeight = FontWeight.SemiBold, color = color,
                            modifier = Modifier.pointerInput(slashAbs) { detectTapGestures { onCursorChange(slashAbs + 1) } }
                        )
                        EditableMathDisplay(seg.denominator, sourceOffset + seg.denStart, base, fontSize, color, caretColor, cursorIndex, isEridian, false, onCursorChange, depth + 1)
                    }
                }
            }
            is EditableSegment.Power -> {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier.padding(top = (fontSize.value * 0.24f).dp)
                            .pointerInput(seg.baseEnd, sourceOffset) { detectTapGestures { onCursorChange(sourceOffset + seg.baseEnd) } }
                    ) {
                        EditableMathDisplay(seg.base, sourceOffset + seg.baseStart, base, fontSize, color, caretColor, cursorIndex, isEridian, renderFractions, onCursorChange, depth + 1)
                    }
                    if (seg.exponent.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .padding(start = 1.dp)
                                .size(width = (expSize.value * 0.85f).dp, height = (expSize.value * 1.1f).dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(caretColor.copy(alpha = 0.2f))
                                .border(1.dp, caretColor, RoundedCornerShape(3.dp))
                                .pointerInput(seg.expStart, sourceOffset) { detectTapGestures { onCursorChange(sourceOffset + seg.expStart) } },
                            contentAlignment = Alignment.Center
                        ) {
                            if (cursorIndex == sourceOffset + seg.expStart) ExpressionCaret(expSize.value * 0.85f, caretColor)
                        }
                    } else {
                        Box(
                            modifier = Modifier.padding(start = 1.dp)
                                .pointerInput(seg.expEnd, sourceOffset) { detectTapGestures { onCursorChange(sourceOffset + seg.expEnd) } }
                        ) {
                            EditableMathDisplay(seg.exponent, sourceOffset + seg.expStart, base, expSize, color, caretColor, cursorIndex, isEridian, renderFractions, onCursorChange, depth + 1)
                        }
                    }
                }
            }
            is EditableSegment.Root -> {
                val absStart = sourceOffset + seg.startIndex
                val prefixEndAbs = sourceOffset + seg.prefixEnd
                Row(verticalAlignment = Alignment.Top) {
                    if (cursorIndex == absStart) ExpressionCaret(caretHeight, caretColor, Modifier.padding(top = 4.dp))
                    if (!seg.index.isNullOrEmpty()) {
                        Box(modifier = Modifier.padding(end = 0.5.dp).pointerInput(absStart) { detectTapGestures { onCursorChange(absStart) } }) {
                            Text(seg.index, fontFamily = OxaniumFontFamily, fontSize = rootIndexSize, lineHeight = rootIndexSize, fontWeight = FontWeight.Bold, color = color)
                        }
                    }
                    SeamlessRadicalBox(
                        strokeColor = color,
                        fontSize = fontSize,
                        modifier = Modifier
                            .padding(top = if (!seg.index.isNullOrEmpty()) (fontSize.value * 0.14f).dp else 0.dp)
                            .pointerInput(seg.radicandEnd, sourceOffset) { detectTapGestures { onCursorChange(sourceOffset + seg.radicandEnd) } }
                    ) {
                        if (seg.radicand.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(width = (fontSize.value * 0.55f).dp, height = (fontSize.value * 0.8f).dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(caretColor.copy(alpha = 0.16f))
                                    .border(1.dp, caretColor.copy(alpha = 0.7f), RoundedCornerShape(3.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (cursorIndex == prefixEndAbs) ExpressionCaret(fontSize.value * 0.65f, caretColor)
                            }
                        } else {
                            EditableMathDisplay(seg.radicand, sourceOffset + seg.radicandStart, base, fontSize, color, caretColor, cursorIndex, isEridian, renderFractions, onCursorChange, depth + 1)
                        }
                    }
                }
            }
        }
    }

    if (depth == 0) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(1.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            segments.forEachIndexed { idx, seg ->
                Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                    renderSegment(seg, idx == segments.lastIndex)
                }
            }
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
            segments.forEachIndexed { idx, seg ->
                renderSegment(seg, idx == segments.lastIndex)
            }
        }
    }
}

@Composable
private fun DisplayStackedFraction(
    numerator: String,
    denominator: String,
    fontSize: TextUnit,
    color: Color,
    isEridian: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.width(IntrinsicSize.Max),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Box(modifier = Modifier.widthIn(min = 18.dp).padding(horizontal = 3.dp), contentAlignment = Alignment.Center) {
            if (isEridian) EridianExpressionText(numerator, fontSize, color, false)
            else Text(numerator, fontFamily = OxaniumFontFamily, fontSize = fontSize, lineHeight = fontSize * 1.1f, fontWeight = FontWeight.SemiBold, color = color)
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.8.dp).background(color))
        Box(modifier = Modifier.widthIn(min = 18.dp).padding(horizontal = 3.dp), contentAlignment = Alignment.Center) {
            if (isEridian) EridianExpressionText(denominator, fontSize, color, false)
            else Text(denominator, fontFamily = OxaniumFontFamily, fontSize = fontSize, lineHeight = fontSize * 1.1f, fontWeight = FontWeight.SemiBold, color = color)
        }
    }
}

@Composable
private fun ResultMetaChip(label: String, value: String, modifier: Modifier = Modifier) {
    val extendedColors = LocalRadixColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EridianExpressionText(expression: String, fontSize: TextUnit, color: Color, formatOperators: Boolean = true) {
    val formatted = if (formatOperators) BaseCalculatorEngine.formatDisplayExpression(expression) else expression.replace('-', '−')
    FlowRow(horizontalArrangement = Arrangement.spacedBy(1.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        formatted.forEach { ch ->
            if (ch in '0'..'5') {
                EridianGlyph(ch, color, fontSize)
            } else {
                Text(ch.toString(), fontFamily = OxaniumFontFamily, fontSize = fontSize, lineHeight = fontSize * 1.15f, fontWeight = FontWeight.SemiBold, color = color)
            }
        }
    }
}
