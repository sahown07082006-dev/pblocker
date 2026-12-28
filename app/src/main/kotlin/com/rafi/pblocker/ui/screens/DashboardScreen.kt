package com.rafi.pblocker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafi.pblocker.domain.model.BlockMode
import com.rafi.pblocker.ui.components.BlockerModeDeck
import com.rafi.pblocker.ui.components.TactileSliderButton
import com.rafi.pblocker.ui.design.AnalogSegmentDisplay
import com.rafi.pblocker.ui.design.LocalTactilePalette
import com.rafi.pblocker.ui.design.TactileMetrics
import com.rafi.pblocker.ui.design.rememberHapticEngine
import com.rafi.pblocker.ui.state.DashboardUiState

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onStartVpn: () -> Unit,
    onStopVpn: () -> Unit,
    onSelectMode: (BlockMode) -> Unit,
    onSelectDelayHours: (Long) -> Unit,
    onCancelUnlock: () -> Unit,
    onCompleteUnlock: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenLogs: () -> Unit
) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()
    val status = uiState.status
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = TactileMetrics.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Shield Status & Blocked Telemetry Card (tapping opens Logs when active, or starts VPN when offline)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(p.surfaceElevated)
                .border(1.dp, p.outline, RoundedCornerShape(28.dp))
                .clickable {
                    haptic.click()
                    if (status.vpnRunning) onOpenLogs() else onStartVpn()
                }
                .padding(vertical = 22.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            when {
                                !status.vpnRunning || status.mode == BlockMode.OFF -> p.orange
                                status.mode == BlockMode.LOCKDOWN -> p.orange
                                else -> p.emerald
                            }
                        )
                )
                Text(
                    text = when {
                        status.lockPolicy.isUnlockPending && uiState.isUnlockReady -> "UNLOCK READY"
                        status.lockPolicy.isUnlockPending -> "UNLOCK COUNTDOWN ACTIVE"
                        !status.vpnRunning -> "DNS SHIELD OFFLINE"
                        else -> "DNS SHIELD ACTIVE • ${status.mode.displayName.uppercase()}"
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = if (!status.vpnRunning || status.lockPolicy.isUnlockPending) p.orange else p.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (status.lockPolicy.isUnlockPending) {
                AnalogSegmentDisplay(
                    text = formatCountdown(uiState.remainingUnlockMs),
                    color = p.orange,
                    digitHeight = 52.dp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPill("CANCEL UNLOCK", accent = false) {
                        haptic.click()
                        onCancelUnlock()
                    }
                    if (uiState.isUnlockReady && !status.clockSpoofDetected) {
                        ActionPill("LOWER MODE", accent = true) {
                            haptic.latch()
                            onCompleteUnlock()
                        }
                    }
                }
            } else {
                Text(
                    text = status.blockedCount.toString(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.5).sp,
                    color = if (status.vpnRunning) p.charcoal else p.textMuted
                )
                Text(
                    text = if (status.vpnRunning) "REQUESTS BLOCKED • TAP FOR LOGS" else "TAP TO START SHIELD",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    color = p.textMuted
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusChip(
                        label = "SAFESEARCH",
                        active = status.safeSearchEnabled,
                        modifier = Modifier.weight(1f)
                    )
                    StatusChip(
                        label = "DOH GUARD",
                        active = status.blockDohDot,
                        modifier = Modifier.weight(1f)
                    )
                    StatusChip(
                        label = "${formatCompact(status.blocklistDomainCount)} DB",
                        active = status.blocklistDomainCount > 0,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (status.vpnRunning && !status.mode.isStrictOrHigher) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "PAUSE SHIELD",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = p.textMuted,
                        modifier = Modifier
                            .clip(TactileMetrics.PillRadius)
                            .clickable {
                                haptic.click()
                                onStopVpn()
                            }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 2. Purpose-Built Mode Selector + Shields LED + Delay Controls
        BlockerModeDeck(
            currentMode = status.mode,
            delayHours = status.lockPolicy.delayHours,
            activeLayers = uiState.activeLayerCount,
            vpnRunning = status.vpnRunning,
            adminActive = status.deviceAdminActive || status.deviceOwnerActive,
            guardActive = status.accessibilityActive,
            batteryFree = uiState.batteryUnrestricted,
            ntpVerified = status.networkTimeVerified,
            clockSpoofed = status.clockSpoofDetected,
            onSelectMode = onSelectMode,
            onSelectDelayHours = onSelectDelayHours,
            onOpenSetup = onOpenSetup
        )

        // 3. Deliberate Tactile Slider
        when {
            !status.vpnRunning -> {
                TactileSliderButton(
                    label = "SLIDE TO START SHIELD",
                    isLockedStyle = false,
                    onSlideComplete = onStartVpn
                )
            }
            status.lockPolicy.isUnlockPending -> {
                TactileSliderButton(
                    label = "SLIDE TO CANCEL UNLOCK",
                    isLockedStyle = true,
                    onSlideComplete = onCancelUnlock
                )
            }
            !status.mode.isStrictOrHigher -> {
                TactileSliderButton(
                    label = "SLIDE TO LOCK STRICT",
                    isLockedStyle = true,
                    onSlideComplete = { onSelectMode(BlockMode.STRICT) }
                )
            }
            else -> {
                TactileSliderButton(
                    label = "SLIDE TO REQUEST UNLOCK",
                    isLockedStyle = true,
                    onSlideComplete = { onSelectMode(BlockMode.STANDARD) }
                )
            }
        }

        Spacer(modifier = Modifier.navigationBarsPadding().height(92.dp))
    }
}

@Composable
private fun StatusChip(label: String, active: Boolean, modifier: Modifier = Modifier) {
    val p = LocalTactilePalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(p.insetTrack)
            .padding(vertical = 7.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(if (active) p.emerald else p.textMuted)
        )
        Spacer(modifier = Modifier.size(5.dp))
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = p.textPrimary
        )
    }
}

@Composable
private fun ActionPill(label: String, accent: Boolean, onClick: () -> Unit) {
    val p = LocalTactilePalette.current
    Box(
        modifier = Modifier
            .clip(TactileMetrics.PillRadius)
            .background(if (accent) p.orange else p.insetTrack)
            .border(1.dp, if (accent) p.orange else p.outline, TactileMetrics.PillRadius)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (accent) p.onCharcoal else p.textPrimary
        )
    }
}

private fun formatCountdown(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return String.format("%02d:%02d:%02d", hrs.coerceAtMost(99L), mins, secs)
}

private fun formatCompact(n: Int): String {
    return if (n >= 1000) "${n / 1000}K" else n.toString()
}
