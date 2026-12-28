package com.rafi.pblocker.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Blocky geometric 7-segment style digital display matching Blockit's chunky analog readout.
 * Renders crisply at any size without shipping extra font assets.
 */
@Composable
fun AnalogSegmentDisplay(
    text: String,
    color: Color,
    digitHeight: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val digitWidth = digitHeight * 0.56f
    val colonWidth = digitHeight * 0.24f

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(digitHeight * 0.14f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        text.forEach { ch ->
            when (ch) {
                ':' -> ColonGlyph(
                    color = color.copy(alpha = 0.55f),
                    width = colonWidth,
                    height = digitHeight
                )
                in '0'..'9' -> DigitGlyph(
                    digit = ch,
                    color = color,
                    width = digitWidth,
                    height = digitHeight
                )
            }
        }
    }
}

@Composable
private fun ColonGlyph(color: Color, width: Dp, height: Dp) {
    Canvas(modifier = Modifier.width(width).height(height)) {
        val dotSize = size.width * 0.56f
        val left = (size.width - dotSize) / 2f
        drawRect(color, topLeft = Offset(left, size.height * 0.28f), size = Size(dotSize, dotSize))
        drawRect(color, topLeft = Offset(left, size.height * 0.60f), size = Size(dotSize, dotSize))
    }
}

@Composable
private fun DigitGlyph(digit: Char, color: Color, width: Dp, height: Dp) {
    // Segments: A(top), B(top-right), C(bot-right), D(bot), E(bot-left), F(top-left), G(mid)
    val mask = when (digit) {
        '0' -> 0b1111110
        '1' -> 0b0110000
        '2' -> 0b1101101
        '3' -> 0b1111001
        '4' -> 0b0110011
        '5' -> 0b1011011
        '6' -> 0b1011111
        '7' -> 0b1110000
        '8' -> 0b1111111
        '9' -> 0b1111011
        else -> 0
    }

    Canvas(modifier = Modifier.width(width).height(height)) {
        val w = size.width
        val h = size.height
        val t = (w * 0.23f).coerceAtLeast(3f) // Stroke thickness
        val midY = (h - t) / 2f

        // A - Top horizontal
        if ((mask and 0b1000000) != 0) drawRect(color, Offset(0f, 0f), Size(w, t))
        // B - Top right vertical
        if ((mask and 0b0100000) != 0) drawRect(color, Offset(w - t, 0f), Size(t, midY + t))
        // C - Bottom right vertical
        if ((mask and 0b0010000) != 0) drawRect(color, Offset(w - t, midY), Size(t, h - midY))
        // D - Bottom horizontal
        if ((mask and 0b0001000) != 0) drawRect(color, Offset(0f, h - t), Size(w, t))
        // E - Bottom left vertical
        if ((mask and 0b0000100) != 0) drawRect(color, Offset(0f, midY), Size(t, h - midY))
        // F - Top left vertical
        if ((mask and 0b0000010) != 0) drawRect(color, Offset(0f, 0f), Size(t, midY + t))
        // G - Middle horizontal
        if ((mask and 0b0000001) != 0) drawRect(color, Offset(0f, midY), Size(w, t))
    }
}
