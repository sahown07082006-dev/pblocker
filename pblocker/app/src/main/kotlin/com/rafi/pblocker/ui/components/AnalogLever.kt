package com.rafi.pblocker.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rafi.pblocker.ui.design.LocalTactilePalette
import com.rafi.pblocker.ui.design.TactileMetrics
import com.rafi.pblocker.ui.design.rememberHapticEngine
import com.rafi.pblocker.ui.icons.TactileIcons
import kotlinx.coroutines.launch

/**
 * Blockit-style pull-down analog mechanical lever.
 * Uses RenderThread graphicsLayer translation for 120fps drag performance.
 */
@Composable
fun AnalogLever(
    onPullComplete: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 216.dp,
    width: Dp = 94.dp
) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val handleSizeDp = 74.dp
    val padDp = 10.dp
    val handlePx = with(density) { handleSizeDp.toPx() }
    val padPx = with(density) { padDp.toPx() }

    var trackHeightPx by remember { mutableIntStateOf(0) }
    val maxTravelPx = (trackHeightPx - handlePx - padPx * 2f).coerceAtLeast(1f)

    val offsetY = remember { Animatable(0f) }
    var triggeredThisPull by remember { mutableStateOf(false) }
    var lastDetentBucket by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(TactileMetrics.CardRadius)
            .background(p.insetTrack)
            .border(1.dp, p.outline, TactileMetrics.CardRadius)
            .onSizeChanged { trackHeightPx = it.height }
            .padding(padDp),
        contentAlignment = Alignment.TopCenter
    ) {
        // Dotted vertical rail + bottom stop indicator
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val dotRadius = 2.dp.toPx()
            val startY = handlePx * 0.65f
            val endY = size.height - 16.dp.toPx()
            var y = startY
            val step = 12.dp.toPx()
            while (y < endY) {
                drawCircle(
                    color = p.textMuted.copy(alpha = 0.45f),
                    radius = dotRadius,
                    center = Offset(cx, y)
                )
                y += step
            }
            // Bottom slot bar
            val barW = 18.dp.toPx()
            drawLine(
                color = if (triggeredThisPull) p.orange else p.textMuted.copy(alpha = 0.6f),
                start = Offset(cx - barW / 2f, size.height - 6.dp.toPx()),
                end = Offset(cx + barW / 2f, size.height - 6.dp.toPx()),
                strokeWidth = 3.dp.toPx()
            )
        }

        // Tactile handle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(handleSizeDp)
                .graphicsLayer { translationY = offsetY.value }
                .clip(RoundedCornerShape(18.dp))
                .background(if (triggeredThisPull) p.orange else p.charcoal)
                .pointerInput(maxTravelPx) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            triggeredThisPull = false
                            lastDetentBucket = 0
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (offsetY.value + dragAmount).coerceIn(0f, maxTravelPx)
                            scope.launch { offsetY.snapTo(next) }

                            val progress = next / maxTravelPx
                            val bucket = (progress * 5f).toInt()
                            if (bucket != lastDetentBucket) {
                                lastDetentBucket = bucket
                                haptic.tick()
                            }
                            if (progress >= 0.82f && !triggeredThisPull) {
                                triggeredThisPull = true
                                haptic.latch()
                            }
                        },
                        onDragEnd = {
                            val shouldComplete = triggeredThisPull || (offsetY.value / maxTravelPx) >= 0.82f
                            scope.launch {
                                offsetY.animateTo(
                                    0f,
                                    spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                            if (shouldComplete) {
                                triggeredThisPull = false
                                onPullComplete()
                            }
                        },
                        onDragCancel = {
                            triggeredThisPull = false
                            scope.launch { offsetY.animateTo(0f, spring()) }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = TactileIcons.GripLines,
                contentDescription = "Pull lever",
                tint = p.onCharcoal,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}
