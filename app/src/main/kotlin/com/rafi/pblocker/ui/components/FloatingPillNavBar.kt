package com.rafi.pblocker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.rafi.pblocker.ui.design.LocalTactilePalette
import com.rafi.pblocker.ui.design.TactileMetrics
import com.rafi.pblocker.ui.design.rememberHapticEngine

data class TactileNavItem<T>(
    val id: T,
    val label: String,
    val icon: ImageVector,
    val showOrangeDot: Boolean = false
)

@Composable
fun <T> FloatingPillNavBar(
    items: List<TactileNavItem<T>>,
    selectedId: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(TactileMetrics.PillRadius)
                .background(p.surface)
                .border(1.dp, p.outline, TactileMetrics.PillRadius)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = item.id == selectedId
                val pillBg by animateColorAsState(
                    targetValue = if (selected) p.charcoal else Color.Transparent,
                    animationSpec = tween(160),
                    label = "navBg"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) p.onCharcoal else p.textPrimary,
                    animationSpec = tween(160),
                    label = "navTint"
                )
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.04f else 0.96f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "navScale"
                )

                Box(
                    modifier = Modifier
                        .clip(TactileMetrics.PillRadius)
                        .background(pillBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!selected) {
                                haptic.click()
                                onSelect(item.id)
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = iconTint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                        )
                        if (item.showOrangeDot) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-3).dp)
                                    .size(7.dp)
                                    .clip(RoundedCornerShape(1.5.dp))
                                    .background(p.orange)
                            )
                        }
                    }
                }
            }
        }
    }
}
