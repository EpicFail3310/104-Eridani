package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.BaseCalculatorEngine
import com.example.domain.BaseConverter
import com.example.domain.CalcEvalResult
import com.example.domain.CalcHistoryEntry
import com.example.domain.CalcOperator
import com.example.domain.DivisionDisplayMode
import com.example.domain.ExprSegment
import com.example.ui.components.BasePickerSheet
import com.example.ui.components.CalculatorOperatorBar
import com.example.ui.components.EridianGlyph
import com.example.ui.components.RadixKeypad
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalRadixColors
import com.example.ui.theme.OxaniumFontFamily

@Composable
fun BaseCalculatorWorkspace(
    state: BaseCalculatorUiState,
    isQwertyBase36: Boolean,
    isWide: Boolean,
    onSelectBase: (Int) -> Unit,
    onOpenBasePicker: () -> Unit,
    onDismissBasePicker: () -> Unit,
    onDigitTap: (Char) -> Unit,
    onDecimalPointTap: () -> Unit,
    onOperatorTap: (CalcOperator) -> Unit,
    onParenthesisTap: () -> Unit,
    onEqualsTap: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onPaste: () -> Unit,
    onCopy: () -> Unit,
    onSelectDivisionMode: (DivisionDisplayMode) -> Unit,
    onToggleEridianMode: () -> Unit,
    onSetEridianMode: (Boolean) -> Unit,
    onSetQwertyBase36: (Boolean) -> Unit,
    onToggleHistory: () -> Unit,
    onUseHistoryEntry: (CalcHistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
    headerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isWide) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 1080.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                headerContent()
                CalculatorCardsSection(
                    state = state,
                    onSelectBase = onSelectBase,
                    onOpenBasePicker = onOpenBasePicker,
                    onPaste = onPaste,
                    onCopy = onCopy,
                    onSelectDivisionMode = onSelectDivisionMode,
                    onToggleEridianMode = onToggleEridianMode,
                    onToggleHistory = onToggleHistory,
                    onUseHistoryEntry = onUseHistoryEntry,
                    onClearHistory = onClearHistory
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
            ) {
                CalculatorOperatorBar(
                    onOperatorTap = onOperatorTap,
                    onDecimalPointTap = onDecimalPointTap,
                    onParenthesisTap = onParenthesisTap,
                    onEqualsTap = onEqualsTap
                )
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
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                headerContent()
                CalculatorCardsSection(
                    state = state,
                    onSelectBase = onSelectBase,
                    onOpenBasePicker = onOpenBasePicker,
                    onPaste = onPaste,
                    onCopy = onCopy,
                    onSelectDivisionMode = onSelectDivisionMode,
                    onToggleEridianMode = onToggleEridianMode,
                    onToggleHistory = onToggleHistory,
                    onUseHistoryEntry = onUseHistoryEntry,
                    onClearHistory = onClearHistory
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CalculatorOperatorBar(
                    onOperatorTap = onOperatorTap,
                    onDecimalPointTap = onDecimalPointTap,
                    onParenthesisTap = onParenthesisTap,
                    onEqualsTap = onEqualsTap
                )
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
        BasePickerSheet(
            title = stringResource(R.string.choose_base_title),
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
    onSelectBase: (Int) -> Unit,
    onOpenBasePicker: () -> Unit,
    onPaste: () -> Unit,
    onCopy: () -> Unit,
    onSelectDivisionMode: (DivisionDisplayMode) -> Unit,
    onToggleEridianMode: () -> Unit,
    onToggleHistory: () -> Unit,
    onUseHistoryEntry: (CalcHistoryEntry) -> Unit,
    onClearHistory: () -> Unit
) {
    val extendedColors = LocalRadixColors.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Quick base selector strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onOpenBasePicker,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("calc_base_selector")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = stringResource(R.string.calc_base_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = state.base.toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = stringResource(R.string.choose_base_title),
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(2, 6, 8, 10, 12, 16, 36).forEach { quickBase ->
                    val selected = state.base == quickBase
                    Surface(
                        onClick = { onSelectBase(quickBase) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else extendedColors.cardBorder
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calc_quick_base_$quickBase")
                    ) {
                        Text(
                            text = BaseConverter.baseShortTag(quickBase),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Expression + Live Result Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Base ${state.base} • ${BaseConverter.baseName(state.base)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleHistory,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("calc_history_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = stringResource(R.string.calc_history_title),
                                tint = if (state.showHistory) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(
                            onClick = onPaste,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("calc_paste_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = stringResource(R.string.paste_input),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onCopy,
                            enabled = state.copyableResultText.isNotEmpty(),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("calc_copy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.copy_result),
                                tint = if (state.copyableResultText.isNotEmpty()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                }
                            )
                        }
                    }
                }

                // Expression display
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_expression_display")
                ) {
                    if (state.expression.isEmpty()) {
                        if (state.isEridianActive) {
                            EridianGlyph(
                                digit = '0',
                                color = extendedColors.morphGrey.copy(alpha = 0.45f),
                                fontSize = 30.sp
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.calc_expression_placeholder),
                                fontFamily = OxaniumFontFamily,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = extendedColors.morphGrey.copy(alpha = 0.45f)
                            )
                        }
                    } else {
                        val exprFontSize = when {
                            state.expression.length <= 12 -> 28.sp
                            state.expression.length <= 24 -> 22.sp
                            else -> 18.sp
                        }
                        when {
                            state.divisionMode == DivisionDisplayMode.FRACTION && state.expression.contains('/') -> {
                                StackedExpressionDisplay(
                                    expression = state.expression,
                                    base = state.base,
                                    fontSize = exprFontSize,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    isEridian = state.isEridianActive
                                )
                            }
                            state.isEridianActive -> {
                                EridianExpressionText(
                                    expression = state.expression,
                                    fontSize = exprFontSize,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            else -> {
                                Text(
                                    text = BaseCalculatorEngine.formatDisplayExpression(state.expression),
                                    fontFamily = OxaniumFontFamily,
                                    fontSize = exprFontSize,
                                    lineHeight = exprFontSize * 1.25f,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = extendedColors.cardBorder.copy(alpha = 0.7f))

                // 3-way division display mode toggle: Fraction | Decimal (or Senary/Binary/etc.) | Remainder
                DivisionModeToggleBar(
                    selectedMode = state.divisionMode,
                    radixLabel = BaseCalculatorEngine.radixModeLabel(state.base),
                    onSelectMode = onSelectDivisionMode
                )

                // Live result display
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_result_display"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (val res = state.evalResult) {
                        CalcEvalResult.Empty -> {
                            Text(
                                text = stringResource(R.string.digit_range_hint, BaseConverter.validDigitsHint(state.base)),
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
                            when (state.divisionMode) {
                                DivisionDisplayMode.FRACTION -> {
                                    if (!res.rational.isInteger && res.formattedFraction != null) {
                                        val parts = res.formattedFraction.split('/')
                                        val numText = parts.getOrElse(0) { "" }.replace('-', '−')
                                        val denText = parts.getOrElse(1) { "" }
                                        val fracFontSize = when {
                                            maxOf(numText.length, denText.length) <= 4 -> 26.sp
                                            maxOf(numText.length, denText.length) <= 8 -> 20.sp
                                            else -> 16.sp
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "=",
                                                fontFamily = OxaniumFontFamily,
                                                fontSize = 30.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.align(Alignment.CenterVertically)
                                            )
                                            StackedFraction(
                                                numerator = numText,
                                                denominator = denText,
                                                fontSize = fracFontSize,
                                                color = MaterialTheme.colorScheme.primary,
                                                isEridian = state.isEridianActive,
                                                modifier = Modifier
                                                    .align(Alignment.CenterVertically)
                                                    .testTag("calc_stacked_fraction_result")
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
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier
                                                            .align(Alignment.CenterVertically)
                                                            .padding(start = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = "(",
                                                            fontFamily = OxaniumFontFamily,
                                                            fontSize = 18.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        if (state.isEridianActive) {
                                                            EridianExpressionText(
                                                                expression = whole,
                                                                fontSize = 18.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                formatOperators = false
                                                            )
                                                        } else {
                                                            Text(
                                                                text = whole,
                                                                fontFamily = OxaniumFontFamily,
                                                                fontSize = 18.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                        StackedFraction(
                                                            numerator = mNum,
                                                            denominator = mDen,
                                                            fontSize = 13.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            isEridian = state.isEridianActive
                                                        )
                                                        Text(
                                                            text = ")",
                                                            fontFamily = OxaniumFontFamily,
                                                            fontSize = 18.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        ResultValueText(
                                            value = res.formattedQuotient,
                                            isEridian = state.isEridianActive
                                        )
                                    }
                                }

                                DivisionDisplayMode.RADIX -> {
                                    val mainText = if (res.rational.isInteger) {
                                        res.formattedQuotient
                                    } else {
                                        res.formattedRadix
                                    }
                                    ResultValueText(
                                        value = mainText,
                                        isEridian = state.isEridianActive
                                    )
                                }

                                DivisionDisplayMode.REMAINDER -> {
                                    ResultValueText(
                                        value = res.formattedQuotient,
                                        isEridian = state.isEridianActive
                                    )
                                    if (res.hasRemainder && res.formattedRemainder != null) {
                                        // Calm, understated remainder placed directly under the result in matching surface colors
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 2.dp)
                                                .testTag("calc_remainder_line"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Remainder:",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (state.isEridianActive) {
                                                EridianExpressionText(
                                                    expression = res.formattedRemainder,
                                                    fontSize = 16.sp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    formatOperators = false
                                                )
                                            } else {
                                                Text(
                                                    text = res.formattedRemainder.replace('-', '−'),
                                                    fontFamily = OxaniumFontFamily,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            res.formattedDivisor?.let { divText ->
                                                Text(
                                                    text = "(${stringResource(R.string.calc_remainder_of, divText)})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Subtle equivalent info row (Base 6 human digits / Decimal equivalent)
                            val showHumanBase6 = state.isEridianActive
                            val showDecEquiv = state.base != 10
                            if (showHumanBase6 || showDecEquiv) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (showHumanBase6) {
                                        val humanText = when {
                                            res.rational.isInteger -> res.formattedQuotient
                                            state.divisionMode == DivisionDisplayMode.FRACTION ->
                                                res.formattedFraction ?: res.formattedQuotient
                                            state.divisionMode == DivisionDisplayMode.REMAINDER ->
                                                res.formattedQuotient
                                            else -> res.formattedRadix
                                        }
                                        ResultMetaChip(
                                            label = "Base 6",
                                            value = humanText.replace('-', '−')
                                        )
                                    }
                                    if (showDecEquiv) {
                                        ResultMetaChip(
                                            label = "Dec",
                                            value = res.decimalText.replace('-', '−')
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Eridian toggle for Base 6
        AnimatedVisibility(visible = state.base == 6) {
            Surface(
                onClick = onToggleEridianMode,
                shape = RoundedCornerShape(12.dp),
                color = if (state.isEridianMode) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                border = BorderStroke(
                    1.dp,
                    if (state.isEridianMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else extendedColors.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("calc_eridian_toggle")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.eridian_mode_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ('0'..'5').forEach { eridianDigit ->
                                EridianGlyph(
                                    digit = eridianDigit,
                                    color = if (state.isEridianMode) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                    Switch(
                        checked = state.isEridianMode,
                        onCheckedChange = { onToggleEridianMode() }
                    )
                }
            }
        }

        // Collapsible History Card
        AnimatedVisibility(visible = state.showHistory) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extendedColors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calc_history_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.calc_history_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (state.history.isNotEmpty()) {
                            TextButton(onClick = onClearHistory) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.calc_clear_history),
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
                    }
                    if (state.history.isEmpty()) {
                        Text(
                            text = stringResource(R.string.calc_history_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                        text = "= ${entry.result.replace('-', '−')}",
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
private fun ResultValueText(
    value: String,
    isEridian: Boolean
) {
    val resultFontSize = when {
        value.length <= 10 -> 32.sp
        value.length <= 18 -> 24.sp
        else -> 18.sp
    }
    if (isEridian) {
        EridianExpressionText(
            expression = "= $value",
            fontSize = resultFontSize,
            color = MaterialTheme.colorScheme.primary
        )
    } else {
        Text(
            text = "= ${value.replace('-', '−')}",
            fontFamily = OxaniumFontFamily,
            fontSize = resultFontSize,
            lineHeight = resultFontSize * 1.2f,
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
        DivisionDisplayMode.FRACTION to stringResource(R.string.calc_division_mode_fraction),
        DivisionDisplayMode.RADIX to radixLabel,
        DivisionDisplayMode.REMAINDER to stringResource(R.string.calc_division_mode_remainder)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (mode, label) ->
            val selected = mode == selectedMode
            Surface(
                onClick = { onSelectMode(mode) },
                shape = RoundedCornerShape(10.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else extendedColors.cardBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("calc_div_mode_${mode.name.lowercase()}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StackedExpressionDisplay(
    expression: String,
    base: Int,
    fontSize: TextUnit,
    color: Color,
    isEridian: Boolean
) {
    val segments = BaseCalculatorEngine.parseDisplaySegments(expression, base)
    val fracSize = (fontSize.value * 0.72f).coerceAtLeast(13f).sp

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        segments.forEach { seg ->
            when (seg) {
                is ExprSegment.Text -> {
                    Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                        if (isEridian) {
                            EridianExpressionText(
                                expression = seg.text,
                                fontSize = fontSize,
                                color = color,
                                formatOperators = false
                            )
                        } else {
                            Text(
                                text = seg.text,
                                fontFamily = OxaniumFontFamily,
                                fontSize = fontSize,
                                lineHeight = fontSize * 1.2f,
                                fontWeight = FontWeight.SemiBold,
                                color = color
                            )
                        }
                    }
                }
                is ExprSegment.Fraction -> {
                    StackedFraction(
                        numerator = seg.numerator,
                        denominator = seg.denominator,
                        fontSize = fracSize,
                        color = color,
                        isEridian = isEridian,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .padding(horizontal = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StackedFraction(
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
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 20.dp)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isEridian) {
                EridianExpressionText(
                    expression = numerator,
                    fontSize = fontSize,
                    color = color,
                    formatOperators = false
                )
            } else {
                Text(
                    text = BaseCalculatorEngine.formatDisplayExpression(numerator),
                    fontFamily = OxaniumFontFamily,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.05f,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                    maxLines = 1
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(color)
        )
        Box(
            modifier = Modifier
                .widthIn(min = 20.dp)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (denominator.isEmpty()) {
                Text(
                    text = " ",
                    fontFamily = OxaniumFontFamily,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.05f
                )
            } else if (isEridian) {
                EridianExpressionText(
                    expression = denominator,
                    fontSize = fontSize,
                    color = color,
                    formatOperators = false
                )
            } else {
                Text(
                    text = BaseCalculatorEngine.formatDisplayExpression(denominator),
                    fontFamily = OxaniumFontFamily,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.05f,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ResultMetaChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalRadixColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EridianExpressionText(
    expression: String,
    fontSize: TextUnit,
    color: Color,
    formatOperators: Boolean = true
) {
    val formatted = if (formatOperators) {
        BaseCalculatorEngine.formatDisplayExpression(expression)
    } else {
        expression.replace('-', '−')
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(1.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        formatted.forEach { ch ->
            if (ch in '0'..'5') {
                EridianGlyph(
                    digit = ch,
                    color = color,
                    fontSize = fontSize
                )
            } else {
                Text(
                    text = ch.toString(),
                    fontFamily = OxaniumFontFamily,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.15f,
                    fontWeight = FontWeight.SemiBold,
                    color = color
                )
            }
        }
    }
}
