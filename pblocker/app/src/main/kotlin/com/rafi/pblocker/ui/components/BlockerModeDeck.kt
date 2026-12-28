package com.rafi.pblocker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafi.pblocker.domain.model.BlockMode
import com.rafi.pblocker.ui.design.LocalTactilePalette
import com.rafi.pblocker.ui.design.TactileMetrics
import com.rafi.pblocker.ui.design.rememberHapticEngine
import com.rafi.pblocker.ui.icons.TactileIcons

val BLOCKER_DELAY_STEPS = listOf(1L, 12L, 24L, 72L, 168L)

@Composable
fun BlockerModeDeck(
    currentMode: BlockMode,
    delayHours: Long,
    activeLayers: Int,
    vpnRunning: Boolean,
    adminActive: Boolean,
    guardActive: Boolean,
    batteryFree: Boolean,
    ntpVerified: Boolean,
    clockSpoofed: Boolean,
    onSelectMode: (BlockMode) -> Unit,
    onSelectDelayHours: (Long) -> Unit,
    onOpenSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()

    val currentIdx = BLOCKER_DELAY_STEPS.indexOf(delayHours).let { if (it >= 0) it else 3 }
    val delayLabel = if (delayHours >= 24L && delayHours % 24L == 0L) "${delayHours / 24L}D" else "${delayHours}H"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Purpose-built 3-way Protection Mode Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(TactileMetrics.TileRadius)
                .background(p.surface)
                .border(1.dp, p.outline, TactileMetrics.TileRadius)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf(BlockMode.STANDARD, BlockMode.STRICT, BlockMode.LOCKDOWN).forEach { mode ->
                val selected = currentMode == mode
                val bg by animateColorAsState(
                    targetValue = if (selected) p.charcoal else p.insetTrack,
                    animationSpec = tween(170),
                    label = "modeTileBg"
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) p.onCharcoal else p.textPrimary,
                    animationSpec = tween(170),
                    label = "modeTileFg"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(15.dp))
                        .background(bg)
                        .clickable {
                            haptic.click()
                            onSelectMode(mode)
                        }
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (mode.isStrictOrHigher) {
                            Icon(
                                imageVector = TactileIcons.PadlockSolid,
                                contentDescription = null,
                                tint = if (selected) p.orange else p.textMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = mode.displayName.uppercase(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = fg
                        )
                    }
                }
            }
        }

        // 2. Meaningful Blocker Telemetry + Delay Control Bento
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left card: 4-Layer Shield Matrix (tap to inspect Setup)
            Column(
                modifier = Modifier
                    .weight(1.15f)
                    .clip(TactileMetrics.TileRadius)
                    .background(p.surface)
                    .border(1.dp, p.outline, TactileMetrics.TileRadius)
                    .clickable {
                        haptic.click()
                        onOpenSetup()
                    }
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SHIELDS",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = p.textSecondary
                    )
                    Text(
                        text = "$activeLayers/4",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (activeLayers == 4) p.emerald else p.orange
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShieldLed("VPN", vpnRunning, Modifier.weight(1f))
                    ShieldLed("ADM", adminActive, Modifier.weight(1f))
                    ShieldLed("GRD", guardActive, Modifier.weight(1f))
                    ShieldLed("BAT", batteryFree, Modifier.weight(1f))
                }
            }

            // Right card: Time-Delay Lock Stepper + NTP status
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .clip(TactileMetrics.TileRadius)
                    .background(p.surface)
                    .border(1.dp, p.outline, TactileMetrics.TileRadius)
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "UNLOCK DELAY",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = p.textSecondary
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                when {
                                    clockSpoofed -> p.orange
                                    ntpVerified -> p.emerald
                                    else -> p.textMuted
                                }
                            )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = delayLabel,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.textPrimary,
                        letterSpacing = (-0.5).sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StepButton(
                            icon = TactileIcons.ChevronDown,
                            desc = "Decrease delay",
                            onClick = {
                                val next = (currentIdx - 1).coerceAtLeast(0)
                                if (next != currentIdx) {
                                    haptic.tick()
                                    onSelectDelayHours(BLOCKER_DELAY_STEPS[next])
                                } else {
                                    haptic.reject()
                                }
                            }
                        )
                        StepButton(
                            icon = TactileIcons.ChevronUp,
                            desc = "Increase delay",
                            onClick = {
                                val next = (currentIdx + 1).coerceAtMost(BLOCKER_DELAY_STEPS.size - 1)
                                if (next != currentIdx) {
                                    haptic.tick()
                                    onSelectDelayHours(BLOCKER_DELAY_STEPS[next])
                                } else {
                                    haptic.reject()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShieldLed(label: String, active: Boolean, modifier: Modifier = Modifier) {
    val p = LocalTactilePalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) p.charcoal else p.insetTrack)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(if (active) p.emerald else p.orange)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) p.onCharcoal else p.textMuted
        )
    }
}

@Composable
private fun StepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit
) {
    val p = LocalTactilePalette.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(p.insetTrack)
            .border(1.dp, p.outline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = p.textPrimary, modifier = Modifier.size(16.dp))
    }
}
