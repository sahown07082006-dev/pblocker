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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafi.pblocker.ui.components.AnalogLever
import com.rafi.pblocker.ui.design.LocalTactilePalette
import com.rafi.pblocker.ui.design.TactileMetrics
import com.rafi.pblocker.ui.design.rememberHapticEngine
import com.rafi.pblocker.ui.icons.ShieldIcons
import com.rafi.pblocker.ui.icons.TactileIcons
import com.rafi.pblocker.ui.state.DashboardUiState

@Composable
fun SetupWizardScreen(
    uiState: DashboardUiState,
    onStartVpn: () -> Unit,
    onOpenVpnSettings: () -> Unit,
    onEnableDeviceAdmin: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRequestNotifications: () -> Unit
) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()
    val status = uiState.status
    val scroll = rememberScrollState()

    val nextStep: Pair<String, () -> Unit>? = when {
        !status.vpnRunning -> "NEXT: START DNS SHIELD" to onStartVpn
        !(status.deviceAdminActive || status.deviceOwnerActive) -> "NEXT: ENABLE DEVICE ADMIN" to onEnableDeviceAdmin
        !status.accessibilityActive -> "NEXT: ENABLE TAMPER GUARD" to onOpenAccessibilitySettings
        !uiState.batteryUnrestricted -> "NEXT: ALLOW BATTERY" to onOpenBatterySettings
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = TactileMetrics.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Readiness Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(p.surfaceElevated)
                .border(1.dp, p.outline, RoundedCornerShape(24.dp))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NO-PC SHIELD READINESS",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = p.textSecondary
                )
                Text(
                    text = "${uiState.activeLayerCount} OF 4 ARMED",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.activeLayerCount == 4) p.emerald else p.orange
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(4) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                when {
                                    idx < uiState.activeLayerCount && uiState.activeLayerCount == 4 -> p.emerald
                                    idx < uiState.activeLayerCount -> p.orange
                                    else -> p.insetTrack
                                }
                            )
                    )
                }
            }
        }

        // Tactile Analog Lever shown ONLY while setup layers remain
        if (nextStep != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(190.dp)
                        .clip(TactileMetrics.CardRadius)
                        .background(p.surface)
                        .border(1.dp, p.outline, TactileMetrics.CardRadius)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(TactileIcons.Wrench, contentDescription = null, tint = p.textPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "QUICK ACTIVATE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = p.textPrimary
                        )
                    }
                    Text(
                        text = "Pull the lever down to open the next setup step. Normal Settings & other apps stay unaffected.",
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = p.textSecondary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(p.orange)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = nextStep.first,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.textPrimary
                        )
                    }
                }

                AnalogLever(
                    onPullComplete = nextStep.second,
                    height = 190.dp,
                    width = 92.dp
                )
            }
        }

        // Clean 4-layer cards with integrated secondary links (no scattered clutter)
        SetupLayerCard(
            step = "01",
            title = "Local DNS Shield (VPN)",
            subtitle = "Blocks adult domains & DoH/DoT bypass.",
            active = status.vpnRunning,
            icon = ShieldIcons.ShieldCheck,
            actionLabel = "START",
            onPrimaryClick = {
                haptic.click()
                onStartVpn()
            },
            secondaryLabel = "Always-on VPN Settings",
            onSecondaryClick = {
                haptic.click()
                onOpenVpnSettings()
            }
        )

        SetupLayerCard(
            step = "02",
            title = "Device Admin Shield",
            subtitle = "Prevents one-tap uninstall (0% brick risk).",
            active = status.deviceAdminActive || status.deviceOwnerActive,
            icon = TactileIcons.PadlockSolid,
            actionLabel = "ENABLE",
            onPrimaryClick = {
                haptic.click()
                onEnableDeviceAdmin()
            }
        )

        SetupLayerCard(
            step = "03",
            title = "Smart Tamper Guard",
            subtitle = "Blocks Tor/VPN/Opera & protects PBlocker settings.",
            active = status.accessibilityActive,
            icon = TactileIcons.Wrench,
            actionLabel = "OPEN",
            onPrimaryClick = {
                haptic.click()
                onOpenAccessibilitySettings()
            }
        )

        SetupLayerCard(
            step = "04",
            title = "Battery & Alerts",
            subtitle = "Keeps shield & watchdog alive reliably.",
            active = uiState.batteryUnrestricted,
            icon = ShieldIcons.Power,
            actionLabel = "ALLOW",
            onPrimaryClick = {
                haptic.click()
                onOpenBatterySettings()
            },
            secondaryLabel = "Notification Permission",
            onSecondaryClick = {
                haptic.click()
                onRequestNotifications()
            }
        )

        Spacer(modifier = Modifier.navigationBarsPadding().height(92.dp))
    }
}

@Composable
private fun SetupLayerCard(
    step: String,
    title: String,
    subtitle: String,
    active: Boolean,
    icon: ImageVector,
    actionLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    val p = LocalTactilePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(TactileMetrics.TileRadius)
            .background(p.surface)
            .border(1.dp, p.outline, TactileMetrics.TileRadius)
            .clickable(onClick = onPrimaryClick)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) p.emeraldSoft else p.insetTrack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (active) ShieldIcons.Check else icon,
                    contentDescription = null,
                    tint = if (active) p.emerald else p.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$step • $title",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textPrimary
                )
                Text(subtitle, fontSize = 12.sp, color = p.textSecondary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(TactileMetrics.PillRadius)
                    .background(if (active) p.emeraldSoft else p.charcoal)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (active) "ON" else actionLabel,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) p.emerald else p.onCharcoal
                )
            }
        }

        if (secondaryLabel != null && onSecondaryClick != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(p.insetTrack)
                    .clickable(onClick = onSecondaryClick)
                    .padding(vertical = 8.dp, horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = secondaryLabel.uppercase(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = p.textPrimary
                )
            }
        }
    }
}
