package com.rafi.pblocker.ui.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Immutable
data class TactilePalette(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val insetTrack: Color,
    val outline: Color,
    val charcoal: Color,
    val onCharcoal: Color,
    val orange: Color,
    val orangeSoft: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

object TactilePalettes {
    val Light = TactilePalette(
        isDark = false,
        canvas = Color(0xFFE7E7E5),
        surface = Color(0xFFF6F6F4),
        surfaceElevated = Color(0xFFFFFFFF),
        insetTrack = Color(0xFFDCDCD9),
        outline = Color(0xFFD0CFCB),
        charcoal = Color(0xFF4A433E),
        onCharcoal = Color(0xFFF7F7F5),
        orange = Color(0xFFEB4D1C),
        orangeSoft = Color(0x26EB4D1C),
        emerald = Color(0xFF15803D),
        emeraldSoft = Color(0x1F15803D),
        textPrimary = Color(0xFF3E3834),
        textSecondary = Color(0xFF6F6964),
        textMuted = Color(0xFF938E89)
    )

    val Dark = TactilePalette(
        isDark = true,
        canvas = Color(0xFF121211),
        surface = Color(0xFF1C1C1A),
        surfaceElevated = Color(0xFF252522),
        insetTrack = Color(0xFF2C2B28),
        outline = Color(0xFF343330),
        charcoal = Color(0xFFE6E3DE),
        onCharcoal = Color(0xFF161514),
        orange = Color(0xFFFF5A26),
        orangeSoft = Color(0x2EFF5A26),
        emerald = Color(0xFF22C55E),
        emeraldSoft = Color(0x2422C55E),
        textPrimary = Color(0xFFF2F0EC),
        textSecondary = Color(0xFFA8A39D),
        textMuted = Color(0xFF736F6A)
    )
}

object TactileMetrics {
    val CardRadius: Shape = RoundedCornerShape(24.dp)
    val TileRadius: Shape = RoundedCornerShape(20.dp)
    val PillRadius: Shape = RoundedCornerShape(50)
    val SmallRadius: Shape = RoundedCornerShape(14.dp)
    val ScreenPadding = 16.dp
    val CardPadding = 18.dp
}

val LocalTactilePalette = staticCompositionLocalOf { TactilePalettes.Light }
