package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import com.example.ui.theme.OxaniumFontFamily

/**
 * Renders an Eridian base-6 numeral ('0'..'5') from Project Hail Mary:
 * 0 -> ℓ, 1 -> | (vertical bar), 2 -> V, 3 -> λ, 4 -> +, 5 -> V with a
 * horizontal line slightly below midpoint extending past both sides of the V.
 *
 * Uses the exact tabular bounding dimensions of Oxanium digits at [fontSize]
 * so Eridian digits occupy the same space as human digits across input and output.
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
    val measuredSize = remember(fontSize, density, measureStyle) {
        textMeasurer.measure(text = "0", style = measureStyle).size
    }
    val glyphWidth = with(density) { measuredSize.width.toDp() }
    val glyphHeight = with(density) { measuredSize.height.toDp() }

    Canvas(
        modifier = modifier
            .size(width = glyphWidth, height = glyphHeight)
            .semantics { contentDescription = "Eridian $digit" }
    ) {
        val w = size.width
        val h = size.height
        val strokePx = (fontSize.toPx() * 0.095f * strokeScale).coerceAtLeast(1.8f)
        val strokeStyle = Stroke(
            width = strokePx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (digit) {
            '0' -> {
                // ℓ (looped script l)
                val path = Path().apply {
                    moveTo(0.16f * w, 0.58f * h)
                    cubicTo(
                        0.42f * w, 0.48f * h,
                        0.70f * w, 0.30f * h,
                        0.59f * w, 0.18f * h
                    )
                    cubicTo(
                        0.50f * w, 0.11f * h,
                        0.33f * w, 0.16f * h,
                        0.33f * w, 0.34f * h
                    )
                    lineTo(0.33f * w, 0.68f * h)
                    cubicTo(
                        0.33f * w, 0.82f * h,
                        0.56f * w, 0.84f * h,
                        0.84f * w, 0.70f * h
                    )
                }
                drawPath(path = path, color = color, style = strokeStyle)
            }

            '1' -> {
                // Straight vertical line
                drawLine(
                    color = color,
                    start = Offset(0.50f * w, 0.18f * h),
                    end = Offset(0.50f * w, 0.81f * h),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            '2' -> {
                // V
                val path = Path().apply {
                    moveTo(0.14f * w, 0.18f * h)
                    lineTo(0.50f * w, 0.81f * h)
                    lineTo(0.86f * w, 0.18f * h)
                }
                drawPath(path = path, color = color, style = strokeStyle)
            }

            '3' -> {
                // λ
                drawLine(
                    color = color,
                    start = Offset(0.22f * w, 0.18f * h),
                    end = Offset(0.82f * w, 0.81f * h),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(0.50f * w, 0.48f * h),
                    end = Offset(0.18f * w, 0.81f * h),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            '4' -> {
                // +
                drawLine(
                    color = color,
                    start = Offset(0.12f * w, 0.50f * h),
                    end = Offset(0.88f * w, 0.50f * h),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(0.50f * w, 0.21f * h),
                    end = Offset(0.50f * w, 0.79f * h),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            '5' -> {
                // V with a horizontal line slightly below the middle extending past both sides
                val vPath = Path().apply {
                    moveTo(0.16f * w, 0.18f * h)
                    lineTo(0.50f * w, 0.81f * h)
                    lineTo(0.84f * w, 0.18f * h)
                }
                drawPath(path = vPath, color = color, style = strokeStyle)

                val crossY = 0.58f * h
                drawLine(
                    color = color,
                    start = Offset(0.04f * w, crossY),
                    end = Offset(0.96f * w, crossY),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
