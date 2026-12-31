package com.example.desktop.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Triggers a Telegram-style expanding circular reveal transition from the last click point
 * when switching between light/dark modes or color themes on Desktop. Rapid switches layer new
 * circular waves cleanly over running ones without stopping or snapping earlier waves.
 */
class ThemeRevealController internal constructor(
    private val onTrigger: (applyChange: () -> Unit) -> Unit
) {
    fun triggerReveal(applyChange: () -> Unit) {
        onTrigger(applyChange)
    }
}

val LocalThemeRevealController = staticCompositionLocalOf {
    ThemeRevealController { applyChange -> applyChange() }
}

private val ThemeRevealEasing = CubicBezierEasing(0.32f, 0.0f, 0.2f, 1.0f)
private const val THEME_REVEAL_DURATION_MS = 520
private const val MAX_ACTIVE_REVEALS = 6

private class PendingReveal(
    val origin: Offset,
    val applyChange: () -> Unit
)

private class RevealWave(
    val snapshot: ImageBitmap,
    val origin: Offset,
    val progress: Animatable<Float, AnimationVector1D> = Animatable(0f),
    var finished: Boolean = false,
    var animationJob: Job? = null
)

private class DrawRevisionHolder(var value: Int = 0)

@Composable
fun ThemeRevealHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val captureLayer = rememberGraphicsLayer()

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var lastTapPosition by remember { mutableStateOf<Offset?>(null) }

    val waves = remember { mutableStateListOf<RevealWave>() }
    val pendingQueue = remember { ArrayDeque<PendingReveal>() }
    val queueJobHolder = remember { arrayOfNulls<Job>(1) }
    val drawRevision = remember { DrawRevisionHolder() }
    val saveLayerPaint = remember { Paint() }

    DisposableEffect(Unit) {
        onDispose {
            waves.forEach { it.animationJob?.cancel() }
            waves.clear()
            while (pendingQueue.isNotEmpty()) {
                pendingQueue.removeFirst().applyChange()
            }
        }
    }

    val pruneCompletedWaves: () -> Unit = remember {
        {
            while (waves.isNotEmpty() && waves.first().finished) {
                waves.removeAt(0)
            }
        }
    }

    val controller = remember(scope, captureLayer) {
        ThemeRevealController { applyChange ->
            val origin = lastTapPosition
                ?: Offset(containerSize.width / 2f, containerSize.height / 2f)
            pendingQueue.addLast(PendingReveal(origin, applyChange))

            if (queueJobHolder[0]?.isActive == true) {
                return@ThemeRevealController
            }

            queueJobHolder[0] = scope.launch {
                try {
                    while (pendingQueue.isNotEmpty()) {
                        val item = pendingQueue.removeFirst()
                        val captured = if (containerSize.width > 0 && containerSize.height > 0) {
                            runCatching { captureLayer.toImageBitmap() }
                                .getOrNull()
                                ?.takeIf { it.width > 0 && it.height > 0 }
                        } else {
                            null
                        }

                        if (captured == null) {
                            item.applyChange()
                            continue
                        }

                        val wave = RevealWave(snapshot = captured, origin = item.origin)
                        var applied = false
                        try {
                            // Keep memory bounded if someone clicks faster than ~12 themes/sec.
                            while (waves.size >= MAX_ACTIVE_REVEALS) {
                                val evicted = waves.removeAt(0)
                                evicted.finished = true
                                evicted.animationJob?.cancel()
                            }
                            waves.add(wave)

                            // Let the frozen snapshot render on top before swapping live content.
                            withFrameNanos { }

                            val revisionBeforeApply = drawRevision.value
                            applied = true
                            item.applyChange()

                            // Wait for the new theme to compose and draw into captureLayer so
                            // both this wave's reveal and any queued follow-up capture see it.
                            withFrameNanos { }
                            if (drawRevision.value == revisionBeforeApply) {
                                withFrameNanos { }
                            }

                            // Launch the wave independently so queued switches start right away
                            // without cancelling or pausing any earlier wave.
                            wave.animationJob = scope.launch {
                                try {
                                    wave.progress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(
                                            durationMillis = THEME_REVEAL_DURATION_MS,
                                            easing = ThemeRevealEasing
                                        )
                                    )
                                } finally {
                                    wave.finished = true
                                    pruneCompletedWaves()
                                }
                            }
                        } finally {
                            if (!applied) {
                                item.applyChange()
                                wave.finished = true
                                pruneCompletedWaves()
                            }
                        }
                    }
                } finally {
                    while (pendingQueue.isNotEmpty()) {
                        pendingQueue.removeFirst().applyChange()
                    }
                    queueJobHolder[0] = null
                }
            }
        }
    }

    CompositionLocalProvider(LocalThemeRevealController provides controller) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { containerSize = it }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val down = event.changes.firstOrNull { it.changedToDown() }
                            if (down != null) {
                                lastTapPosition = down.position
                            }
                        }
                    }
                }
        ) {
            // Capture ONLY live app content, never the reveal overlay Canvas above it.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        captureLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawRevision.value++
                        drawLayer(captureLayer)
                    }
            ) {
                content()
            }

            if (waves.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                ) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f || waves.isEmpty()) return@Canvas

                    val dstSize = IntSize(
                        width = w.roundToInt().coerceAtLeast(1),
                        height = h.roundToInt().coerceAtLeast(1)
                    )
                    val fullBounds = Rect(0f, 0f, w, h)
                    val feather = 26.dp.toPx()

                    // Layer 0 is the oldest captured theme; each subsequent wave paints its
                    // captured theme inside the previous wave's expanding circle using SrcIn.
                    drawImage(
                        image = waves[0].snapshot,
                        dstSize = dstSize
                    )

                    for (i in 1 until waves.size) {
                        val prev = waves[i - 1]
                        val curr = waves[i]
                        val prevProgress = prev.progress.value
                        if (prevProgress >= 1f) {
                            drawImage(
                                image = curr.snapshot,
                                dstSize = dstSize
                            )
                        } else if (prevProgress > 0f) {
                            drawIntoCanvas { canvas ->
                                canvas.withSaveLayer(fullBounds, saveLayerPaint) {
                                    drawWaveMaskCircle(
                                        origin = prev.origin,
                                        progress = prevProgress,
                                        featherPx = feather,
                                        blendMode = BlendMode.SrcOver
                                    )
                                    drawImage(
                                        image = curr.snapshot,
                                        dstSize = dstSize,
                                        blendMode = BlendMode.SrcIn
                                    )
                                }
                            }
                        }
                    }

                    // Punch out the newest wave's circle so the live newest theme shines cleanly
                    // through every running wave below with zero intermediate bleed.
                    val newest = waves.last()
                    val newestProgress = newest.progress.value
                    if (newestProgress > 0f) {
                        drawWaveMaskCircle(
                            origin = newest.origin,
                            progress = newestProgress,
                            featherPx = feather,
                            blendMode = BlendMode.DstOut
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawWaveMaskCircle(
    origin: Offset,
    progress: Float,
    featherPx: Float,
    blendMode: BlendMode
) {
    val w = size.width
    val h = size.height
    val ox = origin.x.coerceIn(0f, w)
    val oy = origin.y.coerceIn(0f, h)
    val farX = max(ox, w - ox)
    val farY = max(oy, h - oy)
    val maxRadius = hypot(farX, farY)
    val radius = (maxRadius + featherPx) * progress

    if (radius > 1f) {
        val innerStop = ((radius - featherPx) / radius).coerceIn(0f, 0.99f)
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color.Black,
                innerStop to Color.Black,
                1f to Color.Transparent,
                center = Offset(ox, oy),
                radius = radius
            ),
            radius = radius,
            center = Offset(ox, oy),
            blendMode = blendMode
        )
    }
}
