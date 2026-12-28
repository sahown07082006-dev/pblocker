package com.rafi.pblocker.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafi.pblocker.ui.design.LocalTactilePalette
import com.rafi.pblocker.ui.design.rememberHapticEngine
import com.rafi.pblocker.ui.icons.TactileIcons
import kotlinx.coroutines.launch

/**
 * Blockit-style deliberate horizontal Slide-to-Start / Slide-to-Lock control.
 */
@Composable
fun TactileSliderButton(
    label: String,
    isLockedStyle: Boolean = false,
    onSlideComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val thumbWidthDp = 76.dp
    val padDp = 6.dp
    val thumbWidthPx = with(density) { thumbWidthDp.toPx() }
    val padPx = with(density) { padDp.toPx() }

    var trackWidthPx by remember { mutableIntStateOf(0) }
    val maxTravelPx = (trackWidthPx - thumbWidthPx - padPx * 2f).coerceAtLeast(1f)

    val offsetX = remember { Animatable(0f) }
    var latched by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(p.insetTrack)
            .border(1.dp, p.outline, RoundedCornerShape(22.dp))
            .onSizeChanged { trackWidthPx = it.width }
            .padding(padDp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.6.sp,
            color = p.textSecondary,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = 36.dp)
                .graphicsLayer {
                    val progress = (offsetX.value / maxTravelPx).coerceIn(0f, 1f)
                    alpha = (1f - progress * 1.5f).coerceIn(0f, 1f)
                }
        )

        Box(
            modifier = Modifier
                .width(thumbWidthDp)
                .height(54.dp)
                .graphicsLayer { translationX = offsetX.value }
                .clip(RoundedCornerShape(16.dp))
                .background(if (latched || isLockedStyle) p.orange else p.charcoal)
                .pointerInput(maxTravelPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { latched = false },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (offsetX.value + dragAmount).coerceIn(0f, maxTravelPx)
                            scope.launch { offsetX.snapTo(next) }
                            val progress = next / maxTravelPx
                            if (progress >= 0.82f && !latched) {
                                latched = true
                                haptic.latch()
                            }
                        },
                        onDragEnd = {
                            val ok = latched || (offsetX.value / maxTravelPx) >= 0.82f
                            scope.launch {
                                offsetX.animateTo(
                                    0f,
                                    spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                            if (ok) {
                                latched = false
                                onSlideComplete()
                            }
                        },
                        onDragCancel = {
                            latched = false
                            scope.launch { offsetX.animateTo(0f, spring()) }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isLockedStyle) TactileIcons.PadlockSolid else TactileIcons.PlaySolid,
                contentDescription = label,
                tint = p.onCharcoal,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
