package com.rafi.pblocker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafi.pblocker.ui.design.LocalTactilePalette
import com.rafi.pblocker.ui.design.TactileMetrics
import com.rafi.pblocker.ui.design.rememberHapticEngine
import com.rafi.pblocker.ui.icons.ShieldIcons
import com.rafi.pblocker.ui.icons.TactileIcons

@Composable
fun TactileTopBar(
    tamperCount: Long,
    activeLayers: Int,
    vpnRunning: Boolean,
    onTamperTap: () -> Unit,
    onLayersTap: () -> Unit,
    onProfileTap: () -> Unit
) {
    val p = LocalTactilePalette.current
    val haptic = rememberHapticEngine()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TactileMetrics.ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left pill: Tamper counter (■ 0)
        Row(
            modifier = Modifier
                .clip(TactileMetrics.PillRadius)
                .background(p.surface)
                .border(1.dp, p.outline, TactileMetrics.PillRadius)
                .clickable {
                    haptic.click()
                    onTamperTap()
                }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (tamperCount > 0) p.orange else p.textMuted)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = tamperCount.toString(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = p.textPrimary
            )
        }

        // Center geometric brand wordmark: pblocker with signature orange dot
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = p.textPrimary)) { append("pblock") }
                withStyle(SpanStyle(color = p.orange)) { append(".") }
                withStyle(SpanStyle(color = p.textPrimary)) { append("r") }
            },
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            letterSpacing = (-0.5).sp
        )

        // Right cluster: Layers status pill + Profile circle
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .clip(TactileMetrics.PillRadius)
                    .background(if (vpnRunning) p.orange.copy(alpha = 0.22f) else p.surface)
                    .border(
                        1.dp,
                        if (vpnRunning) p.orange.copy(alpha = 0.45f) else p.outline,
                        TactileMetrics.PillRadius
                    )
                    .clickable {
                        haptic.click()
                        onLayersTap()
                    }
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (vpnRunning) ShieldIcons.ShieldCheck else ShieldIcons.ShieldOff,
                    contentDescription = "Layers",
                    tint = if (vpnRunning) p.orange else p.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "$activeLayers/4",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.textPrimary
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(p.surface)
                    .border(1.dp, p.outline, CircleShape)
                    .clickable {
                        haptic.click()
                        onProfileTap()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = TactileIcons.UserCircle,
                    contentDescription = "Settings and Profile",
                    tint = p.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
