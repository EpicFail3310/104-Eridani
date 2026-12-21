package com.example.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.desktop.components.BasePickerDialog
import com.example.desktop.components.CalculatorOperatorBar
import com.example.desktop.components.EridianGlyph
import com.example.desktop.components.RadixKeypad
import com.example.desktop.theme.JetBrainsMonoFontFamily
import com.example.desktop.theme.LocalRadixColors
import com.example.desktop.theme.OxaniumFontFamily
import com.example.domain.BaseCalculatorEngine
import com.example.domain.BaseConverter
import com.example.domain.CalcEvalResult
import com.example.domain.CalcHistoryEntry
import com.example.domain.CalcOperator
import com.example.domain.DivisionDisplayMode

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
                .widthIn(max = 1120.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    .weight(0.85f)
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

            Spacer(modifier = Modifier.height(10.dp))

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

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "Base",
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
                        contentDescription = "Choose base",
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
                        )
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
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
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
                        IconButton(onClick = onToggleHistory) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Calculation history",
                                tint = if (state.showHistory) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(onClick = onPaste) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Paste expression",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onCopy,
                            enabled = state.copyableResultText.isNotEmpty()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy result",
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
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (state.expression.isEmpty()) {
                        if (state.isEridianActive) {
                            EridianGlyph(
                                digit = '0',
                                color = extendedColors.morphGrey.copy(alpha = 0.45f),
                                fontSize = 32.sp
                            )
                        } else {
                            Text(
                                text = "0",
                                fontFamily = OxaniumFontFamily,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = extendedColors.morphGrey.copy(alpha = 0.45f)
                            )
                        }
                    } else {
                        val exprFontSize = when {
                            state.expression.length <= 12 -> 30.sp
                            state.expression.length <= 24 -> 24.sp
                            else -> 18.sp
                        }
                        if (state.isEridianActive) {
                            EridianExpressionText(
                                expression = state.expression,
                                fontSize = exprFontSize,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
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

                HorizontalDivider(color = extendedColors.cardBorder.copy(alpha = 0.7f))

                // Division display mode toggle: Radix ("Decimal" / "Senary" / "Binary" / ...) vs Remainder
                DivisionModeToggleBar(
                    selectedMode = state.divisionMode,
                    radixLabel = BaseCalculatorEngine.radixModeLabel(state.base),
                    onSelectMode = onSelectDivisionMode
                )

                // Live result display
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            val showRemainderHero =
                                state.divisionMode == DivisionDisplayMode.REMAINDER && res.hasRemainder

                            if (showRemainderHero && res.formattedRemainder != null) {
                                val quotientText = res.formattedQuotient
                                val resultFontSize = when {
                                    quotientText.length <= 8 -> 36.sp
                                    quotientText.length <= 16 -> 26.sp
                                    else -> 20.sp
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (state.isEridianActive) {
                                        EridianExpressionText(
                                            expression = "= $quotientText",
                                            fontSize = resultFontSize,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Text(
                                            text = "= ${quotientText.replace('-', '−')}",
                                            fontFamily = OxaniumFontFamily,
                                            fontSize = resultFontSize,
                                            lineHeight = resultFontSize * 1.15f,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    // High-visibility Remainder badge
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "R",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            if (state.isEridianActive) {
                                                EridianExpressionText(
                                                    expression = res.formattedRemainder,
                                                    fontSize = 20.sp,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    formatOperators = false
                                                )
                                            } else {
                                                Text(
                                                    text = res.formattedRemainder.replace('-', '−'),
                                                    fontFamily = OxaniumFontFamily,
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                            res.formattedDivisor?.let { divText ->
                                                Text(
                                                    text = "of $divText",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                val mainText = if (res.rational.isInteger) {
                                    res.formattedQuotient
                                } else {
                                    res.formattedRadix
                                }
                                val resultFontSize = when {
                                    mainText.length <= 10 -> 34.sp
                                    mainText.length <= 18 -> 26.sp
                                    else -> 18.sp
                                }
                                if (state.isEridianActive) {
                                    EridianExpressionText(
                                        expression = "= $mainText",
                                        fontSize = resultFontSize,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Text(
                                        text = "= ${mainText.replace('-', '−')}",
                                        fontFamily = OxaniumFontFamily,
                                        fontSize = resultFontSize,
                                        lineHeight = resultFontSize * 1.2f,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            // Fraction / Mixed / Equivalent chips
                            val hasChips = res.formattedFraction != null ||
                                state.isEridianActive ||
                                state.base != 10
                            if (hasChips) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    res.formattedFraction?.let { frac ->
                                        ResultMetaChip(
                                            label = "Frac",
                                            value = frac.replace('-', '−'),
                                            isEridian = state.isEridianActive,
                                            highlighted = true
                                        )
                                    }
                                    res.formattedMixedFraction?.let { mixed ->
                                        ResultMetaChip(
                                            label = "Mixed",
                                            value = mixed.replace('-', '−'),
                                            isEridian = state.isEridianActive,
                                            highlighted = false
                                        )
                                    }
                                    if (state.isEridianActive) {
                                        val humanText = if (res.rational.isInteger) res.formattedQuotient else res.formattedRadix
                                        ResultMetaChip(
                                            label = "Base 6",
                                            value = humanText.replace('-', '−'),
                                            isEridian = false,
                                            highlighted = false
                                        )
                                    }
                                    if (state.base != 10) {
                                        ResultMetaChip(
                                            label = "Dec",
                                            value = res.decimalText.replace('-', '−'),
                                            isEridian = false,
                                            highlighted = false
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
                modifier = Modifier.fillMaxWidth()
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
                            text = "Eridian Numerology",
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
                modifier = Modifier.fillMaxWidth()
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
                            text = "History",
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
                                    text = "Clear",
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
                    }
                    if (state.history.isEmpty()) {
                        Text(
                            text = "Press = to save calculations",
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
private fun DivisionModeToggleBar(
    selectedMode: DivisionDisplayMode,
    radixLabel: String,
    onSelectMode: (DivisionDisplayMode) -> Unit
) {
    val extendedColors = LocalRadixColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(
            DivisionDisplayMode.RADIX to radixLabel,
            DivisionDisplayMode.REMAINDER to "Remainder"
        ).forEach { (mode, label) ->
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
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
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

@Composable
private fun ResultMetaChip(
    label: String,
    value: String,
    isEridian: Boolean,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalRadixColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f) else extendedColors.cardBorder
        ),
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
            if (isEridian) {
                EridianExpressionText(
                    expression = value,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    formatOperators = false
                )
            } else {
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
