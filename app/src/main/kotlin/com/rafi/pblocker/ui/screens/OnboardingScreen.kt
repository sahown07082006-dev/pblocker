package com.rafi.pblocker.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafi.pblocker.ui.components.AnalogLever
import com.rafi.pblocker.ui.components.TactileSliderButton
import com.rafi.pblocker.ui.design.AnalogSegmentDisplay
import com.rafi.pblocker.ui.design.LocalTactilePalette
import com.rafi.pblocker.ui.design.TactileMetrics
import com.rafi.pblocker.ui.design.rememberHapticEngine
import com.rafi.pblocker.ui.icons.ShieldIcons
import com.rafi.pblocker.ui.icons.TactileIcons
import com.rafi.pblocker.ui.state.DashboardUiState

@Composable
fun OnboardingScreen(
    uiState: DashboardUiState,
    onStartVpn: () -> Unit,
    onEnableDeviceAdmin: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onSelectDelayHours: (Long) -> Unit,
    onFinish: () -> Unit
) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 4

    BackHandler(enabled = step > 0) {
        haptic.tick()
        step--
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = TactileMetrics.ScreenPadding, vertical = 12.dp)
    ) {
        // Top Header: Brand + Step Indicator + Skip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = p.textPrimary)) { append("pblock") }
                    withStyle(SpanStyle(color = p.orange)) { append(".") }
                    withStyle(SpanStyle(color = p.textPrimary)) { append("r") }
                },
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(totalSteps) { idx ->
                    Box(
                        modifier = Modifier
                            .size(width = if (idx == step) 20.dp else 8.dp, height = 7.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (idx <= step) p.orange else p.insetTrack)
                    )
                }
            }

            if (step < totalSteps - 1) {
                Text(
                    text = "SKIP",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = p.textSecondary,
                    modifier = Modifier
                        .clip(TactileMetrics.PillRadius)
                        .background(p.surface)
                        .border(1.dp, p.outline, TactileMetrics.PillRadius)
                        .clickable {
                            haptic.click()
                            onFinish()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val dir = if (targetState >= initialState) 1 else -1
                (slideInHorizontally(tween(180)) { it / 5 * dir } + fadeIn(tween(150)))
                    .togetherWith(slideOutHorizontally(tween(180)) { -it / 5 * dir } + fadeOut(tween(130)))
            },
            label = "onboardingStep",
            modifier = Modifier.weight(1f)
        ) { currentStep ->
            when (currentStep) {
                0 -> OnboardingStepWelcome(onNext = { step = 1 })
                1 -> OnboardingStepHowItWorks(onBack = { step = 0 }, onNext = { step = 2 })
                2 -> OnboardingStepArmShields(
                    uiState = uiState,
                    onStartVpn = onStartVpn,
                    onEnableDeviceAdmin = onEnableDeviceAdmin,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onOpenBatterySettings = onOpenBatterySettings,
                    onBack = { step = 1 },
                    onNext = { step = 3 }
                )
                else -> OnboardingStepCommitment(
                    currentDelayHours = uiState.status.lockPolicy.delayHours,
                    onSelectDelayHours = onSelectDelayHours,
                    onBack = { step = 2 },
                    onFinish = onFinish
                )
            }
        }
    }
}

@Composable
private fun OnboardingStepWelcome(onNext: () -> Unit) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(p.surfaceElevated)
                .border(1.dp, p.outline, RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(p.charcoal),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ShieldIcons.ShieldCheck,
                    contentDescription = null,
                    tint = p.orange,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            AnalogSegmentDisplay(text = "01:04", color = p.charcoal, digitHeight = 40.dp)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "PRIVATE • LIGHTWEIGHT • NO-PC SHIELD",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = p.orange
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(210.dp)
                    .clip(TactileMetrics.CardRadius)
                    .background(p.surface)
                    .border(1.dp, p.outline, TactileMetrics.CardRadius)
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "WELCOME TO PBLOCKER",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = p.textPrimary
                )
                Text(
                    text = "Built to create real friction during moments of urge — without draining your battery or risking a phone lockout.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = p.textSecondary
                )
                OrangeNote("Zero tracking. All DNS filtering stays on your phone.")
            }

            AnalogLever(
                onPullComplete = onNext,
                height = 210.dp,
                width = 92.dp
            )
        }

        PrimaryPillButton(label = "CONTINUE", onClick = {
            haptic.click()
            onNext()
        })
    }
}

@Composable
private fun OnboardingStepHowItWorks(onBack: () -> Unit, onNext: () -> Unit) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(p.surfaceElevated)
                    .border(1.dp, p.outline, RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                Text(
                    text = "02 • HOW IT PROTECTS YOU",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = p.orange
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Three calm defense layers work silently in the background.",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textPrimary
                )
            }

            FeatureExplainCard(
                icon = ShieldIcons.ShieldCheck,
                title = "Fast Local DNS + SafeSearch",
                body = "Blocks adult sites & mirror domains using <1 MB Bloom+SQLite, forces SafeSearch, and blocks DoH/DoT bypass."
            )
            FeatureExplainCard(
                icon = TactileIcons.PadlockSolid,
                title = "Smart Anti-Bypass Guard",
                body = "Stops Tor, VPNs & proxy browsers (like Opera Mini). In Strict mode, blocks PBlocker uninstall/App Info without touching other apps."
            )
            FeatureExplainCard(
                icon = TactileIcons.Wrench,
                title = "Banking & Speed Safe",
                body = "bKash, Nagad, Rocket & local banking apps bypass the DNS tunnel automatically, and cached lookups resolve in <0.2 ms."
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        DualNavRow(
            onBack = {
                haptic.tick()
                onBack()
            },
            nextLabel = "SETUP SHIELDS",
            onNext = {
                haptic.click()
                onNext()
            }
        )
    }
}

@Composable
private fun OnboardingStepArmShields(
    uiState: DashboardUiState,
    onStartVpn: () -> Unit,
    onEnableDeviceAdmin: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()
    val status = uiState.status

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "03 • ARM CORE SHIELDS",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = p.orange
                    )
                    Text(
                        text = "${uiState.activeLayerCount}/4 ON",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (uiState.activeLayerCount == 4) p.emerald else p.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap each shield to enable now (you can also finish anytime in the Setup tab).",
                    fontSize = 13.sp,
                    color = p.textSecondary
                )
            }

            OnboardActionTile("1. Local DNS Shield (VPN)", status.vpnRunning, "START") {
                haptic.click()
                onStartVpn()
            }
            OnboardActionTile("2. Device Admin Shield", status.deviceAdminActive || status.deviceOwnerActive, "ENABLE") {
                haptic.click()
                onEnableDeviceAdmin()
            }
            OnboardActionTile("3. Smart Tamper Guard", status.accessibilityActive, "OPEN") {
                haptic.click()
                onOpenAccessibilitySettings()
            }
            OnboardActionTile("4. Unrestricted Battery", uiState.batteryUnrestricted, "ALLOW") {
                haptic.click()
                onOpenBatterySettings()
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        DualNavRow(
            onBack = {
                haptic.tick()
                onBack()
            },
            nextLabel = "NEXT",
            onNext = {
                haptic.click()
                onNext()
            }
        )
    }
}

@Composable
private fun OnboardingStepCommitment(
    currentDelayHours: Long,
    onSelectDelayHours: (Long) -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit
) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()
    val delays = listOf(24L to "24 HOURS", 72L to "72 HOURS", 168L to "7 DAYS")

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(p.surfaceElevated)
                    .border(1.dp, p.outline, RoundedCornerShape(26.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = "04 • TIME-DELAY & ACCOUNTABILITY",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = p.orange
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Choose your Strict unlock delay",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Verified by trusted NTP network time so changing your phone clock cannot bypass it. Connect a friend's Telegram Chat ID in Settings for maximum accountability.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = p.textSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    delays.forEach { (hours, label) ->
                        val selected = currentDelayHours == hours
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) p.charcoal else p.insetTrack)
                                .border(1.dp, if (selected) p.charcoal else p.outline, RoundedCornerShape(14.dp))
                                .clickable {
                                    haptic.tick()
                                    onSelectDelayHours(hours)
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) p.onCharcoal else p.textPrimary
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(TactileMetrics.CardRadius)
                    .background(p.surface)
                    .border(1.dp, p.outline, TactileMetrics.CardRadius)
                    .padding(16.dp)
            ) {
                OrangeNote("Tip: Test in STANDARD for 1–2 days, enable Always-on VPN in Android Settings, then slide to STRICT.")
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TactileSliderButton(
                label = "SLIDE TO ENTER SHIELD",
                isLockedStyle = false,
                onSlideComplete = onFinish
            )
            Text(
                text = "BACK",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = p.textMuted,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable {
                        haptic.tick()
                        onBack()
                    }
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun FeatureExplainCard(icon: ImageVector, title: String, body: String) {
    val p = LocalTactilePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(TactileMetrics.TileRadius)
            .background(p.surface)
            .border(1.dp, p.outline, TactileMetrics.TileRadius)
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(p.insetTrack),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = p.textPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
            Spacer(modifier = Modifier.height(3.dp))
            Text(body, fontSize = 12.5.sp, lineHeight = 18.sp, color = p.textSecondary)
        }
    }
}

@Composable
private fun OnboardActionTile(
    title: String,
    active: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    val p = LocalTactilePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(TactileMetrics.TileRadius)
            .background(p.surface)
            .border(1.dp, p.outline, TactileMetrics.TileRadius)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (active) p.emerald else p.orange)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = p.textPrimary,
            modifier = Modifier.weight(1f)
        )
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
}

@Composable
private fun OrangeNote(text: String) {
    val p = LocalTactilePalette.current
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(7.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(p.orange)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, fontSize = 12.sp, lineHeight = 17.sp, color = p.textPrimary)
    }
}

@Composable
private fun PrimaryPillButton(label: String, onClick: () -> Unit) {
    val p = LocalTactilePalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(TactileMetrics.PillRadius)
            .background(p.charcoal)
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = p.onCharcoal
        )
    }
}

@Composable
private fun DualNavRow(onBack: () -> Unit, nextLabel: String, onNext: () -> Unit) {
    val p = LocalTactilePalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .weight(0.42f)
                .clip(TactileMetrics.PillRadius)
                .background(p.surface)
                .border(1.dp, p.outline, TactileMetrics.PillRadius)
                .clickable(onClick = onBack)
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "BACK",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = p.textPrimary
            )
        }
        Box(
            modifier = Modifier
                .weight(0.58f)
                .clip(TactileMetrics.PillRadius)
                .background(p.charcoal)
                .clickable(onClick = onNext)
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = nextLabel,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = p.onCharcoal
            )
        }
    }
}
