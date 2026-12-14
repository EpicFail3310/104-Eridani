package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalRadixColors
import com.example.ui.theme.OxaniumFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimatedMorphDigits(
    displayedText: String,
    activeMorphIndex: Int,
    lockedDigitCount: Int,
    isMorphing: Boolean,
    isEridianActive: Boolean = false,
    eridianMask: List<Boolean> = emptyList(),
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalRadixColors.current
    val placeholder = stringResource(R.string.input_placeholder)

    if (displayedText.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .testTag("output_display_empty"),
            contentAlignment = Alignment.CenterStart
        ) {
            if (isEridianActive) {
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
                    text = placeholder,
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
        }
        return
    }

    val fontSize = when {
        displayedText.length <= 8 -> 38.sp
        displayedText.length <= 13 -> 30.sp
        displayedText.length <= 18 -> 24.sp
        else -> 20.sp
    }

    val tileHorizontalPad = when {
        displayedText.length <= 10 -> 1.5.dp
        else -> 0.5.dp
    }

    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("output_display")
            .semantics { contentDescription = displayedText },
        horizontalArrangement = Arrangement.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        displayedText.forEachIndexed { index, ch ->
            val isLocked = !isMorphing || index < lockedDigitCount
            val isChanging = isMorphing && !isLocked && index == activeMorphIndex

            val digitColor by animateColorAsState(
                targetValue = when {
                    isLocked -> extendedColors.lockedDigit
                    isChanging -> extendedColors.activeMorphGrey
                    else -> extendedColors.morphGrey
                },
                animationSpec = tween(durationMillis = 60),
                label = "digitColor"
            )

            val slotBg by animateColorAsState(
                targetValue = if (isChanging) {
                    extendedColors.activeMorphGrey.copy(alpha = 0.12f)
                } else {
                    Color.Transparent
                },
                animationSpec = tween(durationMillis = 60),
                label = "slotBg"
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = tileHorizontalPad)
                    .clip(RoundedCornerShape(6.dp))
                    .background(slotBg)
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                val renderAsEridian = eridianMask.getOrElse(index) { isEridianActive }
                if (renderAsEridian && ch in '0'..'5') {
                    EridianGlyph(
                        digit = ch,
                        color = digitColor,
                        fontSize = fontSize,
                        strokeScale = if (isChanging) 1.12f else 1f
                    )
                } else {
                    Text(
                        text = ch.toString(),
                        fontFamily = OxaniumFontFamily,
                        fontSize = fontSize,
                        fontWeight = if (isChanging) FontWeight.Bold else FontWeight.SemiBold,
                        color = digitColor,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = OxaniumFontFamily,
                            fontSize = fontSize,
                            lineHeight = fontSize * 1.15f,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }
    }
}
