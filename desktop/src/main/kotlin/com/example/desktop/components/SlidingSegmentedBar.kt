package com.example.desktop.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Horizontal segmented control with a liquid-elastic spring-animated sliding pill indicator.
 */
@Composable
fun SlidingSegmentedBar(
    itemCount: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 38.dp,
    cornerRadius: Dp = 11.dp,
    innerPadding: Dp = 3.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
    trackBorder: BorderStroke? = null,
    indicatorColor: Color = MaterialTheme.colorScheme.primary,
    indicatorElevation: Dp = 2.dp,
    dividerColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
    showDividers: Boolean = true,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    itemContent: @Composable (index: Int, isSelected: Boolean, contentColor: Color) -> Unit
) {
    if (itemCount <= 0) return

    val hasSelection = selectedIndex in 0 until itemCount
    var lastValidIndex by remember {
        mutableIntStateOf(if (hasSelection) selectedIndex else 0)
    }
    var previousIndex by remember {
        mutableIntStateOf(if (hasSelection) selectedIndex else 0)
    }

    val targetIndex = if (hasSelection) selectedIndex else lastValidIndex.coerceIn(0, itemCount - 1)
    val movingRight = targetIndex >= previousIndex

    LaunchedEffect(selectedIndex) {
        if (selectedIndex in 0 until itemCount) {
            previousIndex = lastValidIndex
            lastValidIndex = selectedIndex
        }
    }

    val pillCorner = (cornerRadius - innerPadding).coerceAtLeast(5.dp)
    val trackShape = RoundedCornerShape(cornerRadius)
    val pillShape = RoundedCornerShape(pillCorner)

    val indicatorAlpha by animateFloatAsState(
        targetValue = if (hasSelection) 1f else 0f,
        animationSpec = tween(durationMillis = if (hasSelection) 180 else 140),
        label = "slidingPillAlpha"
    )
    val indicatorScale by animateFloatAsState(
        targetValue = if (hasSelection) 1f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slidingPillScale"
    )

    val leadingSpring = spring<Dp>(
        dampingRatio = if (movingRight) 0.78f else 0.68f,
        stiffness = if (movingRight) Spring.StiffnessMediumLow else Spring.StiffnessMedium
    )
    val trailingSpring = spring<Dp>(
        dampingRatio = if (movingRight) 0.68f else 0.78f,
        stiffness = if (movingRight) Spring.StiffnessMedium else Spring.StiffnessMediumLow
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(trackShape)
            .background(trackColor)
            .then(
                if (trackBorder != null) {
                    Modifier.border(trackBorder, trackShape)
                } else {
                    Modifier
                }
            )
            .padding(innerPadding)
    ) {
        val segmentWidth = maxWidth / itemCount
        val targetStart = segmentWidth * targetIndex
        val targetEnd = targetStart + segmentWidth

        val animatedStart by animateDpAsState(
            targetValue = targetStart,
            animationSpec = leadingSpring,
            label = "slidingPillStart"
        )
        val animatedEnd by animateDpAsState(
            targetValue = targetEnd,
            animationSpec = trailingSpring,
            label = "slidingPillEnd"
        )

        val pillLeft = minOf(animatedStart, animatedEnd)
        val pillWidth = (maxOf(animatedStart, animatedEnd) - pillLeft).coerceAtLeast(segmentWidth * 0.65f)

        if (showDividers && itemCount > 1) {
            for (i in 1 until itemCount) {
                val dividerVisible = !hasSelection || (selectedIndex != i && selectedIndex != i - 1)
                val dividerAlpha by animateFloatAsState(
                    targetValue = if (dividerVisible) 1f else 0f,
                    animationSpec = tween(durationMillis = 150),
                    label = "dividerAlpha_$i"
                )
                if (dividerAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = segmentWidth * i - 0.5.dp)
                            .width(1.dp)
                            .fillMaxHeight(0.42f)
                            .graphicsLayer { alpha = dividerAlpha }
                            .background(dividerColor)
                    )
                }
            }
        }

        if (indicatorAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .offset(x = pillLeft)
                    .width(pillWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        alpha = indicatorAlpha
                        scaleX = indicatorScale
                        scaleY = indicatorScale
                    }
                    .then(
                        if (indicatorElevation > 0.dp && indicatorAlpha > 0.5f) {
                            Modifier.shadow(
                                elevation = indicatorElevation,
                                shape = pillShape,
                                clip = false
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(pillShape)
                    .background(indicatorColor)
            )
        }

        Row(modifier = Modifier.fillMaxSize()) {
            for (index in 0 until itemCount) {
                val isSelected = index == selectedIndex
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                    animationSpec = tween(durationMillis = 180),
                    label = "segmentContentColor_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onSelect(index)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    itemContent(index, isSelected, contentColor)
                }
            }
        }
    }
}
