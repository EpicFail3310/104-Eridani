package com.example.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.desktop.components.AnimatedMorphDigits
import com.example.desktop.components.BasePickerDialog
import com.example.desktop.components.EridianGlyph
import com.example.desktop.components.LocalIsThemeRevealSnapshot
import com.example.desktop.components.LocalThemeRevealController
import com.example.desktop.components.LongEridianGrid
import com.example.desktop.components.RadixKeypad
import com.example.desktop.components.SlidingSegmentedBar
import com.example.desktop.components.rememberDigitSlotSize
import com.example.desktop.theme.JetBrainsMonoFontFamily
import com.example.desktop.theme.LocalRadixColors
import com.example.desktop.theme.OxaniumFontFamily
import com.example.domain.AppThemePreset
import com.example.domain.BaseConverter
import com.example.domain.CalcOperator
import com.example.domain.CustomThemeConfig
import kotlinx.coroutines.launch

@Composable
fun DesktopRadixScreen(
    controller: DesktopRadixController,
    calculatorController: DesktopCalculatorController = remember { DesktopCalculatorController() },
    displayThemeMode: DesktopThemeMode? = null,
    displayThemePreset: AppThemePreset? = null,
    displayCustomThemeConfig: CustomThemeConfig? = null,
    onRegisterKeyHandler: ((KeyEvent) -> Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by controller.uiState.collectAsState()
    val calcState by calculatorController.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val themeReveal = LocalThemeRevealController.current
    val isRevealSnapshot = LocalIsThemeRevealSnapshot.current

    if (!isRevealSnapshot) {
        LaunchedEffect(uiState.statusNotice) {
            val notice = uiState.statusNotice
            if (!notice.isNullOrBlank()) {
                snackbarHostState.showSnackbar(notice)
                controller.clearStatusNotice()
            }
        }

        LaunchedEffect(calcState.statusNotice) {
            val notice = calcState.statusNotice
            if (!notice.isNullOrBlank()) {
                snackbarHostState.showSnackbar(notice)
                calculatorController.clearStatusNotice()
            }
        }
    }

    val isCalc = uiState.selectedAppTab == AppTab.CALCULATOR

    val copyOutput: () -> Unit = {
        val textToCopy = if (isCalc) calcState.copyableResultText else uiState.copyableOutputText
        if (textToCopy.isNotEmpty()) {
            clipboardManager.setText(AnnotatedString(textToCopy))
            scope.launch {
                snackbarHostState.showSnackbar("Copied to clipboard")
            }
        }
    }

    val pasteInput: () -> Unit = {
        val clip = clipboardManager.getText()?.text
        if (!clip.isNullOrBlank()) {
            if (isCalc) calculatorController.onPaste(clip) else controller.onPaste(clip)
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = LocalRadixColors.current.morphHighlight

    val currentKeyHandler by rememberUpdatedState<(KeyEvent) -> Boolean> { event ->
        if (event.type != KeyEventType.KeyDown) return@rememberUpdatedState false
        val cmd = event.isCtrlPressed || event.isMetaPressed

        when {
            event.key == Key.Escape -> {
                when {
                    uiState.activePicker != null -> {
                        controller.onDismissBasePicker()
                        true
                    }
                    calcState.showBasePicker -> {
                        calculatorController.onDismissBasePicker()
                        true
                    }
                    uiState.showSettings -> {
                        controller.onDismissSettings()
                        true
                    }
                    isCalc -> {
                        calculatorController.onClear()
                        true
                    }
                    else -> {
                        controller.onClear()
                        true
                    }
                }
            }

            cmd && event.key == Key.Comma -> {
                if (uiState.showSettings) controller.onDismissSettings()
                else controller.onOpenSettings()
                true
            }

            uiState.showSettings || uiState.activePicker != null || calcState.showBasePicker -> false

            cmd && event.key == Key.One -> {
                controller.onSelectAppTab(AppTab.CONVERTER)
                true
            }

            cmd && event.key == Key.Two -> {
                controller.onSelectAppTab(AppTab.CALCULATOR)
                true
            }

            cmd && event.key == Key.Tab -> {
                val next = if (isCalc) AppTab.CONVERTER else AppTab.CALCULATOR
                controller.onSelectAppTab(next)
                true
            }

            cmd && event.key == Key.C -> {
                copyOutput()
                true
            }

            cmd && event.key == Key.V -> {
                pasteInput()
                true
            }

            cmd && event.key == Key.R -> {
                if (!isCalc) {
                    controller.replayAnimation()
                    true
                } else {
                    false
                }
            }

            cmd && event.key == Key.E -> {
                if (isCalc) {
                    calculatorController.onToggleEridianMode()
                } else {
                    controller.onToggleEridianMode()
                }
                true
            }

            cmd && event.key == Key.D -> {
                if (isCalc) {
                    calculatorController.onToggleDivisionMode()
                    true
                } else {
                    false
                }
            }

            cmd && event.isShiftPressed && event.key == Key.S -> {
                if (!isCalc) {
                    controller.onSwapBases()
                    true
                } else {
                    false
                }
            }

            event.key == Key.DirectionLeft -> {
                if (isCalc) calculatorController.onMoveCursorLeft() else controller.onMoveCursorLeft()
                true
            }

            event.key == Key.DirectionRight -> {
                if (isCalc) calculatorController.onMoveCursorRight() else controller.onMoveCursorRight()
                true
            }

            event.key == Key.Backspace -> {
                if (isCalc) calculatorController.onBackspace() else controller.onBackspace()
                true
            }

            event.key == Key.Delete -> {
                if (isCalc) calculatorController.onClear() else controller.onClear()
                true
            }

            event.key == Key.Enter || event.key == Key.NumPadEnter -> {
                if (isCalc) {
                    calculatorController.onEquals()
                    true
                } else {
                    false
                }
            }

            !cmd && event.utf16CodePoint > 0 -> {
                val ch = event.utf16CodePoint.toChar()
                if (isCalc) {
                    val op = CalcOperator.fromChar(ch)
                    val upper = ch.uppercaseChar()
                    val isValidStandard = BaseConverter.isValidCharForBase(upper, calcState.base)
                    val isValidEridian = calcState.base == 6 && run {
                        val parsed = BaseConverter.sanitizeSenaryInput(ch.toString())
                        parsed.containedEridianSymbols && parsed.digits.length == 1
                    }
                    when {
                        op != null -> {
                            calculatorController.onOperatorTap(op)
                            true
                        }
                        ch == '√' || ((ch == 'r' || ch == 'R') && calcState.base < 28) -> {
                            calculatorController.onSqrtTap()
                            true
                        }
                        ch == '∛' -> {
                            calculatorController.onCubeRootTap()
                            true
                        }
                        ch == '!' -> {
                            calculatorController.onPostfixTap('!')
                            true
                        }
                        ch == '~' -> {
                            calculatorController.onFunctionTap("~")
                            true
                        }
                        ch == '=' -> {
                            calculatorController.onEquals()
                            true
                        }
                        ch == '.' || ch == ',' -> {
                            calculatorController.onDecimalPointTap()
                            true
                        }
                        ch == '(' || ch == ')' -> {
                            calculatorController.onParenthesisTap()
                            true
                        }
                        calcState.isEditingRootIndex && ch in '0'..'9' -> {
                            calculatorController.onDigitTap(ch)
                            true
                        }
                        isValidStandard || isValidEridian -> {
                            calculatorController.onDigitTap(ch)
                            true
                        }
                        else -> false
                    }
                } else {
                    val upper = ch.uppercaseChar()
                    val isValidStandard = BaseConverter.isValidCharForBase(upper, uiState.sourceBase)
                    val isValidEridian = uiState.sourceBase == 6 && run {
                        val parsed = BaseConverter.sanitizeSenaryInput(ch.toString())
                        parsed.containedEridianSymbols && parsed.digits.length == 1
                    }
                    if (isValidStandard || isValidEridian) {
                        controller.onDigitTap(ch)
                        true
                    } else {
                        false
                    }
                }
            }

            else -> false
        }
    }

    if (!isRevealSnapshot) {
        DisposableEffect(onRegisterKeyHandler) {
            onRegisterKeyHandler { event -> currentKeyHandler(event) }
            onDispose { onRegisterKeyHandler { false } }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(
                            brush = Brush.radialGradient(
                                0.0f to primaryColor.copy(alpha = 0.045f),
                                0.45f to primaryColor.copy(alpha = 0.015f),
                                1.0f to Color.Transparent,
                                center = Offset(size.width * 0.12f, size.height * 0.08f),
                                radius = size.maxDimension * 0.8f
                            )
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                0.0f to accentColor.copy(alpha = 0.035f),
                                0.45f to accentColor.copy(alpha = 0.01f),
                                1.0f to Color.Transparent,
                                center = Offset(size.width * 0.92f, size.height * 0.45f),
                                radius = size.maxDimension * 0.75f
                            )
                        )
                    }
                    .padding(innerPadding)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val isWide = maxWidth >= 680.dp
                    val movableHeaderAndTabs = remember(controller) {
                        movableContentOf<AppTab> { activeTab ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HeaderBar(onOpenSettings = { controller.onOpenSettings() })
                                AppModeTabBar(
                                    selectedTab = activeTab,
                                    onSelectTab = controller::onSelectAppTab
                                )
                            }
                        }
                    }
                    val headerAndTabs: @Composable () -> Unit = {
                        movableHeaderAndTabs(uiState.selectedAppTab)
                    }

                    if (isCalc) {
                        DesktopCalculatorWorkspace(
                            state = calcState,
                            isQwertyBase36 = uiState.isQwertyBase36,
                            isWide = isWide,
                            onSelectBase = calculatorController::onSelectBase,
                            onOpenBasePicker = calculatorController::onOpenBasePicker,
                            onDismissBasePicker = calculatorController::onDismissBasePicker,
                            onDigitTap = calculatorController::onDigitTap,
                            onDecimalPointTap = calculatorController::onDecimalPointTap,
                            onOperatorTap = calculatorController::onOperatorTap,
                            onSqrtTap = calculatorController::onSqrtTap,
                            onCubeRootTap = calculatorController::onCubeRootTap,
                            onStartOrCommitNthRoot = calculatorController::onStartOrCommitNthRoot,
                            onQuickRootDegree = calculatorController::onQuickRootDegree,
                            onCancelRootIndex = calculatorController::onCancelRootIndex,
                            onSquareTap = calculatorController::onSquareTap,
                            onCubeTap = calculatorController::onCubeTap,
                            onReciprocalTap = calculatorController::onReciprocalTap,
                            onNegateTap = calculatorController::onNegateTap,
                            onFunctionTap = calculatorController::onFunctionTap,
                            onConstantTap = calculatorController::onConstantTap,
                            onPostfixTap = calculatorController::onPostfixTap,
                            onAnsTap = calculatorController::onAnsTap,
                            onToggleFx = calculatorController::onToggleFx,
                            onSelectFxTab = calculatorController::onSelectFxTab,
                            onToggleAngleMode = calculatorController::onToggleAngleMode,
                            onParenthesisTap = calculatorController::onParenthesisTap,
                            onEqualsTap = calculatorController::onEquals,
                            onBackspace = calculatorController::onBackspace,
                            onClear = calculatorController::onClear,
                            onPaste = pasteInput,
                            onCopy = copyOutput,
                            onSetCursorIndex = calculatorController::onSetCursorIndex,
                            onSelectDivisionMode = calculatorController::onSelectDivisionMode,
                            onSetEridianMode = calculatorController::onSetEridianMode,
                            onSetQwertyBase36 = controller::onSetQwertyBase36,
                            onToggleHistory = calculatorController::onToggleHistory,
                            onUseHistoryEntry = calculatorController::onUseHistoryEntry,
                            onClearHistory = calculatorController::onClearHistory,
                            headerContent = headerAndTabs,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (isWide) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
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
                                headerAndTabs()
                                ConverterWorkspace(
                                    uiState = uiState,
                                    onOpenSourcePicker = { controller.onOpenBasePicker(BasePickerTarget.SOURCE) },
                                    onOpenTargetPicker = { controller.onOpenBasePicker(BasePickerTarget.TARGET) },
                                    onSelectTargetPreset = { controller.onSelectBase(BasePickerTarget.TARGET, it) },
                                    onSwapBases = controller::onSwapBases,
                                    onToggleEridianMode = controller::onToggleEridianMode,
                                    onSetCursorIndex = controller::onSetCursorIndex,
                                    onPaste = pasteInput,
                                    onReplay = controller::replayAnimation,
                                    onCopy = copyOutput
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(0.85f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                RadixKeypad(
                                    sourceBase = uiState.sourceBase,
                                    onDigitTap = controller::onDigitTap,
                                    onBackspace = controller::onBackspace,
                                    onClear = controller::onClear,
                                    isSourceEridianInput = uiState.isSourceEridianInput,
                                    onSelectSourceEridianInput = controller::onSetSourceEridianInput,
                                    isQwertyBase36 = uiState.isQwertyBase36,
                                    onSetQwertyBase36 = controller::onSetQwertyBase36
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 560.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                headerAndTabs()
                                ConverterWorkspace(
                                    uiState = uiState,
                                    onOpenSourcePicker = { controller.onOpenBasePicker(BasePickerTarget.SOURCE) },
                                    onOpenTargetPicker = { controller.onOpenBasePicker(BasePickerTarget.TARGET) },
                                    onSelectTargetPreset = { controller.onSelectBase(BasePickerTarget.TARGET, it) },
                                    onSwapBases = controller::onSwapBases,
                                    onToggleEridianMode = controller::onToggleEridianMode,
                                    onSetCursorIndex = controller::onSetCursorIndex,
                                    onPaste = pasteInput,
                                    onReplay = controller::replayAnimation,
                                    onCopy = copyOutput
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            RadixKeypad(
                                sourceBase = uiState.sourceBase,
                                onDigitTap = controller::onDigitTap,
                                onBackspace = controller::onBackspace,
                                onClear = controller::onClear,
                                isSourceEridianInput = uiState.isSourceEridianInput,
                                onSelectSourceEridianInput = controller::onSetSourceEridianInput,
                                isQwertyBase36 = uiState.isQwertyBase36,
                                onSetQwertyBase36 = controller::onSetQwertyBase36
                            )
                        }
                    }
                }
            }
        }

        uiState.activePicker?.let { pickerTarget ->
            val currentBase = when (pickerTarget) {
                BasePickerTarget.SOURCE -> uiState.sourceBase
                BasePickerTarget.TARGET -> uiState.targetBase
            }
            BasePickerDialog(
                title = "Select Base (2–36)",
                currentBase = currentBase,
                onSelectBase = { controller.onSelectBase(pickerTarget, it) },
                onDismiss = controller::onDismissBasePicker
            )
        }

        AnimatedVisibility(
            visible = uiState.showSettings,
            enter = slideInHorizontally(initialOffsetX = { it / 5 }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it / 5 }) + fadeOut()
        ) {
            SettingsScreen(
                selectedTab = uiState.selectedSettingsTab,
                themeMode = displayThemeMode ?: uiState.themeMode,
                themePreset = displayThemePreset ?: uiState.themePreset,
                customThemeConfig = displayCustomThemeConfig ?: uiState.customThemeConfig,
                showCustomEditor = uiState.themePreset == AppThemePreset.CUSTOM,
                speedConfig = uiState.speedConfig,
                canReplay = uiState.inputText.isNotEmpty(),
                onSelectTab = controller::onSelectSettingsTab,
                onSelectThemeMode = { mode ->
                    if (mode != uiState.themeMode) {
                        themeReveal.triggerReveal { controller.onSelectThemeMode(mode) }
                    }
                },
                onSelectThemePreset = { preset ->
                    if (preset != uiState.themePreset) {
                        themeReveal.triggerReveal { controller.onSelectThemePreset(preset) }
                    }
                },
                onUpdateCustomTheme = controller::onUpdateCustomTheme,
                onResetCustomTheme = controller::onResetCustomTheme,
                onSelectSpeedPreset = controller::onSelectSpeedPreset,
                onSpeedProgressChange = controller::onSpeedProgressChange,
                onSelectDelayPreset = controller::onSelectDelayPreset,
                onDelayChange = controller::onDelayChange,
                onSpeedOrDelayChangeFinished = controller::onSpeedOrDelayChangeFinished,
                onReplay = controller::replayAnimation,
                onBack = controller::onDismissSettings
            )
        }
    }
}

@Composable
private fun HeaderBar(onOpenSettings: () -> Unit) {
    val extendedColors = LocalRadixColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .widthIn(min = 42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "104",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column {
                Text(
                    text = "104 Eridani",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Base 2–36 Converter",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            onClick = onOpenSettings,
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extendedColors.cardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun AppModeTabBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalRadixColors.current
    val tabs = listOf(
        Triple(AppTab.CONVERTER, "Converter", Icons.Rounded.SwapHoriz),
        Triple(AppTab.CALCULATOR, "Calculator", Icons.Rounded.Calculate)
    )
    SlidingSegmentedBar(
        itemCount = tabs.size,
        selectedIndex = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0),
        onSelect = { idx -> onSelectTab(tabs[idx].first) },
        height = 40.dp,
        cornerRadius = 12.dp,
        innerPadding = 3.dp,
        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        indicatorElevation = 1.5.dp,
        dividerColor = extendedColors.cardBorder.copy(alpha = 0.45f),
        showDividers = false,
        selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    ) { idx, isSelected, contentColor ->
        val (_, label, icon) = tabs[idx]
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
                tint = if (isSelected) MaterialTheme.colorScheme.primary else contentColor
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = contentColor
            )
        }
    }
}

private val CONVERTER_QUICK_BASES = listOf(2, 6, 8, 10, 12, 16, 36)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConverterWorkspace(
    uiState: RadixUiState,
    onOpenSourcePicker: () -> Unit,
    onOpenTargetPicker: () -> Unit,
    onSelectTargetPreset: (Int) -> Unit,
    onSwapBases: () -> Unit,
    onToggleEridianMode: () -> Unit,
    onSetCursorIndex: (Int) -> Unit,
    onPaste: () -> Unit,
    onReplay: () -> Unit,
    onCopy: () -> Unit
) {
    val extendedColors = LocalRadixColors.current

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // SOURCE CARD
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extendedColors.cardBorder),
            tonalElevation = 1.dp,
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
                    BaseSelectorPill(
                        prefix = "From Base",
                        base = uiState.sourceBase,
                        onClick = onOpenSourcePicker
                    )
                    IconButton(onClick = onPaste) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Paste",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(uiState.inputText.length) {
                            detectTapGestures { onSetCursorIndex(uiState.inputText.length) }
                        }
                ) {
                    if (uiState.inputText.isEmpty()) {
                        if (uiState.isSourceEridianActive) {
                            Box(
                                modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EridianGlyph(
                                    digit = '0',
                                    color = extendedColors.morphGrey.copy(alpha = 0.45f),
                                    fontSize = 38.sp
                                )
                            }
                        } else {
                            Text(
                                text = "0",
                                fontFamily = OxaniumFontFamily,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = extendedColors.morphGrey.copy(alpha = 0.45f),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = OxaniumFontFamily,
                                    fontSize = 38.sp,
                                    lineHeight = 38.sp * 1.15f,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        val inputSize = when {
                            uiState.inputText.length <= 8 -> 38.sp
                            uiState.inputText.length <= 13 -> 30.sp
                            uiState.inputText.length <= 18 -> 24.sp
                            uiState.inputText.length <= 48 -> 20.sp
                            else -> 18.sp
                        }
                        val tileHorizontalPad = when {
                            uiState.inputText.length <= 10 -> 1.5.dp
                            uiState.inputText.length <= 48 -> 0.5.dp
                            else -> 0.dp
                        }
                        val slotHorizontalPad = when {
                            uiState.inputText.length <= 48 -> 2.dp
                            else -> 0.5.dp
                        }
                        val slotVerticalPad = when {
                            uiState.inputText.length <= 18 -> 2.dp
                            uiState.inputText.length <= 48 -> 1.dp
                            else -> 0.dp
                        }
                        val rowSpacing = when {
                            uiState.inputText.length <= 18 -> 4.dp
                            uiState.inputText.length <= 48 -> 2.dp
                            else -> 1.dp
                        }
                        val caretHeight = when {
                            uiState.inputText.length <= 8 -> 32.dp
                            uiState.inputText.length <= 13 -> 26.dp
                            uiState.inputText.length <= 48 -> 22.dp
                            else -> 19.dp
                        }
                        if (uiState.inputText.length > 64 && (uiState.isSourceEridianActive || uiState.sourceBase <= 10)) {
                            LongEridianGrid(
                                text = uiState.inputText,
                                fontSize = inputSize,
                                lockedColor = extendedColors.lockedDigit,
                                morphColor = extendedColors.morphGrey,
                                activeColor = extendedColors.activeMorphGrey,
                                activeBgColor = Color.Transparent,
                                isEridianActive = uiState.isSourceEridianActive,
                                showTrailingCaret = true,
                                caretColor = MaterialTheme.colorScheme.primary
                            )
                        } else if (uiState.inputText.length > 64) {
                            val caretId = "input_caret"
                            val inlineContent = mapOf(
                                caretId to InlineTextContent(
                                    Placeholder(6.sp, 18.sp, PlaceholderVerticalAlign.TextCenter)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 3.dp)
                                            .width(2.5.dp)
                                            .height(caretHeight)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            )
                            Text(
                                text = buildAnnotatedString {
                                    append(uiState.inputText)
                                    appendInlineContent(caretId, "|")
                                },
                                inlineContent = inlineContent,
                                fontFamily = OxaniumFontFamily,
                                fontSize = inputSize,
                                fontWeight = FontWeight.SemiBold,
                                color = extendedColors.lockedDigit,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = OxaniumFontFamily,
                                    fontSize = inputSize,
                                    lineHeight = inputSize * 1.18f,
                                    letterSpacing = 0.8.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 3.dp, vertical = 2.dp)
                            )
                        } else {
                            val digitSlotSize = rememberDigitSlotSize(inputSize)
                            val activeCursor = uiState.cursorIndex.coerceIn(0, uiState.inputText.length)
                            val caretColor = MaterialTheme.colorScheme.primary
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start,
                                verticalArrangement = Arrangement.spacedBy(rowSpacing)
                            ) {
                                uiState.inputText.forEachIndexed { idx, ch ->
                                    var cellWidthPx by remember(idx, ch) { mutableIntStateOf(0) }
                                    if (activeCursor == idx) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterVertically)
                                                .width(2.5.dp)
                                                .height(caretHeight)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(caretColor)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .onSizeChanged { cellWidthPx = it.width }
                                            .pointerInput(idx) {
                                                detectTapGestures { offset ->
                                                    val target = if (cellWidthPx > 0 && offset.x < cellWidthPx / 2f) idx else idx + 1
                                                    onSetCursorIndex(target)
                                                }
                                            }
                                            .padding(horizontal = tileHorizontalPad)
                                            .padding(horizontal = slotHorizontalPad, vertical = slotVerticalPad),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (uiState.isSourceEridianActive && ch in '0'..'5') {
                                            EridianGlyph(ch, extendedColors.lockedDigit, inputSize)
                                        } else if (ch in '0'..'9') {
                                            Box(
                                                modifier = Modifier.size(digitSlotSize),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = ch.toString(),
                                                    fontFamily = OxaniumFontFamily,
                                                    fontSize = inputSize,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = extendedColors.lockedDigit,
                                                    style = MaterialTheme.typography.displaySmall.copy(
                                                        fontFamily = OxaniumFontFamily,
                                                        fontSize = inputSize,
                                                        lineHeight = inputSize * 1.15f,
                                                        fontFeatureSettings = "tnum"
                                                    )
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = ch.toString(),
                                                fontFamily = OxaniumFontFamily,
                                                fontSize = inputSize,
                                                fontWeight = FontWeight.SemiBold,
                                                color = extendedColors.lockedDigit,
                                                style = MaterialTheme.typography.displaySmall.copy(
                                                    fontFamily = OxaniumFontFamily,
                                                    fontSize = inputSize,
                                                    lineHeight = inputSize * 1.15f,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                        }
                                    }
                                }
                                if (activeCursor == uiState.inputText.length) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterVertically)
                                            .padding(start = 2.dp)
                                            .width(2.5.dp)
                                            .height(caretHeight)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(caretColor)
                                    )
                                }
                            }
                        }
                    }
                }

                val maxLen = BaseConverter.maxInputLengthForBase(uiState.sourceBase)
                val sourceHint = when {
                    uiState.isSourceEridianActive && uiState.inputText.isNotEmpty() ->
                        "Base 6: ${uiState.inputText}"
                    uiState.isSourceEridianActive ->
                        "Digits: ${BaseConverter.validDigitsHint(uiState.sourceBase)} • Eridian Numerology"
                    else ->
                        "Digits: ${BaseConverter.validDigitsHint(uiState.sourceBase)}"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sourceHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (uiState.inputText.isNotEmpty()) {
                        Text(
                            text = "${uiState.inputText.length}/$maxLen",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }

        // MIDDLE BRIDGE: SWAP + BLENDED SLIDING STANDARD BASES (extra breathing room above & below)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = onSwapBases,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.Rounded.SwapVert, contentDescription = "Swap bases")
            }

            SlidingSegmentedBar(
                itemCount = CONVERTER_QUICK_BASES.size,
                selectedIndex = CONVERTER_QUICK_BASES.indexOf(uiState.targetBase),
                onSelect = { idx -> onSelectTargetPreset(CONVERTER_QUICK_BASES[idx]) },
                height = 38.dp,
                cornerRadius = 11.dp,
                innerPadding = 3.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                trackBorder = null,
                indicatorColor = MaterialTheme.colorScheme.primary,
                indicatorElevation = 1.5.dp,
                dividerColor = extendedColors.cardBorder.copy(alpha = 0.45f),
                modifier = Modifier.weight(1f)
            ) { idx, isSelected, contentColor ->
                Text(
                    text = BaseConverter.baseShortTag(CONVERTER_QUICK_BASES[idx]),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    color = contentColor
                )
            }
        }

        // TARGET CARD (constant height for all bases including Senary)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = if (uiState.isMorphing) 0.55f else 0.35f)
            ),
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
                    BaseSelectorPill(
                        prefix = "To Base",
                        base = uiState.targetBase,
                        onClick = onOpenTargetPicker,
                        isPrimaryAccent = true,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(end = 4.dp)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (uiState.targetBase == 6) {
                            Surface(
                                onClick = onToggleEridianMode,
                            shape = RoundedCornerShape(999.dp),
                            color = if (uiState.isEridianMode) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (uiState.isEridianMode) MaterialTheme.colorScheme.primary else extendedColors.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EridianGlyph(
                                    digit = '5',
                                    color = if (uiState.isEridianMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "Eridian",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    color = if (uiState.isEridianMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    IconButton(onClick = onReplay, enabled = uiState.inputText.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = "Replay digit cascade",
                            tint = if (uiState.inputText.isNotEmpty()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            }
                        )
                    }
                    IconButton(onClick = onCopy, enabled = uiState.targetResultText.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy result",
                            tint = if (uiState.targetResultText.isNotEmpty()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            }
                        )
                    }
                    }
                }

                AnimatedMorphDigits(
                    displayedText = uiState.displayedOutputText,
                    activeMorphIndex = uiState.activeMorphIndex,
                    lockedDigitCount = uiState.lockedDigitCount,
                    isMorphing = uiState.isMorphing,
                    isEridianActive = uiState.isEridianActive,
                    eridianMask = uiState.displayedEridianMask
                )

                // Footer subtitle (always single line, constant height regardless of target base)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.isMorphing && uiState.activeMorphIndex >= 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(extendedColors.morphGrey)
                            )
                            Text(
                                text = "Morphing digit ${(uiState.activeMorphIndex + 1).coerceAtLeast(1)} of ${uiState.displayedOutputText.length.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extendedColors.morphGrey,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        val subtitle = when {
                            uiState.targetResultText.isEmpty() ->
                                "Digits: ${BaseConverter.validDigitsHint(uiState.targetBase)}"
                            uiState.isEridianActive && uiState.sourceBase != 10 ->
                                "Base 6: ${uiState.targetResultText} • Decimal: ${uiState.decimalEquivalent}"
                            uiState.isEridianActive ->
                                "Base 6: ${uiState.targetResultText}"
                            uiState.sourceBase != 10 && uiState.targetBase != 10 ->
                                "Decimal: ${uiState.decimalEquivalent}"
                            else ->
                                "${BaseConverter.baseName(uiState.sourceBase)} → ${BaseConverter.baseName(uiState.targetBase)}"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BaseSelectorPill(
    prefix: String,
    base: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimaryAccent: Boolean = false
) {
    val extendedColors = LocalRadixColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isPrimaryAccent) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            1.dp,
            if (isPrimaryAccent) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else extendedColors.cardBorder
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = prefix,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                color = if (isPrimaryAccent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$base • ${BaseConverter.baseName(base)}",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isPrimaryAccent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false)
            )
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = "Choose base",
                modifier = Modifier.size(16.dp),
                tint = if (isPrimaryAccent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
