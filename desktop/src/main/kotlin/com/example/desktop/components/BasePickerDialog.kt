package com.example.desktop.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.desktop.theme.JetBrainsMonoFontFamily
import com.example.desktop.theme.LocalRadixColors
import com.example.domain.BaseConverter
import kotlin.math.roundToInt

private val PICKER_PRESET_BASES = listOf(2, 6, 8, 10, 12, 16, 36)

@Composable
fun BasePickerDialog(
    title: String,
    currentBase: Int,
    onSelectBase: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var pendingBase by remember(currentBase) { mutableIntStateOf(currentBase) }
    val extendedColors = LocalRadixColors.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extendedColors.cardBorder),
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Cohesive Slider + Standard Bases block with ONE shared confirm button
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                    border = BorderStroke(1.dp, extendedColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Base $pendingBase • ${BaseConverter.baseName(pendingBase)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Digits: ${BaseConverter.validDigitsHint(pendingBase)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { if (pendingBase > BaseConverter.MIN_BASE) pendingBase-- },
                                enabled = pendingBase > BaseConverter.MIN_BASE,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease base", modifier = Modifier.size(18.dp))
                            }
                            FilledTonalIconButton(
                                onClick = { if (pendingBase < BaseConverter.MAX_BASE) pendingBase++ },
                                enabled = pendingBase < BaseConverter.MAX_BASE,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase base", modifier = Modifier.size(18.dp))
                            }
                        }

                        Slider(
                            value = pendingBase.toFloat(),
                            onValueChange = { pendingBase = it.roundToInt().coerceIn(2, 36) },
                            valueRange = BaseConverter.MIN_BASE.toFloat()..BaseConverter.MAX_BASE.toFloat(),
                            steps = BaseConverter.MAX_BASE - BaseConverter.MIN_BASE - 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                        )

                        // Standard Presets synced with pendingBase
                        SlidingSegmentedBar(
                            itemCount = PICKER_PRESET_BASES.size,
                            selectedIndex = PICKER_PRESET_BASES.indexOf(pendingBase),
                            onSelect = { idx -> pendingBase = PICKER_PRESET_BASES[idx] },
                            height = 42.dp,
                            cornerRadius = 11.dp,
                            innerPadding = 3.dp,
                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                            indicatorColor = MaterialTheme.colorScheme.primary,
                            indicatorElevation = 2.dp,
                            dividerColor = extendedColors.cardBorder.copy(alpha = 0.55f)
                        ) { idx, _, contentColor ->
                            val base = PICKER_PRESET_BASES[idx]
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = base.toString(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 13.sp,
                                    color = contentColor
                                )
                                Text(
                                    text = BaseConverter.baseShortTag(base),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    lineHeight = 10.sp,
                                    color = contentColor.copy(alpha = 0.85f)
                                )
                            }
                        }

                        // Shared Confirm Button
                        Surface(
                            onClick = { onSelectBase(pendingBase) },
                            shape = RoundedCornerShape(11.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Use Base $pendingBase",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }

                // Direct All Bases 2-36 Grid (7x5 — instant apply on tap!)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "All Bases (2–36)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val rows = (BaseConverter.MIN_BASE..BaseConverter.MAX_BASE).toList().chunked(7)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        rows.forEach { rowBases ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rowBases.forEach { base ->
                                    val selected = base == pendingBase
                                    val bgColor by animateColorAsState(
                                        targetValue = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        animationSpec = tween(durationMillis = 140),
                                        label = "gridBaseBg_$base"
                                    )
                                    val textColor by animateColorAsState(
                                        targetValue = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        animationSpec = tween(durationMillis = 140),
                                        label = "gridBaseText_$base"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(bgColor)
                                            .clickable { onSelectBase(base) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = base.toString(),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            textAlign = TextAlign.Center,
                                            color = textColor
                                        )
                                    }
                                }
                                repeat(7 - rowBases.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
