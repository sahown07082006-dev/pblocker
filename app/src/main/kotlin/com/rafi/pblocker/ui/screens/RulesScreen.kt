package com.rafi.pblocker.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.rafi.pblocker.ui.icons.ShieldIcons
import com.rafi.pblocker.ui.icons.TactileIcons
import com.rafi.pblocker.ui.state.DashboardUiState

private enum class RulesSection(val label: String) {
    FILTERS("FILTERS"),
    CUSTOM_LISTS("CUSTOM LISTS")
}

@Composable
fun RulesScreen(
    uiState: DashboardUiState,
    onToggleSafeSearch: (Boolean) -> Unit,
    onToggleDohDot: (Boolean) -> Unit,
    onToggleSocialStrict: (Boolean) -> Unit,
    onToggleShortsReels: (Boolean) -> Unit,
    onUpdateBlocklist: () -> Unit,
    onAddBlockedDomain: (String) -> Unit,
    onRemoveBlockedDomain: (String) -> Unit,
    onAddAllowedDomain: (String) -> Unit,
    onRemoveAllowedDomain: (String) -> Unit,
    onAddBlockedPackage: (String) -> Unit,
    onRemoveBlockedPackage: (String) -> Unit
) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()
    val status = uiState.status
    val scroll = rememberScrollState()

    var section by remember { mutableStateOf(RulesSection.FILTERS) }
    var blockedInput by remember { mutableStateOf("") }
    var allowedInput by remember { mutableStateOf("") }
    var packageInput by remember { mutableStateOf("") }

    // Pressing Back from Custom Lists returns cleanly to Filters
    BackHandler(enabled = section != RulesSection.FILTERS) {
        section = RulesSection.FILTERS
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TactileMetrics.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Clean 2-tab sub-switcher prevents cluttered endless scroll
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(TactileMetrics.TileRadius)
                .background(p.surface)
                .border(1.dp, p.outline, TactileMetrics.TileRadius)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            RulesSection.entries.forEach { tab ->
                val selected = section == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) p.charcoal else p.insetTrack)
                        .clickable {
                            haptic.tick()
                            section = tab
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = if (selected) p.onCharcoal else p.textPrimary
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (section == RulesSection.FILTERS) {
                TactileGroupCard(title = "DNS PROTECTIONS", icon = TactileIcons.GridRules) {
                    TactileToggleItem(
                        title = "Force SafeSearch & YouTube",
                        subtitle = "Google, Bing, DuckDuckGo & Restricted Mode",
                        checked = status.safeSearchEnabled,
                        onCheckedChange = {
                            haptic.tick()
                            onToggleSafeSearch(it)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TactileToggleItem(
                        title = "Block DoH / DoT Bypass",
                        subtitle = "Drops port 853, raw DoH IPs & Firefox canary",
                        checked = status.blockDohDot,
                        onCheckedChange = {
                            haptic.tick()
                            onToggleDohDot(it)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TactileToggleItem(
                        title = "Block YouTube Shorts & Reels",
                        subtitle = "Stops short-form doomscrolling; normal YT search/docs stay open",
                        checked = status.blockShortsReels,
                        onCheckedChange = {
                            haptic.tick()
                            onToggleShortsReels(it)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TactileToggleItem(
                        title = "Strict Social NSFW Filter",
                        subtitle = "Blocks Reddit, X, Tumblr, OnlyFans, Imgur, 9GAG",
                        checked = status.blockSocialNsfwStrict,
                        onCheckedChange = {
                            haptic.tick()
                            onToggleSocialStrict(it)
                        }
                    )
                }

                TactileGroupCard(title = "HYBRID DOMAIN DATABASE", icon = ShieldIcons.Refresh) {
                    Text(
                        text = "${status.blocklistDomainCount} adult domains active in SQLite + Bloom Filter (~1 MB RAM).",
                        fontSize = 12.5.sp,
                        color = p.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(TactileMetrics.PillRadius)
                            .background(p.charcoal)
                            .clickable(enabled = !uiState.isUpdatingBlocklist) {
                                haptic.click()
                                onUpdateBlocklist()
                            }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (uiState.isUpdatingBlocklist) "UPDATING HYBRID DB..."
                            else "UPDATE REMOTE BLOCKLISTS",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = p.onCharcoal
                        )
                    }
                }
            } else {
                TactileGroupCard(title = "CUSTOM BLOCKED DOMAINS", icon = TactileIcons.PadlockSolid) {
                    TactileAddRow(
                        value = blockedInput,
                        onValueChange = { blockedInput = it },
                        placeholder = "example.com",
                        onAdd = {
                            haptic.click()
                            onAddBlockedDomain(blockedInput)
                            blockedInput = ""
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TactileRuleItems(
                        items = uiState.customBlockedDomains.sorted(),
                        canRemove = !status.mode.isStrictOrHigher,
                        onRemove = {
                            haptic.click()
                            onRemoveBlockedDomain(it)
                        }
                    )
                }

                TactileGroupCard(title = "CUSTOM ALLOWED DOMAINS", icon = ShieldIcons.Check) {
                    if (status.mode == BlockMode.LOCKDOWN) {
                        Text(
                            text = "Allowlist disabled in Lockdown mode.",
                            fontSize = 12.sp,
                            color = p.orange
                        )
                    } else {
                        TactileAddRow(
                            value = allowedInput,
                            onValueChange = { allowedInput = it },
                            placeholder = "safe-site.com",
                            onAdd = {
                                haptic.click()
                                onAddAllowedDomain(allowedInput)
                                allowedInput = ""
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TactileRuleItems(
                        items = uiState.customAllowedDomains.sorted(),
                        canRemove = true,
                        onRemove = {
                            haptic.click()
                            onRemoveAllowedDomain(it)
                        }
                    )
                }

                TactileGroupCard(title = "EXTRA BLOCKED APPS", icon = TactileIcons.Wrench) {
                    Text(
                        text = "Add any triggering app package (e.g. org.telegram.messenger). Tor, Opera & VPNs are already blocked.",
                        fontSize = 12.sp,
                        color = p.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TactileAddRow(
                        value = packageInput,
                        onValueChange = { packageInput = it },
                        placeholder = "org.telegram.messenger",
                        onAdd = {
                            haptic.click()
                            onAddBlockedPackage(packageInput)
                            packageInput = ""
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TactileRuleItems(
                        items = uiState.extraBlockedPackages.sorted(),
                        canRemove = !status.mode.isStrictOrHigher,
                        onRemove = {
                            haptic.click()
                            onRemoveBlockedPackage(it)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.navigationBarsPadding().height(92.dp))
        }
    }
}

@Composable
private fun TactileGroupCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    val p = LocalTactilePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(TactileMetrics.CardRadius)
            .background(p.surface)
            .border(1.dp, p.outline, TactileMetrics.CardRadius)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = p.textPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = p.textPrimary
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun TactileToggleItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val p = LocalTactilePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(TactileMetrics.SmallRadius)
            .background(p.insetTrack)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
            Text(subtitle, fontSize = 11.5.sp, color = p.textSecondary)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onCharcoal,
                checkedTrackColor = p.charcoal,
                uncheckedThumbColor = p.textSecondary,
                uncheckedTrackColor = p.surface,
                uncheckedBorderColor = p.outline
            )
        )
    }
}

@Composable
private fun TactileAddRow(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onAdd: () -> Unit
) {
    val p = LocalTactilePalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = p.textMuted) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = p.textPrimary,
                unfocusedTextColor = p.textPrimary,
                focusedBorderColor = p.charcoal,
                unfocusedBorderColor = p.outline,
                cursorColor = p.orange
            ),
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(p.charcoal)
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center
        ) {
            Icon(ShieldIcons.Plus, contentDescription = "Add", tint = p.onCharcoal, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun TactileRuleItems(
    items: List<String>,
    canRemove: Boolean,
    onRemove: (String) -> Unit
) {
    val p = LocalTactilePalette.current
    if (items.isEmpty()) {
        Text("None added.", fontSize = 12.sp, color = p.textMuted)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.insetTrack)
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(item, fontSize = 13.sp, color = p.textPrimary, modifier = Modifier.weight(1f))
                if (canRemove) {
                    IconButton(onClick = { onRemove(item) }) {
                        Icon(ShieldIcons.Trash, contentDescription = "Remove", tint = p.orange, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}
