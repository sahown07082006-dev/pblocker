package com.rafi.pblocker.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafi.pblocker.domain.model.BlockMode
import com.rafi.pblocker.ui.design.LocalTactilePalette
import com.rafi.pblocker.ui.design.TactileMetrics
import com.rafi.pblocker.ui.design.rememberHapticEngine
import com.rafi.pblocker.ui.icons.ShieldIcons
import com.rafi.pblocker.ui.icons.TactileIcons
import com.rafi.pblocker.ui.state.DashboardUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    uiState: DashboardUiState,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSelectMode: (BlockMode) -> Unit,
    onUpdateBlocklist: () -> Unit,
    onSyncNtp: () -> Unit,
    onSaveTelegram: (String, String) -> Unit,
    onTestTelegram: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showTelegramEditor by remember { mutableStateOf(false) }
    var tokenInput by remember(uiState.telegramBotToken) { mutableStateOf(uiState.telegramBotToken) }
    var chatIdInput by remember(uiState.telegramChatId) { mutableStateOf(uiState.telegramChatId) }
    var showToken by remember { mutableStateOf(false) }

    BackHandler(enabled = showTelegramEditor) {
        showTelegramEditor = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(p.insetTrack)
                        .border(1.dp, p.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TactileIcons.UserCircle, contentDescription = null, tint = p.textPrimary, modifier = Modifier.size(30.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "SHIELD CONTROLS",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = p.orange
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val litCount = uiState.activeLayerCount +
                            (if (uiState.status.networkTimeVerified) 1 else 0) +
                            (if (uiState.telegramBotToken.isNotBlank()) 1 else 0)
                        repeat(6) { i ->
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (i < litCount) p.charcoal else p.insetTrack)
                            )
                        }
                    }
                }
            }

            SheetMenuRow(
                icon = TactileIcons.Gear,
                label = if (darkTheme) "Theme: Industrial Dark" else "Theme: Warm Stone Light",
                onClick = {
                    haptic.click()
                    onToggleTheme()
                }
            )

            SheetMenuRow(
                icon = ShieldIcons.Refresh,
                label = if (uiState.isUpdatingBlocklist) "Updating blocklists..." else "Update blocklists (${uiState.status.blocklistDomainCount})",
                onClick = {
                    haptic.click()
                    onUpdateBlocklist()
                }
            )

            SheetMenuRow(
                icon = ShieldIcons.Check,
                label = if (uiState.status.clockSpoofDetected) "NTP Time: SPOOF WARNING (Tap to sync)"
                else if (uiState.status.networkTimeVerified) "NTP Time: Verified"
                else "Sync Trusted NTP Time",
                onClick = {
                    haptic.click()
                    onSyncNtp()
                }
            )

            SheetMenuRow(
                icon = TactileIcons.PadlockSolid,
                label = if (uiState.status.mode == BlockMode.OFF) "Mode: Paused (Tap to resume Standard)"
                else "Pause Protection (${uiState.status.mode.displayName})",
                onClick = {
                    haptic.click()
                    val target = if (uiState.status.mode == BlockMode.OFF) BlockMode.STANDARD else BlockMode.OFF
                    onSelectMode(target)
                }
            )

            SheetMenuRow(
                icon = TactileIcons.TourSteps,
                label = "Take the onboarding tour again",
                onClick = {
                    haptic.click()
                    onDismiss()
                    onReplayOnboarding()
                }
            )

            SheetMenuRow(
                icon = ShieldIcons.Send,
                label = "Telegram Accountability Alerts",
                onClick = {
                    haptic.click()
                    showTelegramEditor = !showTelegramEditor
                }
            )

            AnimatedVisibility(visible = showTelegramEditor) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(TactileMetrics.TileRadius)
                        .background(p.insetTrack)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("Bot Token (@BotFather)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = p.textPrimary,
                            unfocusedTextColor = p.textPrimary,
                            focusedBorderColor = p.charcoal,
                            unfocusedBorderColor = p.outline,
                            cursorColor = p.orange
                        ),
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(ShieldIcons.Eye, contentDescription = null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = chatIdInput,
                        onValueChange = { chatIdInput = it },
                        label = { Text("Trusted Partner Chat ID") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = p.textPrimary,
                            unfocusedTextColor = p.textPrimary,
                            focusedBorderColor = p.charcoal,
                            unfocusedBorderColor = p.outline,
                            cursorColor = p.orange
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(TactileMetrics.PillRadius)
                                .background(p.charcoal)
                                .clickable {
                                    haptic.latch()
                                    onSaveTelegram(tokenInput, chatIdInput)
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("SAVE", fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.onCharcoal)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(TactileMetrics.PillRadius)
                                .background(p.surface)
                                .border(1.dp, p.outline, TactileMetrics.PillRadius)
                                .clickable {
                                    haptic.click()
                                    onTestTelegram()
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("SEND TEST", fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(TactileMetrics.PillRadius)
                    .background(p.charcoal)
                    .clickable {
                        haptic.click()
                        onDismiss()
                    }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Done",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.onCharcoal
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SheetMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val p = LocalTactilePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(TactileMetrics.SmallRadius)
            .background(p.insetTrack)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = p.textPrimary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            color = p.textPrimary
        )
    }
}
