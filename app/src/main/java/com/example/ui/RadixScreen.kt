package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.BaseConverter
import com.example.ui.components.AnimatedMorphDigits
import com.example.ui.components.BasePickerSheet
import com.example.ui.components.EridianGlyph
import com.example.ui.components.RadixKeypad
import com.example.ui.components.SettingsSheet
import com.example.ui.components.SpeedOptionsSheet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalRadixColors
import com.example.ui.theme.OxaniumFontFamily
import kotlinx.coroutines.launch

@Composable
fun RadixScreen(
    viewModel: RadixViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(R.string.copied_feedback)

    LaunchedEffect(uiState.statusNotice) {
        val notice = uiState.statusNotice
        if (!notice.isNullOrBlank()) {
            snackbarHostState.showSnackbar(notice)
            viewModel.clearStatusNotice()
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = LocalRadixColors.current.morphHighlight

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.Backspace -> {
                            viewModel.onBackspace()
                            true
                        }
                        Key.Delete, Key.Escape -> {
                            viewModel.onClear()
                            true
                        }
                        else -> {
                            val codePoint = event.nativeKeyEvent.unicodeChar
                            if (codePoint > 0) {
                                val ch = codePoint.toChar().uppercaseChar()
                                if (BaseConverter.isValidCharForBase(ch, uiState.sourceBase)) {
                                    viewModel.onDigitTap(ch)
                                    true
                                } else {
                                    false
                                }
                            } else {
                                false
                            }
                        }
                    }
                } else {
                    false
                }
            },
        contentWindowInsets = WindowInsets.safeDrawing,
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

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1080.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HeaderBar(
                                onOpenSpeed = viewModel::onOpenSpeedSheet,
                                onOpenSettings = viewModel::onOpenSettingsSheet
                            )
                            ConverterWorkspace(
                                uiState = uiState,
                                onOpenSourcePicker = { viewModel.onOpenBasePicker(BasePickerTarget.SOURCE) },
                                onOpenTargetPicker = { viewModel.onOpenBasePicker(BasePickerTarget.TARGET) },
                                onSelectTargetPreset = { base -> viewModel.onSelectBase(BasePickerTarget.TARGET, base) },
                                onSwapBases = viewModel::onSwapBases,
                                onToggleEridianMode = viewModel::onToggleEridianMode,
                                onPaste = {
                                    val clip = clipboardManager.getText()?.text
                                    if (!clip.isNullOrBlank()) {
                                        viewModel.onPaste(clip)
                                    }
                                },
                                onReplay = viewModel::replayAnimation,
                                onCopy = {
                                    if (uiState.targetResultText.isNotEmpty()) {
                                        clipboardManager.setText(AnnotatedString(uiState.targetResultText))
                                        scope.launch {
                                            snackbarHostState.showSnackbar(copiedMessage)
                                        }
                                    }
                                }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            RadixKeypad(
                                sourceBase = uiState.sourceBase,
                                onDigitTap = viewModel::onDigitTap,
                                onBackspace = viewModel::onBackspace,
                                onClear = viewModel::onClear,
                                isSourceEridianInput = uiState.isSourceEridianInput,
                                onSelectSourceEridianInput = viewModel::onSetSourceEridianInput,
                                isQwertyBase36 = uiState.isQwertyBase36,
                                onToggleQwertyBase36 = viewModel::onToggleQwertyBase36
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
                            HeaderBar(
                                onOpenSpeed = viewModel::onOpenSpeedSheet,
                                onOpenSettings = viewModel::onOpenSettingsSheet
                            )
                            ConverterWorkspace(
                                uiState = uiState,
                                onOpenSourcePicker = { viewModel.onOpenBasePicker(BasePickerTarget.SOURCE) },
                                onOpenTargetPicker = { viewModel.onOpenBasePicker(BasePickerTarget.TARGET) },
                                onSelectTargetPreset = { base -> viewModel.onSelectBase(BasePickerTarget.TARGET, base) },
                                onSwapBases = viewModel::onSwapBases,
                                onToggleEridianMode = viewModel::onToggleEridianMode,
                                onPaste = {
                                    val clip = clipboardManager.getText()?.text
                                    if (!clip.isNullOrBlank()) {
                                        viewModel.onPaste(clip)
                                    }
                                },
                                onReplay = viewModel::replayAnimation,
                                onCopy = {
                                    if (uiState.targetResultText.isNotEmpty()) {
                                        clipboardManager.setText(AnnotatedString(uiState.targetResultText))
                                        scope.launch {
                                            snackbarHostState.showSnackbar(copiedMessage)
                                        }
                                    }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        RadixKeypad(
                            sourceBase = uiState.sourceBase,
                            onDigitTap = viewModel::onDigitTap,
                            onBackspace = viewModel::onBackspace,
                            onClear = viewModel::onClear,
                            isSourceEridianInput = uiState.isSourceEridianInput,
                            onSelectSourceEridianInput = viewModel::onSetSourceEridianInput,
                            isQwertyBase36 = uiState.isQwertyBase36,
                            onToggleQwertyBase36 = viewModel::onToggleQwertyBase36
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
        BasePickerSheet(
            title = stringResource(R.string.choose_base_title),
            currentBase = currentBase,
            onSelectBase = { chosen -> viewModel.onSelectBase(pickerTarget, chosen) },
            onDismiss = viewModel::onDismissBasePicker
        )
    }
    if (uiState.showSpeedSheet) {
        SpeedOptionsSheet(
            speedConfig = uiState.speedConfig,
            canReplay = uiState.inputText.isNotEmpty(),
            onSelectSpeedPreset = viewModel::onSelectSpeedPreset,
            onSpeedProgressChange = viewModel::onSpeedProgressChange,
            onSelectDelayPreset = viewModel::onSelectDelayPreset,
            onDelayChange = viewModel::onDelayChange,
            onSpeedOrDelayChangeFinished = viewModel::onSpeedOrDelayChangeFinished,
            onReplay = viewModel::replayAnimation,
            onDismiss = viewModel::onDismissSpeedSheet
        )
    }
    if (uiState.showSettingsSheet) {
        SettingsSheet(
            useDynamicColor = uiState.useDynamicColor,
            onToggleDynamicColor = viewModel::onToggleDynamicColor,
            isQwertyBase36 = uiState.isQwertyBase36,
            onToggleQwertyBase36 = viewModel::onToggleQwertyBase36,
            onDismiss = viewModel::onDismissSettingsSheet
        )
    }
}

@Composable
private fun HeaderBar(
    onOpenSpeed: () -> Unit,
    onOpenSettings: () -> Unit
) {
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
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Rx",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onOpenSpeed,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extendedColors.cardBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("speed_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = stringResource(R.string.speed_label),
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.speed_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                onClick = onOpenSettings,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extendedColors.cardBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_button")
            ) {
                Box(
                    modifier = Modifier.padding(9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.settings_label),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConverterWorkspace(
    uiState: RadixUiState,
    onOpenSourcePicker: () -> Unit,
    onOpenTargetPicker: () -> Unit,
    onSelectTargetPreset: (Int) -> Unit,
    onSwapBases: () -> Unit,
    onToggleEridianMode: () -> Unit,
    onPaste: () -> Unit,
    onReplay: () -> Unit,
    onCopy: () -> Unit
) {
    val extendedColors = LocalRadixColors.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // SOURCE CARD
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extendedColors.cardBorder),
            tonalElevation = 1.dp,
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
                    BaseSelectorPill(
                        prefix = stringResource(R.string.source_base_label),
                        base = uiState.sourceBase,
                        onClick = onOpenSourcePicker,
                        modifier = Modifier.testTag("source_base_selector")
                    )

                    IconButton(
                        onClick = onPaste,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("paste_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = stringResource(R.string.paste_input),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Input Value Row (wraps cleanly for long multi-base values, matching output spacing)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_display")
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
                                text = stringResource(R.string.input_placeholder),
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
                            else -> 20.sp
                        }
                        val tileHorizontalPad = when {
                            uiState.inputText.length <= 10 -> 1.5.dp
                            else -> 0.5.dp
                        }
                        val caretHeight = when {
                            uiState.inputText.length <= 8 -> 32.dp
                            uiState.inputText.length <= 13 -> 26.dp
                            else -> 22.dp
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            uiState.inputText.forEach { ch ->
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = tileHorizontalPad)
                                        .padding(horizontal = 2.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (uiState.isSourceEridianActive && ch in '0'..'5') {
                                        EridianGlyph(
                                            digit = ch,
                                            color = extendedColors.lockedDigit,
                                            fontSize = inputSize
                                        )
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
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .padding(start = 3.dp)
                                    .width(2.5.dp)
                                    .height(caretHeight)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }

                val sourceHint = when {
                    uiState.isSourceEridianActive && uiState.inputText.isNotEmpty() ->
                        stringResource(R.string.human_base6_equivalent, uiState.inputText)
                    uiState.isSourceEridianActive ->
                        "${stringResource(R.string.digit_range_hint, BaseConverter.validDigitsHint(uiState.sourceBase))} • ${stringResource(R.string.eridian_mode_label)}"
                    else ->
                        stringResource(R.string.digit_range_hint, BaseConverter.validDigitsHint(uiState.sourceBase))
                }
                Text(
                    text = sourceHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // MIDDLE BRIDGE: SWAP + TARGET QUICK PRESETS
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = onSwapBases,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("swap_bases_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = stringResource(R.string.swap_bases)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(2, 6, 8, 10, 12, 16, 36).forEach { quickBase ->
                    val selected = uiState.targetBase == quickBase
                    Surface(
                        onClick = { onSelectTargetPreset(quickBase) },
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
                            .testTag("quick_target_base_$quickBase")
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

        // TARGET CARD (ANIMATED OUTPUT)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = if (uiState.isMorphing) 0.55f else 0.35f)
            ),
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
                    BaseSelectorPill(
                        prefix = stringResource(R.string.target_base_label),
                        base = uiState.targetBase,
                        onClick = onOpenTargetPicker,
                        isPrimaryAccent = true,
                        modifier = Modifier.testTag("target_base_selector")
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onReplay,
                            enabled = uiState.inputText.isNotEmpty(),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("replay_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = stringResource(R.string.replay_animation),
                                tint = if (uiState.inputText.isNotEmpty()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                }
                            )
                        }

                        IconButton(
                            onClick = onCopy,
                            enabled = uiState.targetResultText.isNotEmpty(),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("copy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.copy_result),
                                tint = if (uiState.targetResultText.isNotEmpty()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                }
                            )
                        }
                    }
                }

                // Animated Digit-by-Digit Output
                AnimatedMorphDigits(
                    displayedText = uiState.displayedOutputText,
                    activeMorphIndex = uiState.activeMorphIndex,
                    lockedDigitCount = uiState.lockedDigitCount,
                    isMorphing = uiState.isMorphing,
                    isEridianActive = uiState.isEridianActive,
                    eridianMask = uiState.displayedEridianMask
                )

                // Eridian Base-6 Toggle (visible only when converting to Base 6)
                AnimatedVisibility(visible = uiState.targetBase == 6) {
                    Surface(
                        onClick = onToggleEridianMode,
                        shape = RoundedCornerShape(12.dp),
                        color = if (uiState.isEridianMode) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (uiState.isEridianMode) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            } else {
                                extendedColors.cardBorder
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("eridian_mode_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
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
                                            color = if (uiState.isEridianMode) {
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
                                checked = uiState.isEridianMode,
                                onCheckedChange = { onToggleEridianMode() }
                            )
                        }
                    }
                }

                // Footer Status Line
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedVisibility(
                        visible = uiState.isMorphing && uiState.activeMorphIndex >= 0,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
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
                                text = stringResource(
                                    R.string.morphing_status,
                                    (uiState.activeMorphIndex + 1).coerceAtLeast(1),
                                    uiState.displayedOutputText.length.coerceAtLeast(1)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = extendedColors.morphGrey
                            )
                        }
                    }

                    if (!uiState.isMorphing) {
                        val subtitle = when {
                            uiState.targetResultText.isEmpty() ->
                                stringResource(
                                    R.string.digit_range_hint,
                                    BaseConverter.validDigitsHint(uiState.targetBase)
                                )
                            uiState.isEridianActive && uiState.sourceBase != 10 ->
                                "${stringResource(R.string.human_base6_equivalent, uiState.targetResultText)} • ${stringResource(R.string.decimal_equivalent, uiState.decimalEquivalent)}"
                            uiState.isEridianActive ->
                                stringResource(R.string.human_base6_equivalent, uiState.targetResultText)
                            uiState.sourceBase != 10 && uiState.targetBase != 10 ->
                                stringResource(R.string.decimal_equivalent, uiState.decimalEquivalent)
                            else ->
                                "${BaseConverter.baseName(uiState.sourceBase)} → ${BaseConverter.baseName(uiState.targetBase)}"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
    val containerColor = if (isPrimaryAccent) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    val contentColor = if (isPrimaryAccent) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "$prefix:",
                style = MaterialTheme.typography.labelMedium,
                color = contentColor.copy(alpha = 0.75f)
            )
            Text(
                text = "$base",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = contentColor
            )
            Text(
                text = BaseConverter.baseName(base),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = "Choose base",
                modifier = Modifier.size(18.dp),
                tint = contentColor
            )
        }
    }
}
