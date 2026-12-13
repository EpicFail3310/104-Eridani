package com.example.ui.components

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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.BaseConverter
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalRadixColors

private enum class KeypadPage {
    DIGITS,
    LETTERS
}

@Composable
fun RadixKeypad(
    sourceBase: Int,
    onDigitTap: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    var page by remember(sourceBase) {
        mutableStateOf(KeypadPage.DIGITS)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // For bases 17..36, offer a clean 0-9 / A-Z page toggle so every button stays >= 48dp
        if (sourceBase > 16) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PageTogglePill(
                    label = stringResource(R.string.key_group_digits),
                    selected = page == KeypadPage.DIGITS,
                    onClick = { page = KeypadPage.DIGITS },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("keypad_tab_digits")
                )
                PageTogglePill(
                    label = stringResource(R.string.key_group_letters),
                    selected = page == KeypadPage.LETTERS,
                    onClick = { page = KeypadPage.LETTERS },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("keypad_tab_letters")
                )
            }
        } else if (sourceBase > 10) {
            // For bases 11..16 (like Hex), show A..F strip directly above digits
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
                            .testTag("key_$ch")
                    )
                }
            }
        }

        if (sourceBase <= 16 || page == KeypadPage.DIGITS) {
            val digitRows = listOf(
                listOf('7', '8', '9'),
                listOf('4', '5', '6'),
                listOf('1', '2', '3')
            )
            digitRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { ch ->
                        DigitKey(
                            label = ch.toString(),
                            enabled = BaseConverter.isValidCharForBase(ch, sourceBase),
                            onClick = { onDigitTap(ch) },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("key_$ch")
                        )
                    }
                }
            }

            // Bottom row: CLR, 0, Backspace
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionKey(
                    label = stringResource(R.string.clear_input),
                    onClick = onClear,
                    isDestructive = true,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("key_clear")
                )
                DigitKey(
                    label = "0",
                    enabled = BaseConverter.isValidCharForBase('0', sourceBase),
                    onClick = { onDigitTap('0') },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("key_0")
                )
                BackspaceKey(
                    onClick = onBackspace,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("key_backspace")
                )
            }
        } else {
            // A-Z grid in 5 rows of 6 columns (last row has W, X, Y, Z, CLR, Backspace)
            val letterRows = listOf(
                listOf('A', 'B', 'C', 'D', 'E', 'F'),
                listOf('G', 'H', 'I', 'J', 'K', 'L'),
                listOf('M', 'N', 'O', 'P', 'Q', 'R'),
                listOf('S', 'T', 'U', 'V', 'W', 'X')
            )
            letterRows.forEach { row ->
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
                                .testTag("key_$ch")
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
                            .testTag("key_$ch")
                    )
                }
                Spacer(modifier = Modifier.weight(0.2f))
                ActionKey(
                    label = stringResource(R.string.clear_input),
                    onClick = onClear,
                    isDestructive = true,
                    modifier = Modifier
                        .weight(1.8f)
                        .height(48.dp)
                        .testTag("key_clear")
                )
                BackspaceKey(
                    onClick = onBackspace,
                    modifier = Modifier
                        .weight(1.8f)
                        .height(48.dp)
                        .testTag("key_backspace")
                )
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
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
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
private fun DigitKey(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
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
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
        },
        border = BorderStroke(
            1.dp,
            if (enabled) extendedColors.cardBorder else extendedColors.cardBorder.copy(alpha = 0.35f)
        ),
        tonalElevation = if (enabled) 2.dp else 0.dp,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                }
            )
        }
    }
}

@Composable
private fun ActionKey(
    label: String,
    onClick: () -> Unit,
    isDestructive: Boolean,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(14.dp),
        color = if (isDestructive) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isDestructive) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun BackspaceKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = stringResource(R.string.backspace),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
