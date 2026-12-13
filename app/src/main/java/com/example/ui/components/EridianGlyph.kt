package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.TextUnit

/**
 * Renders an Eridian base-6 numeral ('0'..'5') from Project Hail Mary:
 * 0 -> ℓ, 1 -> I, 2 -> V, 3 -> λ, 4 -> +, 5 -> V with a horizontal line
 * slightly below midpoint extending past both sides of the V.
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
    val glyphHeight = with(density) { (fontSize * 1.12f).toDp() }
    val glyphWidth = with(density) { (fontSize * 0.78f).toDp() }

    Canvas(
        modifier = modifier
            .size(width = glyphWidth, height = glyphHeight)
            .semantics { contentDescription = "Eridian $digit" }
    ) {
        val w = size.width
        val h = size.height
        val strokePx = (w * 0.125f * strokeScale).coerceAtLeast(2f)
        val strokeStyle = Stroke(
            width = strokePx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (digit) {
            '0' -> {
                // ℓ (looped script l)
                val path = Path().apply {
                    moveTo(0.20f * w, 0.60f * h)
                    cubicTo(
                        0.45f * w, 0.50f * h,
                        0.66f * w, 0.30f * h,
                        0.57f * w, 0.17f * h
                    )
                    cubicTo(
                        0.50f * w, 0.10f * h,
                        0.36f * w, 0.15f * h,
                        0.36f * w, 0.34f * h
                    )
                    lineTo(0.36f * w, 0.70f * h)
                    cubicTo(
                        0.36f * w, 0.85f * h,
                        0.56f * w, 0.87f * h,
                        0.78f * w, 0.72f * h
                    )
                }
                drawPath(path = path, color = color, style = strokeStyle)
            }

            '1' -> {
                // I (vertical bar with crisp serifs)
                drawLine(
                    color = color,
                    start = Offset(0.50f * w, 0.17f * h),
                    end = Offset(0.50f * w, 0.83f * h),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(0.32f * w, 0.17f * h),
                    end = Offset(0.68f * w, 0.17f * h),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(0.32f * w, 0.83f * h),
                    end = Offset(0.68f * w, 0.83f * h),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            '2' -> {
                // V
                val path = Path().apply {
                    moveTo(0.16f * w, 0.17f * h)
                    lineTo(0.50f * w, 0.83f * h)
                    lineTo(0.84f * w, 0.17f * h)
                }
                drawPath(path = path, color = color, style = strokeStyle)
            }

            '3' -> {
                // λ
                drawLine(
                    color = color,
                    start = Offset(0.24f * w, 0.17f * h),
                    end = Offset(0.80f * w, 0.83f * h),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(0.50f * w, 0.48f * h),
                    end = Offset(0.20f * w, 0.83f * h),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            '4' -> {
                // +
                drawLine(
                    color = color,
                    start = Offset(0.14f * w, 0.50f * h),
                    end = Offset(0.86f * w, 0.50f * h),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(0.50f * w, 0.19f * h),
                    end = Offset(0.50f * w, 0.81f * h),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            '5' -> {
                // V with a horizontal line slightly below the middle extending past both sides
                val vPath = Path().apply {
                    moveTo(0.18f * w, 0.17f * h)
                    lineTo(0.50f * w, 0.83f * h)
                    lineTo(0.82f * w, 0.17f * h)
                }
                drawPath(path = vPath, color = color, style = strokeStyle)

                val crossY = 0.59f * h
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
