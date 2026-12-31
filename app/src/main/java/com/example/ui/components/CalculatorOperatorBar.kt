package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.BaseCalculatorEngine
import com.example.domain.CalcOperator
import com.example.domain.FxTab
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalRadixColors

@Composable
fun CalculatorOperatorBar(
    isFxExpanded: Boolean,
    selectedFxTab: FxTab,
    useDegrees: Boolean,
    isEditingRootIndex: Boolean,
    hasAnswer: Boolean,
    onToggleFx: () -> Unit,
    onSelectFxTab: (FxTab) -> Unit,
    onToggleAngleMode: () -> Unit,
    onOperatorTap: (CalcOperator) -> Unit,
    onSqrtTap: () -> Unit,
    onCubeRootTap: () -> Unit,
    onNthRootTap: () -> Unit,
    onSquareTap: () -> Unit,
    onCubeTap: () -> Unit,
    onReciprocalTap: () -> Unit,
    onNegateTap: () -> Unit,
    onFunctionTap: (String) -> Unit,
    onConstantTap: (Char) -> Unit,
    onPostfixTap: (Char) -> Unit,
    onAnsTap: () -> Unit,
    onDecimalPointTap: () -> Unit,
    onParenthesisTap: () -> Unit,
    onEqualsTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalRadixColors.current
    val fxTabs = listOf(FxTab.SCI, FxTab.BIT)

    Column(modifier = modifier.fillMaxWidth()) {
        // Open, borderless collapsible functions panel separated by a hairline divider
        AnimatedVisibility(
            visible = isFxExpanded,
            enter = expandVertically(
                expandFrom = Alignment.Bottom,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
            ) + fadeIn(tween(durationMillis = 180, easing = FastOutSlowInEasing)),
            exit = shrinkVertically(
                shrinkTowards = Alignment.Bottom,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(durationMillis = 140, easing = FastOutSlowInEasing))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .testTag("calc_fx_panel"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = extendedColors.cardBorder.copy(alpha = 0.9f)
                )

                // Sci / Bit sliding tab switcher + DEG/RAD toggle on the right side
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SlidingSegmentedBar(
                        itemCount = fxTabs.size,
                        selectedIndex = fxTabs.indexOf(selectedFxTab),
                        onSelect = { idx -> onSelectFxTab(fxTabs[idx]) },
                        height = 30.dp,
                        cornerRadius = 9.dp,
                        innerPadding = 2.dp,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        indicatorElevation = 1.dp,
                        selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        showDividers = false,
                        enforceMinTouchTarget = false,
                        itemTestTag = { idx -> "calc_fx_tab_${fxTabs[idx].name.lowercase()}" },
                        itemContent = { idx, isSelected, contentColor ->
                            Text(
                                text = if (fxTabs[idx] == FxTab.SCI) "Sci" else "Bit",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                color = contentColor
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )

                    AngleModeTogglePill(
                        useDegrees = useDegrees,
                        enabled = selectedFxTab == FxTab.SCI,
                        onClick = onToggleAngleMode,
                        modifier = Modifier
                            .graphicsLayer {
                                alpha = if (selectedFxTab == FxTab.SCI) 1f else 0.38f
                            }
                            .testTag("calc_angle_mode_toggle")
                    )
                }

                AnimatedContent(
                    targetState = selectedFxTab,
                    transitionSpec = {
                        val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (slideInHorizontally(tween(180)) { direction * it / 5 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(140)) { -direction * it / 5 } + fadeOut(tween(120)))
                    },
                    label = "fxTabContent"
                ) { tab ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        when (tab) {
                            FxTab.SCI -> {
                                data class FxKeySpec(
                                    val label: String,
                                    val tag: String,
                                    val enabled: Boolean = true,
                                    val onClick: () -> Unit
                                )
                                val sciRow1 = listOf(
                                    FxKeySpec("x²", "calc_fx_sq") { onSquareTap() },
                                    FxKeySpec("x³", "calc_fx_cube") { onCubeTap() },
                                    FxKeySpec("∛", "calc_fx_cbrt") { onCubeRootTap() },
                                    FxKeySpec("|x|", "calc_fx_abs") { onFunctionTap("abs") },
                                    FxKeySpec("±", "calc_fx_neg") { onNegateTap() },
                                    FxKeySpec("1/x", "calc_fx_inv") { onReciprocalTap() },
                                    FxKeySpec("n!", "calc_fx_fact") { onPostfixTap(BaseCalculatorEngine.FACTORIAL_SYMBOL) },
                                    FxKeySpec("%", "calc_op_mod") { onOperatorTap(CalcOperator.MOD) },
                                    FxKeySpec("π", "calc_fx_pi") { onConstantTap(BaseCalculatorEngine.PI_SYMBOL) }
                                )
                                val sciRow2 = listOf(
                                    FxKeySpec("sin", "calc_fx_sin") { onFunctionTap("sin") },
                                    FxKeySpec("cos", "calc_fx_cos") { onFunctionTap("cos") },
                                    FxKeySpec("tan", "calc_fx_tan") { onFunctionTap("tan") },
                                    FxKeySpec("ln", "calc_fx_ln") { onFunctionTap("ln") },
                                    FxKeySpec("log", "calc_fx_log") { onFunctionTap("log") },
                                    FxKeySpec("log₂", "calc_fx_log2") { onFunctionTap("log2") },
                                    FxKeySpec("⌊x⌋", "calc_fx_floor") { onFunctionTap("floor") },
                                    FxKeySpec("⌈x⌉", "calc_fx_ceil") { onFunctionTap("ceil") },
                                    FxKeySpec("Ans", "calc_fx_ans", enabled = hasAnswer) { onAnsTap() }
                                )
                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    if (maxWidth >= 500.dp) {
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            listOf(sciRow1, sciRow2).forEach { rowItems ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    rowItems.forEach { spec ->
                                                        FxKey(
                                                            label = spec.label,
                                                            onClick = spec.onClick,
                                                            enabled = spec.enabled,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .testTag(spec.tag)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        val scrollState = rememberScrollState()
                                        val fadeColor = MaterialTheme.colorScheme.background
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(IntrinsicSize.Min)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(scrollState),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                listOf(sciRow1, sciRow2).forEach { rowItems ->
                                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        rowItems.forEach { spec ->
                                                            FxKey(
                                                                label = spec.label,
                                                                onClick = spec.onClick,
                                                                enabled = spec.enabled,
                                                                modifier = Modifier
                                                                    .width(52.dp)
                                                                    .testTag(spec.tag)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (scrollState.canScrollBackward) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.CenterStart)
                                                        .width(18.dp)
                                                        .fillMaxHeight()
                                                        .background(
                                                            Brush.horizontalGradient(
                                                                listOf(fadeColor, Color.Transparent)
                                                            )
                                                        )
                                                )
                                            }
                                            if (scrollState.canScrollForward) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.CenterEnd)
                                                        .width(22.dp)
                                                        .fillMaxHeight()
                                                        .background(
                                                            Brush.horizontalGradient(
                                                                listOf(Color.Transparent, fadeColor)
                                                            )
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            FxTab.BIT -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FxKey("AND", { onOperatorTap(CalcOperator.BIT_AND) }, Modifier.weight(1f).testTag("calc_bit_and"))
                                    FxKey("OR", { onOperatorTap(CalcOperator.BIT_OR) }, Modifier.weight(1f).testTag("calc_bit_or"))
                                    FxKey("XOR", { onOperatorTap(CalcOperator.BIT_XOR) }, Modifier.weight(1f).testTag("calc_bit_xor"))
                                    FxKey("NOT", { onFunctionTap("~") }, Modifier.weight(1f).testTag("calc_bit_not"))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FxKey("≪", { onOperatorTap(CalcOperator.SHL) }, Modifier.weight(1f).testTag("calc_bit_shl"))
                                    FxKey("≫", { onOperatorTap(CalcOperator.SHR) }, Modifier.weight(1f).testTag("calc_bit_shr"))
                                    FxKey("%", { onOperatorTap(CalcOperator.MOD) }, Modifier.weight(1f).testTag("calc_op_mod"))
                                    FxKey("Ans", { onAnsTap() }, Modifier.weight(1f).testTag("calc_fx_ans"), enabled = hasAnswer)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Core Row 1: +, −, ×, /, √, fx
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf(
                CalcOperator.ADD,
                CalcOperator.SUB,
                CalcOperator.MUL,
                CalcOperator.DIV
            ).forEach { op ->
                OperatorKey(
                    label = op.displaySymbol,
                    onClick = { onOperatorTap(op) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("calc_op_${op.name.lowercase()}")
                )
            }
            OperatorKey(
                label = "√",
                onClick = onSqrtTap,
                modifier = Modifier
                    .weight(1f)
                    .testTag("calc_op_sqrt")
            )
            FxToggleButton(
                expanded = isFxExpanded,
                onClick = onToggleFx,
                modifier = Modifier
                    .weight(0.95f)
                    .testTag("calc_fx_toggle")
            )
        }

        // Core Row 2: xⁿ, ⁿ√, ( ), ., =
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            OperatorKey(
                label = "xⁿ",
                onClick = { onOperatorTap(CalcOperator.POW) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("calc_op_pow")
            )
            OperatorKey(
                label = if (isEditingRootIndex) "✓√" else "ⁿ√",
                onClick = onNthRootTap,
                highlighted = isEditingRootIndex,
                modifier = Modifier
                    .weight(1f)
                    .testTag("calc_op_nthroot")
            )
            OperatorKey(
                label = "( )",
                onClick = onParenthesisTap,
                modifier = Modifier
                    .weight(1f)
                    .testTag("calc_op_parens")
            )
            OperatorKey(
                label = ".",
                onClick = onDecimalPointTap,
                modifier = Modifier
                    .weight(1f)
                    .testTag("calc_op_dot")
            )
            EqualsKey(
                onClick = onEqualsTap,
                modifier = Modifier
                    .weight(1.35f)
                    .testTag("calc_equals")
            )
        }
    }
}

@Composable
private fun AngleModeTogglePill(
    useDegrees: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            if (enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        },
        enabled = enabled,
        shape = RoundedCornerShape(9.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
        modifier = modifier.height(30.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = if (useDegrees) "DEG" else "RAD",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun OperatorKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val extendedColors = LocalRadixColors.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(11.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary else extendedColors.cardBorder
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 42.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                }
            )
        }
    }
}

@Composable
private fun FxToggleButton(
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val extendedColors = LocalRadixColors.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(11.dp),
        color = if (expanded) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            1.dp,
            if (expanded) MaterialTheme.colorScheme.tertiary else extendedColors.cardBorder
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 42.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.calc_fx_label),
                fontFamily = JetBrainsMonoFontFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (expanded) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}

@Composable
private fun FxKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val extendedColors = LocalRadixColors.current
    Surface(
        onClick = {
            if (enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        },
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        color = if (enabled) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
        },
        border = BorderStroke(
            1.dp,
            if (enabled) extendedColors.cardBorder.copy(alpha = 0.65f) else extendedColors.cardBorder.copy(alpha = 0.25f)
        ),
        modifier = modifier.height(31.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 2.dp)
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                }
            )
        }
    }
}

@Composable
private fun EqualsKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(11.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 42.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Text(
                text = "=",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}
