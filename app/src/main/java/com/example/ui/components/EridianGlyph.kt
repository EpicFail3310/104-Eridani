package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OxaniumFontFamily

/**
 * Returns the exact bounding DpSize of a tabular Oxanium '0' at [fontSize]
 * so human and Eridian digit slots occupy identical space in FlowRow layouts.
 */
@Composable
fun rememberDigitSlotSize(fontSize: TextUnit): DpSize {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val measureStyle = MaterialTheme.typography.displaySmall.copy(
        fontFamily = OxaniumFontFamily,
        fontSize = fontSize,
        fontWeight = FontWeight.SemiBold,
        lineHeight = fontSize * 1.15f,
        fontFeatureSettings = "tnum"
    )
    val measuredSize = remember(fontSize, density, measureStyle) {
        textMeasurer.measure(text = "0", style = measureStyle).size
    }
    return with(density) { DpSize(measuredSize.width.toDp(), measuredSize.height.toDp()) }
}

/**
 * Renders an Eridian base-6 numeral ('0'..'5') from Project Hail Mary:
 * 0 -> ℓ, 1 -> ǀ (vertical bar), 2 -> V, 3 -> λ, 4 -> +, 5 -> ⩝.
 *
 * Uses the exact tabular bounding dimensions and cap-height/baseline of Oxanium
 * digits at [fontSize] so Eridian digits match human digits in both slot size
 * and visual glyph height.
 */
@Composable
fun EridianGlyph(
    digit: Char,
    color: Color,
    fontSize: TextUnit,
    strokeScale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val measureStyle = MaterialTheme.typography.displaySmall.copy(
        fontFamily = OxaniumFontFamily,
        fontSize = fontSize,
        fontWeight = FontWeight.SemiBold,
        lineHeight = fontSize * 1.15f,
        fontFeatureSettings = "tnum"
    )
    val zeroLayout = remember(fontSize, density, measureStyle) {
        textMeasurer.measure(text = "0", style = measureStyle)
    }
    val glyphWidth = with(density) { zeroLayout.size.width.toDp() }
    val glyphHeight = with(density) { zeroLayout.size.height.toDp() }

    Canvas(
        modifier = modifier
            .size(width = glyphWidth, height = glyphHeight)
            .semantics { contentDescription = "Eridian $digit" }
    ) {
        val strokePx = (fontSize.toPx() * 0.09f * strokeScale).coerceAtLeast(1.8f)
        drawEridianDigitAlignedToBaseline(
            digit = digit,
            cellLeft = 0f,
            cellTop = 0f,
            cellWidth = size.width,
            glyphWidth = size.width,
            baselineY = zeroLayout.firstBaseline,
            fontSizePx = fontSize.toPx(),
            color = color,
            strokePx = strokePx
        )
    }
}

private fun DrawScope.drawEridianDigitAlignedToBaseline(
    digit: Char,
    cellLeft: Float,
    cellTop: Float,
    cellWidth: Float,
    glyphWidth: Float,
    baselineY: Float,
    fontSizePx: Float,
    color: Color,
    strokePx: Float
) {
    // Match Oxanium's numeric cap-height (~70% of fontSize) sitting directly on firstBaseline.
    val inkHeight = fontSizePx * 0.70f
    // Inside drawEridianDigit, strokes span 0.18..0.81 (0.63) of box height around 0.495.
    val virtualBoxHeight = inkHeight / 0.63f
    val inkCenterY = cellTop + baselineY - inkHeight * 0.5f
    val virtualTop = inkCenterY - virtualBoxHeight * 0.495f
    val boxLeft = cellLeft + ((cellWidth - glyphWidth) / 2f).coerceAtLeast(0f)

    drawEridianDigit(
        digit = digit,
        topLeft = Offset(boxLeft, virtualTop),
        width = glyphWidth,
        height = virtualBoxHeight,
        color = color,
        strokePx = strokePx
    )
}

fun DrawScope.drawEridianDigit(
    digit: Char,
    topLeft: Offset,
    width: Float,
    height: Float,
    color: Color,
    strokePx: Float
) {
    val ox = topLeft.x
    val oy = topLeft.y
    val w = width
    val h = height
    val strokeStyle = Stroke(
        width = strokePx,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )

    when (digit) {
        '0' -> {
            // ℓ (looped script l)
            val path = Path().apply {
                moveTo(ox + 0.16f * w, oy + 0.58f * h)
                cubicTo(
                    ox + 0.42f * w, oy + 0.48f * h,
                    ox + 0.70f * w, oy + 0.30f * h,
                    ox + 0.59f * w, oy + 0.18f * h
                )
                cubicTo(
                    ox + 0.50f * w, oy + 0.11f * h,
                    ox + 0.33f * w, oy + 0.16f * h,
                    ox + 0.33f * w, oy + 0.34f * h
                )
                lineTo(ox + 0.33f * w, oy + 0.68f * h)
                cubicTo(
                    ox + 0.33f * w, oy + 0.82f * h,
                    ox + 0.56f * w, oy + 0.84f * h,
                    ox + 0.84f * w, oy + 0.70f * h
                )
            }
            drawPath(path = path, color = color, style = strokeStyle)
        }

        '1' -> {
            // Straight vertical line
            drawLine(
                color = color,
                start = Offset(ox + 0.50f * w, oy + 0.18f * h),
                end = Offset(ox + 0.50f * w, oy + 0.81f * h),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        '2' -> {
            // V
            val path = Path().apply {
                moveTo(ox + 0.14f * w, oy + 0.18f * h)
                lineTo(ox + 0.50f * w, oy + 0.81f * h)
                lineTo(ox + 0.86f * w, oy + 0.18f * h)
            }
            drawPath(path = path, color = color, style = strokeStyle)
        }

        '3' -> {
            // λ
            drawLine(
                color = color,
                start = Offset(ox + 0.22f * w, oy + 0.18f * h),
                end = Offset(ox + 0.82f * w, oy + 0.81f * h),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = Offset(ox + 0.50f * w, oy + 0.48f * h),
                end = Offset(ox + 0.18f * w, oy + 0.81f * h),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        '4' -> {
            // +
            drawLine(
                color = color,
                start = Offset(ox + 0.12f * w, oy + 0.50f * h),
                end = Offset(ox + 0.88f * w, oy + 0.50f * h),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = Offset(ox + 0.50f * w, oy + 0.21f * h),
                end = Offset(ox + 0.50f * w, oy + 0.79f * h),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        '5' -> {
            // V with a horizontal line slightly below the middle extending past both sides
            val vPath = Path().apply {
                moveTo(ox + 0.16f * w, oy + 0.18f * h)
                lineTo(ox + 0.50f * w, oy + 0.81f * h)
                lineTo(ox + 0.84f * w, oy + 0.18f * h)
            }
            drawPath(path = vPath, color = color, style = strokeStyle)

            val crossY = oy + 0.50f * h
            drawLine(
                color = color,
                start = Offset(ox + 0.04f * w, crossY),
                end = Offset(ox + 0.96f * w, crossY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun LongEridianGrid(
    text: String,
    fontSize: TextUnit,
    lockedColor: Color,
    morphColor: Color,
    activeColor: Color,
    activeBgColor: Color,
    isMorphing: Boolean = false,
    activeMorphIndex: Int = -1,
    lockedDigitCount: Int = text.length,
    isEridianActive: Boolean = true,
    eridianMask: List<Boolean> = emptyList(),
    showTrailingCaret: Boolean = false,
    caretColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val gridStyle: TextStyle = MaterialTheme.typography.displaySmall.copy(
        fontFamily = OxaniumFontFamily,
        fontSize = fontSize,
        fontWeight = FontWeight.SemiBold,
        lineHeight = fontSize * 1.18f,
        letterSpacing = 0.8.sp,
        fontFeatureSettings = "tnum"
    )
    val glyphOnlyStyle: TextStyle = gridStyle.copy(letterSpacing = 0.sp)

    val twoLineLayout = remember(fontSize, density, gridStyle) {
        textMeasurer.measure(text = "0\n0", style = gridStyle)
    }
    val twoCharLayout = remember(fontSize, density, gridStyle) {
        textMeasurer.measure(text = "00", style = gridStyle)
    }
    val singleZeroLayout = remember(fontSize, density, glyphOnlyStyle) {
        textMeasurer.measure(text = "0", style = glyphOnlyStyle)
    }
    val charPitchPx = remember(twoCharLayout, fontSize, density) {
        val measured = twoCharLayout.getHorizontalPosition(1, true) -
            twoCharLayout.getHorizontalPosition(0, true)
        val fallback = with(density) { (fontSize * 0.65f).toPx() + 0.8.sp.toPx() }
        measured.coerceAtLeast(fallback)
    }
    val digitGlyphWidthPx = remember(singleZeroLayout, charPitchPx) {
        singleZeroLayout.size.width.toFloat().coerceIn(1f, charPitchPx)
    }
    val linePitchPx = remember(twoLineLayout, fontSize, density) {
        val measured = twoLineLayout.getLineTop(1) - twoLineLayout.getLineTop(0)
        val fallback = with(density) { (fontSize * 1.18f).toPx() }
        measured.coerceAtLeast(fallback)
    }
    val singleLineHeightPx = remember(twoLineLayout, linePitchPx) {
        (twoLineLayout.getLineBottom(0) - twoLineLayout.getLineTop(0)).coerceAtLeast(linePitchPx)
    }
    val digitLayoutCache = remember(fontSize, density, glyphOnlyStyle) {
        mutableMapOf<Char, TextLayoutResult>()
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val horizontalInsetPx = with(density) { 3.dp.toPx() }
        val availableWidthPx = (constraints.maxWidth.toFloat() - horizontalInsetPx * 2f)
            .coerceAtLeast(charPitchPx)
        val cols = (availableWidthPx / charPitchPx).toInt().coerceAtLeast(1)
        val totalItems = text.length + if (showTrailingCaret) 1 else 0
        val rows = ((totalItems + cols - 1) / cols).coerceAtLeast(1)
        val totalHeightPx = if (rows == 1) {
            singleLineHeightPx
        } else {
            (rows - 1) * linePitchPx + singleLineHeightPx
        }
        val totalHeightDp = with(density) { totalHeightPx.toDp() }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 2.dp)
                .height(totalHeightDp)
        ) {
            val fontSizePx = fontSize.toPx()
            val baseStrokePx = (fontSizePx * 0.09f).coerceAtLeast(1.8f)
            val cornerRadius = CornerRadius(4.dp.toPx())
            val baselineOffset = singleZeroLayout.firstBaseline

            for (index in text.indices) {
                val ch = text[index]
                val col = index % cols
                val row = index / cols
                val x = col * charPitchPx
                val y = row * linePitchPx

                val isLocked = !isMorphing || index < lockedDigitCount
                val isChanging = isMorphing && !isLocked && index == activeMorphIndex
                val digitColor = when {
                    isLocked -> lockedColor
                    isChanging -> activeColor
                    else -> morphColor
                }

                if (isChanging) {
                    drawRoundRect(
                        color = activeBgColor,
                        topLeft = Offset(x, y),
                        size = Size(charPitchPx, singleLineHeightPx),
                        cornerRadius = cornerRadius
                    )
                }

                val renderAsEridian = eridianMask.getOrElse(index) { isEridianActive }
                if (renderAsEridian && ch in '0'..'5') {
                    drawEridianDigitAlignedToBaseline(
                        digit = ch,
                        cellLeft = x,
                        cellTop = y,
                        cellWidth = charPitchPx,
                        glyphWidth = digitGlyphWidthPx,
                        baselineY = baselineOffset,
                        fontSizePx = fontSizePx,
                        color = digitColor,
                        strokePx = if (isChanging) baseStrokePx * 1.12f else baseStrokePx
                    )
                } else {
                    val layout = digitLayoutCache.getOrPut(ch) {
                        textMeasurer.measure(text = ch.toString(), style = glyphOnlyStyle)
                    }
                    val drawX = x + ((charPitchPx - layout.size.width) / 2f).coerceAtLeast(0f)
                    drawText(
                        textLayoutResult = layout,
                        color = digitColor,
                        topLeft = Offset(drawX, y)
                    )
                }
            }

            if (showTrailingCaret) {
                val idx = text.length
                val col = idx % cols
                val row = idx / cols
                val caretWidth = 2.5.dp.toPx()
                val caretHeight = (fontSizePx * 0.95f).coerceAtMost(singleLineHeightPx * 0.82f)
                drawRoundRect(
                    color = caretColor,
                    topLeft = Offset(
                        x = col * charPitchPx + 2.dp.toPx(),
                        y = row * linePitchPx + (singleLineHeightPx - caretHeight) / 2f
                    ),
                    size = Size(caretWidth, caretHeight),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
            }
        }
    }
}

