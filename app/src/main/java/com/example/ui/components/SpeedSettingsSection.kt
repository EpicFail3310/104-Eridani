package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DelayPreset
import com.example.domain.MorphSpeedConfig
import com.example.domain.SpeedPreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalRadixColors
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun SpeedSettingsSection(
    speedConfig: MorphSpeedConfig,
    canReplay: Boolean,
    onSelectSpeedPreset: (SpeedPreset) -> Unit,
    onSpeedProgressChange: (Float) -> Unit,
    onSelectDelayPreset: (DelayPreset) -> Unit,
    onDelayChange: (Long) -> Unit,
    onSpeedOrDelayChangeFinished: () -> Unit,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalRadixColors.current
    val activeSpeedPreset = speedConfig.activeSpeedPreset
    val activeDelayPreset = speedConfig.activeDelayPreset

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. CYCLING SPEED SECTION
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cycling_speed_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.cycling_speed_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${speedConfig.baseStepMs} ms",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            PresetChipGroup(
                items = SpeedPreset.entries.map { preset ->
                    val label = when (preset) {
                        SpeedPreset.SLOW -> stringResource(R.string.speed_slow)
                        SpeedPreset.FAST -> stringResource(R.string.speed_fast)
                        SpeedPreset.TURBO -> stringResource(R.string.speed_turbo)
                        SpeedPreset.HYPER -> stringResource(R.string.speed_hyper)
                    }
                    PresetChipItem(
                        label = label,
                        selected = activeSpeedPreset == preset,
                        testTag = "speed_preset_${preset.name.lowercase()}",
                        onClick = { onSelectSpeedPreset(preset) }
                    )
                },
                borderColor = extendedColors.cardBorder
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, extendedColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Slider(
                        value = speedConfig.clampedProgress,
                        onValueChange = onSpeedProgressChange,
                        onValueChangeFinished = onSpeedOrDelayChangeFinished,
                        valueRange = 0f..1f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("speed_slider")
                    )

                    val speedStops = listOf(
                        SpeedPreset.SLOW.progress to stringResource(R.string.speed_slow),
                        SpeedPreset.FAST.progress to stringResource(R.string.speed_fast),
                        SpeedPreset.TURBO.progress to stringResource(R.string.speed_turbo),
                        SpeedPreset.HYPER.progress to stringResource(R.string.speed_hyper)
                    )
                    SliderTickLabels(
                        stops = speedStops,
                        activeIndex = SpeedPreset.entries.indexOf(activeSpeedPreset)
                    )
                }
            }
        }

        HorizontalDivider(color = extendedColors.cardBorder.copy(alpha = 0.7f))

        // 2. DELAY AFTER INPUT SECTION
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.delay_after_input_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.delay_after_input_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${speedConfig.initialDelayMs} ms",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            PresetChipGroup(
                items = DelayPreset.entries.map { preset ->
                    val label = when (preset) {
                        DelayPreset.SHORT -> stringResource(R.string.delay_short)
                        DelayPreset.DEFAULT -> stringResource(R.string.delay_default)
                        DelayPreset.MEDIUM -> stringResource(R.string.delay_medium)
                        DelayPreset.LONG -> stringResource(R.string.delay_long)
                    }
                    PresetChipItem(
                        label = label,
                        selected = activeDelayPreset == preset,
                        testTag = "delay_preset_${preset.name.lowercase()}",
                        onClick = { onSelectDelayPreset(preset) }
                    )
                },
                borderColor = extendedColors.cardBorder
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, extendedColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Slider(
                        value = speedConfig.initialDelayMs.toFloat(),
                        onValueChange = { raw ->
                            val stepped = ((raw / 25f).roundToLong() * 25L)
                                .coerceIn(MorphSpeedConfig.MIN_DELAY_MS, MorphSpeedConfig.MAX_DELAY_MS)
                            onDelayChange(stepped)
                        },
                        onValueChangeFinished = onSpeedOrDelayChangeFinished,
                        valueRange = MorphSpeedConfig.MIN_DELAY_MS.toFloat()..MorphSpeedConfig.MAX_DELAY_MS.toFloat(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delay_slider")
                    )

                    val delaySpan = (MorphSpeedConfig.MAX_DELAY_MS - MorphSpeedConfig.MIN_DELAY_MS).toFloat()
                    val defaultFraction =
                        (DelayPreset.DEFAULT.delayMs - MorphSpeedConfig.MIN_DELAY_MS).toFloat() / delaySpan
                    val mediumFraction =
                        (DelayPreset.MEDIUM.delayMs - MorphSpeedConfig.MIN_DELAY_MS).toFloat() / delaySpan
                    val delayStops = listOf(
                        0f to "${DelayPreset.SHORT.delayMs} ms",
                        defaultFraction to "${DelayPreset.DEFAULT.delayMs} ms\n(${stringResource(R.string.delay_default)})",
                        mediumFraction to "${DelayPreset.MEDIUM.delayMs} ms",
                        1f to "${DelayPreset.LONG.delayMs} ms"
                    )
                    SliderTickLabels(
                        stops = delayStops,
                        activeIndex = DelayPreset.entries.indexOf(activeDelayPreset)
                    )
                }
            }
        }

        if (canReplay) {
            Surface(
                onClick = onReplay,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("speed_settings_replay_button")
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = stringResource(R.string.replay_animation),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
}

private data class PresetChipItem(
    val label: String,
    val selected: Boolean,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun PresetChipGroup(
    items: List<PresetChipItem>,
    borderColor: Color
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= 290.dp) {
            SlidingSegmentedBar(
                itemCount = items.size,
                selectedIndex = items.indexOfFirst { it.selected },
                onSelect = { idx -> items[idx].onClick() },
                height = 42.dp,
                cornerRadius = 12.dp,
                innerPadding = 3.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
                indicatorColor = MaterialTheme.colorScheme.primary,
                indicatorElevation = 1.5.dp,
                dividerColor = borderColor.copy(alpha = 0.45f),
                enforceMinTouchTarget = false,
                itemTestTag = { idx -> items[idx].testTag },
                itemContent = { idx, isSelected, contentColor ->
                    Text(
                        text = items[idx].label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = contentColor
                    )
                }
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { item ->
                            PresetChip(
                                label = item.label,
                                selected = item.selected,
                                onClick = item.onClick,
                                borderColor = borderColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else borderColor
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun SliderTickLabels(
    stops: List<Pair<Float, String>>,
    activeIndex: Int = -1,
    modifier: Modifier = Modifier
) {
    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            stops.forEachIndexed { index, (_, text) ->
                val isActive = index == activeIndex
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.sp),
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minWidth = 0)
        val placeables = measurables.map { it.measure(childConstraints) }
        val totalWidth = constraints.maxWidth
        val totalHeight = placeables.maxOfOrNull { it.height } ?: 0
        val trackInset = 8.dp.roundToPx().coerceAtMost(totalWidth / 4)
        val trackSpan = (totalWidth - trackInset * 2).coerceAtLeast(1)
        val minGap = 4.dp.roundToPx()

        layout(totalWidth, totalHeight) {
            var minX = 0
            placeables.forEachIndexed { index, placeable ->
                val fraction = stops[index].first.coerceIn(0f, 1f)
                val idealX = when {
                    fraction <= 0.001f -> 0
                    fraction >= 0.999f -> totalWidth - placeable.width
                    else -> {
                        val center = trackInset + (fraction * trackSpan).roundToInt()
                        center - placeable.width / 2
                    }
                }
                val maxX = (totalWidth - placeable.width).coerceAtLeast(0)
                val placedX = idealX.coerceIn(minX.coerceAtMost(maxX), maxX)
                placeable.placeRelative(x = placedX, y = 0)
                minX = placedX + placeable.width + minGap
            }
        }
    }
}
