package com.example.desktop.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.desktop.theme.JetBrainsMonoFontFamily
import com.example.desktop.theme.LocalRadixColors
import com.example.domain.BaseConverter

private enum class KeypadPage {
    DIGITS,
    LETTERS,
    QWERTY
}

@Composable
fun RadixKeypad(
    sourceBase: Int,
    onDigitTap: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    isSourceEridianInput: Boolean = false,
    onSelectSourceEridianInput: (Boolean) -> Unit = {},
    isQwertyBase36: Boolean = true,
    onSetQwertyBase36: (Boolean) -> Unit = {}
) {
    var page by remember(sourceBase) {
        mutableStateOf(
            if (sourceBase == BaseConverter.MAX_BASE && isQwertyBase36) {
                KeypadPage.QWERTY
            } else {
                KeypadPage.DIGITS
            }
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (sourceBase == 6) {
            val labels = listOf("0–5", "Eridian")
            SlidingSegmentedBar(
                itemCount = 2,
                selectedIndex = if (isSourceEridianInput) 1 else 0,
                onSelect = { idx -> onSelectSourceEridianInput(idx == 1) },
                height = 38.dp,
                cornerRadius = 11.dp,
                innerPadding = 3.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                indicatorElevation = 1.dp,
                showDividers = false,
                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) { idx, isSelected, contentColor ->
                Text(
                    text = labels[idx],
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = contentColor
                )
            }
        } else if (sourceBase > 16) {
            val pages = buildList {
                add(KeypadPage.DIGITS to "0–9")
                add(KeypadPage.LETTERS to "A–Z")
                if (sourceBase == BaseConverter.MAX_BASE) {
                    add(KeypadPage.QWERTY to "QWERTY")
                }
            }
            SlidingSegmentedBar(
                itemCount = pages.size,
                selectedIndex = pages.indexOfFirst { it.first == page }.coerceAtLeast(0),
                onSelect = { idx ->
                    val chosen = pages[idx].first
                    page = chosen
                    val wantQwerty = chosen == KeypadPage.QWERTY
                    if (isQwertyBase36 != wantQwerty) onSetQwertyBase36(wantQwerty)
                },
                height = 38.dp,
                cornerRadius = 11.dp,
                innerPadding = 3.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                indicatorElevation = 1.dp,
                dividerColor = LocalRadixColors.current.cardBorder.copy(alpha = 0.7f),
                showDividers = true,
                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) { idx, isSelected, contentColor ->
                Text(
                    text = pages[idx].second,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = contentColor
                )
            }
        } else if (sourceBase > 10) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf('A', 'B', 'C', 'D', 'E', 'F').forEach { ch ->
                    DigitKey(
                        label = ch.toString(),
                        enabled = BaseConverter.isValidCharForBase(ch, sourceBase),
                        onClick = { onDigitTap(ch) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    )
                }
            }
        }

        when {
            sourceBase == 6 && isSourceEridianInput -> {
                listOf(listOf('5', '4', '3'), listOf('2', '1', '0')).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { ch ->
                            EridianDigitKey(
                                digit = ch,
                                onClick = { onDigitTap(ch) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActionKey(
                        label = "Clear",
                        onClick = onClear,
                        isDestructive = true,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    )
                    BackspaceKey(
                        onClick = onBackspace,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    )
                }
            }

            sourceBase == BaseConverter.MAX_BASE && page == KeypadPage.QWERTY -> {
                val numberRow = listOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '0')
                val topLetterRow = listOf('Q', 'W', 'E', 'R', 'T', 'Y', 'U', 'I', 'O', 'P')
                val midLetterRow = listOf('A', 'S', 'D', 'F', 'G', 'H', 'J', 'K', 'L')
                val bottomLetterRow = listOf('Z', 'X', 'C', 'V', 'B', 'N', 'M')

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    numberRow.forEach { ch ->
                        QwertyDigitKey(ch.toString(), { onDigitTap(ch) }, Modifier.weight(1f).height(46.dp))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    topLetterRow.forEach { ch ->
                        QwertyDigitKey(ch.toString(), { onDigitTap(ch) }, Modifier.weight(1f).height(46.dp))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Spacer(Modifier.weight(0.45f))
                    midLetterRow.forEach { ch ->
                        QwertyDigitKey(ch.toString(), { onDigitTap(ch) }, Modifier.weight(1f).height(46.dp))
                    }
                    Spacer(Modifier.weight(0.45f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    QwertyActionKey("CLR", onClear, true, Modifier.weight(1.45f).height(46.dp))
                    bottomLetterRow.forEach { ch ->
                        QwertyDigitKey(ch.toString(), { onDigitTap(ch) }, Modifier.weight(1f).height(46.dp))
                    }
                    QwertyBackspaceKey(onBackspace, Modifier.weight(1.45f).height(46.dp))
                }
            }

            sourceBase <= 16 || page == KeypadPage.DIGITS -> {
                listOf(
                    listOf('7', '8', '9'),
                    listOf('4', '5', '6'),
                    listOf('1', '2', '3')
                ).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { ch ->
                            DigitKey(
                                label = ch.toString(),
                                enabled = BaseConverter.isValidCharForBase(ch, sourceBase),
                                onClick = { onDigitTap(ch) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActionKey(
                        label = "Clear",
                        onClick = onClear,
                        isDestructive = true,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    )
                    DigitKey(
                        label = "0",
                        enabled = BaseConverter.isValidCharForBase('0', sourceBase),
                        onClick = { onDigitTap('0') },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    )
                    BackspaceKey(
                        onClick = onBackspace,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    )
                }
            }

            else -> {
                listOf(
                    listOf('A', 'B', 'C', 'D', 'E', 'F'),
                    listOf('G', 'H', 'I', 'J', 'K', 'L'),
                    listOf('M', 'N', 'O', 'P', 'Q', 'R'),
                    listOf('S', 'T', 'U', 'V', 'W', 'X')
                ).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { ch ->
                            DigitKey(
                                label = ch.toString(),
                                enabled = BaseConverter.isValidCharForBase(ch, sourceBase),
                                onClick = { onDigitTap(ch) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf('Y', 'Z').forEach { ch ->
                        DigitKey(
                            label = ch.toString(),
                            enabled = BaseConverter.isValidCharForBase(ch, sourceBase),
                            onClick = { onDigitTap(ch) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        )
                    }
                    Spacer(Modifier.weight(0.2f))
                    ActionKey("Clear", onClear, true, Modifier.weight(1.8f).height(48.dp))
                    BackspaceKey(onBackspace, Modifier.weight(1.8f).height(48.dp))
                }
            }
        }
    }
}

@Composable
private fun PageTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalRadixColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else extendedColors.cardBorder
        ),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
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

@Composable
private fun EridianDigitKey(digit: Char, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val extendedColors = LocalRadixColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            EridianGlyph(digit = digit, color = MaterialTheme.colorScheme.onSurface, fontSize = 24.sp)
        }
    }
}

@Composable
private fun DigitKey(label: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val extendedColors = LocalRadixColors.current
    Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, if (enabled) extendedColors.cardBorder else extendedColors.cardBorder.copy(alpha = 0.35f)),
        tonalElevation = if (enabled) 2.dp else 0.dp,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
            )
        }
    }
}

@Composable
private fun QwertyDigitKey(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val extendedColors = LocalRadixColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun QwertyActionKey(label: String, onClick: () -> Unit, isDestructive: Boolean, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isDestructive) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isDestructive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QwertyBackspaceKey(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun ActionKey(label: String, onClick: () -> Unit, isDestructive: Boolean, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isDestructive) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isDestructive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BackspaceKey(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
