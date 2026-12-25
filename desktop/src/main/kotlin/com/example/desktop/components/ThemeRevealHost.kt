package com.example.desktop.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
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
 * when switching between light/dark modes or color themes on Desktop.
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

@Composable
fun ThemeRevealHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val captureLayer = rememberGraphicsLayer()

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var lastTapPosition by remember { mutableStateOf<Offset?>(null) }

    var snapshotBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var revealOrigin by remember { mutableStateOf(Offset.Zero) }
    var isRevealing by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var revealToken by remember { mutableIntStateOf(0) }
    val revealProgress = remember { Animatable(0f) }

    val controller = remember(scope, captureLayer) {
        ThemeRevealController { applyChange ->
            val currentToken = ++revealToken
            val origin = lastTapPosition
                ?: Offset(containerSize.width / 2f, containerSize.height / 2f)

            activeJob?.cancel()
            activeJob = scope.launch {
                val captured = if (containerSize.width > 0 && containerSize.height > 0) {
                    runCatching { captureLayer.toImageBitmap() }.getOrNull()
                } else {
                    null
                }

                if (currentToken != revealToken) return@launch

                if (captured == null) {
                    applyChange()
                    return@launch
                }

                snapshotBitmap = captured
                revealOrigin = origin
                revealProgress.snapTo(0f)
                isRevealing = true

                // Ensure frozen old-theme snapshot renders on top before swapping live theme underneath
                withFrameNanos { }
                if (currentToken != revealToken) return@launch

                applyChange()

                // Wait one frame for the new theme to compose and lay out underneath
                withFrameNanos { }
                if (currentToken != revealToken) return@launch

                revealProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = THEME_REVEAL_DURATION_MS,
                        easing = ThemeRevealEasing
                    )
                )

                if (currentToken == revealToken) {
                    isRevealing = false
                    snapshotBitmap = null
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
                .drawWithContent {
                    captureLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(captureLayer)
                }
        ) {
            content()

            val snap = snapshotBitmap
            if (isRevealing && snap != null) {
                val progress = revealProgress.value
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                ) {
                    val w = size.width
                    val h = size.height
                    val dstSize = IntSize(
                        width = w.roundToInt().coerceAtLeast(1),
                        height = h.roundToInt().coerceAtLeast(1)
                    )
                    drawImage(
                        image = snap,
                        dstSize = dstSize
                    )

                    val ox = revealOrigin.x.coerceIn(0f, w)
                    val oy = revealOrigin.y.coerceIn(0f, h)
                    val farX = max(ox, w - ox)
                    val farY = max(oy, h - oy)
                    val maxRadius = hypot(farX, farY)
                    val feather = 26.dp.toPx()
                    val radius = (maxRadius + feather) * progress

                    if (radius > 1f) {
                        val innerStop = ((radius - feather) / radius).coerceIn(0f, 0.99f)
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
                            blendMode = BlendMode.DstOut
                        )
                    }
                }
            }
        }
    }
}
