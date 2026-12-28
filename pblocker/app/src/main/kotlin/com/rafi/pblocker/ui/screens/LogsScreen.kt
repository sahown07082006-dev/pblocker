package com.rafi.pblocker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import com.rafi.pblocker.core.util.RingLogger
import com.rafi.pblocker.ui.design.LocalTactilePalette
import com.rafi.pblocker.ui.design.TactileMetrics
import com.rafi.pblocker.ui.design.rememberHapticEngine
import com.rafi.pblocker.ui.icons.ShieldIcons
import com.rafi.pblocker.ui.icons.TactileIcons
import com.rafi.pblocker.ui.state.DashboardUiState

private enum class LogFilter(val label: String) {
    ALL("ALL"),
    BLOCKED("BLOCKED"),
    TAMPER("TAMPER")
}

@Composable
fun LogsScreen(
    uiState: DashboardUiState,
    onClearLogs: () -> Unit
) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()
    var filter by remember { mutableStateOf(LogFilter.ALL) }

    val filtered = remember(uiState.logs, filter) {
        when (filter) {
            LogFilter.ALL -> uiState.logs
            LogFilter.BLOCKED -> uiState.logs.filter { it.level == RingLogger.Level.BLOCK }
            LogFilter.TAMPER -> uiState.logs.filter {
                it.level == RingLogger.Level.TAMPER || it.level == RingLogger.Level.ERROR
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TactileMetrics.ScreenPadding)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(TactileIcons.StatsBars, contentDescription = null, tint = p.textPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "EVENTS (${filtered.size})",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = p.textPrimary
                )
            }
            Row(
                modifier = Modifier
                    .clip(TactileMetrics.PillRadius)
                    .background(p.surface)
                    .border(1.dp, p.outline, TactileMetrics.PillRadius)
                    .clickable {
                        haptic.click()
                        onClearLogs()
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(ShieldIcons.Trash, contentDescription = null, tint = p.orange, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("CLEAR", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LogFilter.entries.forEach { opt ->
                val selected = filter == opt
                Box(
                    modifier = Modifier
                        .clip(TactileMetrics.PillRadius)
                        .background(if (selected) p.charcoal else p.surface)
                        .border(1.dp, if (selected) p.charcoal else p.outline, TactileMetrics.PillRadius)
                        .clickable {
                            haptic.tick()
                            filter = opt
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = opt.label,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) p.onCharcoal else p.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(TactileMetrics.CardRadius)
                    .background(p.surface)
                    .border(1.dp, p.outline, TactileMetrics.CardRadius)
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No events recorded.", fontSize = 13.sp, color = p.textMuted)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { entry ->
                    val barColor = when (entry.level) {
                        RingLogger.Level.BLOCK -> p.emerald
                        RingLogger.Level.TAMPER, RingLogger.Level.ERROR -> p.orange
                        RingLogger.Level.WARN -> p.orange.copy(alpha = 0.7f)
                        RingLogger.Level.INFO -> p.textMuted
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(TactileMetrics.SmallRadius)
                            .background(p.surface)
                            .border(1.dp, p.outline, TactileMetrics.SmallRadius)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(barColor)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${entry.level.name} • ${entry.tag}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = barColor
                                )
                                Text(
                                    text = entry.formattedTime,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = p.textMuted
                                )
                            }
                            Text(entry.message, fontSize = 12.5.sp, color = p.textPrimary)
                        }
                    }
                }
                item { Spacer(modifier = Modifier.navigationBarsPadding().height(92.dp)) }
            }
        }
    }
}
