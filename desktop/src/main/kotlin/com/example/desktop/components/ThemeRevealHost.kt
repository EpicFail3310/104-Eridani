package com.example.desktop.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.CompositingStrategy as LayerCompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max

/**
 * Triggers a Telegram-style expanding circular reveal transition from the last click point
 * when switching between light/dark modes or color themes on Desktop.
 *
 * Each running wave renders its outgoing theme live into a GraphicsLayer (sharing scroll
 * state with the active UI), so rapid switches overlap cleanly without stopping earlier
 * waves and scrolling stays in exact lockstep during the animation.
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

/**
 * `true` inside non-interactive outgoing theme reveal layers rendered behind the active UI.
 * Screens should skip global side effects (snackbars, window key handlers) when `true`.
 */
val LocalIsThemeRevealSnapshot = staticCompositionLocalOf { false }

class ThemeRevealScrollRegistry {
    private val states = HashMap<String, ScrollState>()

    fun getOrCreate(key: String): ScrollState =
        states.getOrPut(key) { ScrollState(0) }

    fun remove(key: String) {
        states.remove(key)
    }
}

val LocalThemeRevealScrollStates = staticCompositionLocalOf {
    ThemeRevealScrollRegistry()
}

@Composable
fun rememberRevealScrollState(key: String): ScrollState {
    val registry = LocalThemeRevealScrollStates.current
    val isSnapshot = LocalIsThemeRevealSnapshot.current
    val state = remember(registry, key) { registry.getOrCreate(key) }
    if (!isSnapshot) {
        DisposableEffect(registry, key) {
            onDispose { registry.remove(key) }
        }
    }
    return state
}

@Composable
fun Modifier.revealSyncedVerticalScroll(scrollState: ScrollState): Modifier {
    val isSnapshot = LocalIsThemeRevealSnapshot.current
    return if (isSnapshot) {
        this
            .clipToBounds()
            .layout { measurable, constraints ->
                val childConstraints = constraints.copy(maxHeight = Constraints.Infinity)
                val placeable = measurable.measure(childConstraints)
                val width = placeable.width.coerceIn(constraints.minWidth, constraints.maxWidth)
                val height = placeable.height.coerceIn(constraints.minHeight, constraints.maxHeight)
                layout(width, height) {
                    placeable.place(0, -scrollState.value)
                }
            }
    } else {
        this.verticalScroll(scrollState)
    }
}

private val ThemeRevealEasing = CubicBezierEasing(0.32f, 0.0f, 0.2f, 1.0f)
private const val THEME_REVEAL_DURATION_MS = 520
private const val MAX_ACTIVE_REVEALS = 4

private class LiveRevealWave<T>(
    val id: Long,
    val theme: T,
    val origin: Offset,
    val progress: Animatable<Float, AnimationVector1D> = Animatable(0f),
    var layer: GraphicsLayer? = null,
    var finished: Boolean = false,
    var animationJob: Job? = null
)

@Composable
fun <T> ThemeRevealHost(
    currentTheme: T,
    modifier: Modifier = Modifier,
    content: @Composable (theme: T) -> Unit
) {
    val scope = rememberCoroutineScope()
    val latestTheme by rememberUpdatedState(currentTheme)

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var lastTapPosition by remember { mutableStateOf<Offset?>(null) }

    val scrollRegistry = remember { ThemeRevealScrollRegistry() }
    val waves = remember { mutableStateListOf<LiveRevealWave<T>>() }
    val nextIdHolder = remember { longArrayOf(1L) }
    val saveLayerPaint = remember { Paint() }

    val pruneCompletedWaves: () -> Unit = remember {
        {
            while (waves.isNotEmpty() && waves.first().finished) {
                waves.removeAt(0)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            waves.forEach { it.animationJob?.cancel() }
            waves.clear()
        }
    }

    val controller = remember(scope) {
        ThemeRevealController { applyChange ->
            val origin = lastTapPosition
                ?: Offset(containerSize.width / 2f, containerSize.height / 2f)
            val outgoingTheme = latestTheme

            // Bound active live layers if someone clicks faster than ~8 themes/sec.
            while (waves.size >= MAX_ACTIVE_REVEALS) {
                val evicted = waves.removeAt(0)
                evicted.finished = true
                evicted.animationJob?.cancel()
            }

            val wave = LiveRevealWave(
                id = nextIdHolder[0]++,
                theme = outgoingTheme,
                origin = origin
            )
            waves.add(wave)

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

            applyChange()
        }
    }

    CompositionLocalProvider(
        LocalThemeRevealController provides controller,
        LocalThemeRevealScrollStates provides scrollRegistry
    ) {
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
            // 1. Outgoing theme waves sit behind the live UI so hit-testing always hits live content.
            //    Each wave records live draw commands (including current scroll position) into its layer.
            waves.forEach { wave ->
                key(wave.id) {
                    val layer = rememberGraphicsLayer()
                    SideEffect {
                        layer.compositingStrategy = LayerCompositingStrategy.Offscreen
                        wave.layer = layer
                    }
                    DisposableEffect(wave.id) {
                        onDispose {
                            if (wave.layer === layer) {
                                wave.layer = null
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                layer.record {
                                    this@drawWithContent.drawContent()
                                }
                                // Intentionally omitted from screen here; composited in the overlay Canvas.
                            }
                    ) {
                        CompositionLocalProvider(LocalIsThemeRevealSnapshot provides true) {
                            content(wave.theme)
                        }
                    }
                }
            }

            // 2. Live interactive app content in the newest theme.
            Box(modifier = Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalIsThemeRevealSnapshot provides false) {
                    content(currentTheme)
                }
            }

            // 3. Non-interactive overlay Canvas compositing all running live theme waves cleanly.
            if (waves.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                ) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f || waves.isEmpty()) return@Canvas

                    val baseLayer = waves[0].layer
                    if (baseLayer == null || baseLayer.size.width <= 0 || baseLayer.size.height <= 0) {
                        return@Canvas
                    }

                    val fullBounds = Rect(0f, 0f, w, h)
                    val feather = 26.dp.toPx()

                    baseLayer.blendMode = BlendMode.SrcOver
                    drawLayer(baseLayer)

                    for (i in 1 until waves.size) {
                        val prev = waves[i - 1]
                        val currLayer = waves[i].layer ?: continue
                        if (currLayer.size.width <= 0 || currLayer.size.height <= 0) continue

                        val prevProgress = prev.progress.value
                        if (prevProgress >= 1f) {
                            currLayer.blendMode = BlendMode.SrcOver
                            drawLayer(currLayer)
                        } else if (prevProgress > 0f) {
                            drawIntoCanvas { canvas ->
                                canvas.withSaveLayer(fullBounds, saveLayerPaint) {
                                    drawWaveMaskCircle(
                                        origin = prev.origin,
                                        progress = prevProgress,
                                        featherPx = feather,
                                        blendMode = BlendMode.SrcOver
                                    )
                                    currLayer.blendMode = BlendMode.SrcIn
                                    drawLayer(currLayer)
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
