package com.rafi.pblocker.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object TactileIcons {
    private val solid = SolidColor(Color.White)

    // Shield Stopwatch (Dashboard tab)
    val ShieldTimer: ImageVector by lazy {
        vector("ShieldTimer") {
            path(fill = solid) {
                moveTo(9f, 2f); horizontalLineTo(15f); verticalLineTo(4f); horizontalLineTo(9f); close()
            }
            path(stroke = solid, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 5f)
                curveTo(16.5f, 5f, 19.5f, 8.2f, 19.5f, 12.5f)
                curveTo(19.5f, 16.8f, 16.5f, 20f, 12f, 20f)
                curveTo(7.5f, 20f, 4.5f, 16.8f, 4.5f, 12.5f)
                curveTo(4.5f, 8.2f, 7.5f, 5f, 12f, 5f); close()
                moveTo(12f, 9f); lineTo(12f, 12.5f); lineTo(14.5f, 14f)
            }
        }
    }

    // Suitcase / Toolkit (Setup tab - matches Blockit icon 2)
    val Toolkit: ImageVector by lazy {
        vector("Toolkit") {
            path(stroke = solid, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8.5f, 6.5f); verticalLineTo(4.5f); horizontalLineTo(15.5f); verticalLineTo(6.5f)
                moveTo(4f, 7f); horizontalLineTo(20f); verticalLineTo(19f); horizontalLineTo(4f); close()
                moveTo(9f, 7f); verticalLineTo(19f)
                moveTo(15f, 7f); verticalLineTo(19f)
            }
        }
    }

    // 4-Square Grid (Rules tab - matches Blockit icon 3)
    val GridRules: ImageVector by lazy {
        vector("GridRules") {
            path(fill = solid) {
                moveTo(4f, 4f); horizontalLineTo(10.5f); verticalLineTo(10.5f); horizontalLineTo(4f); close()
                moveTo(13.5f, 4f); horizontalLineTo(20f); verticalLineTo(10.5f); horizontalLineTo(13.5f); close()
                moveTo(4f, 13.5f); horizontalLineTo(10.5f); verticalLineTo(20f); horizontalLineTo(4f); close()
                moveTo(13.5f, 13.5f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(13.5f); close()
            }
        }
    }

    // Bar Chart (Logs & Stats tab - matches Blockit icon 4)
    val StatsBars: ImageVector by lazy {
        vector("StatsBars") {
            path(fill = solid) {
                moveTo(5f, 11f); horizontalLineTo(8.5f); verticalLineTo(19.5f); horizontalLineTo(5f); close()
                moveTo(10.5f, 5f); horizontalLineTo(14f); verticalLineTo(19.5f); horizontalLineTo(10.5f); close()
                moveTo(16f, 14f); horizontalLineTo(19.5f); verticalLineTo(19.5f); horizontalLineTo(16f); close()
            }
        }
    }

    // Solid Play Triangle (Slide to Start thumb)
    val PlaySolid: ImageVector by lazy {
        vector("PlaySolid") {
            path(fill = solid) {
                moveTo(8f, 6f); lineTo(18f, 12f); lineTo(8f, 18f); close()
            }
        }
    }

    // Padlock (Lockdown & strict tile icon)
    val PadlockSolid: ImageVector by lazy {
        vector("PadlockSolid") {
            path(stroke = solid, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8.5f, 10.5f); verticalLineTo(7.5f)
                curveTo(8.5f, 5.2f, 10f, 4f, 12f, 4f)
                curveTo(14f, 4f, 15.5f, 5.2f, 15.5f, 7.5f)
                verticalLineTo(10.5f)
            }
            path(fill = solid) {
                moveTo(5.5f, 10.5f); horizontalLineTo(18.5f); verticalLineTo(20f); horizontalLineTo(5.5f); close()
            }
        }
    }

    // 3 Horizontal Analog Grip Lines (Pull-the-Lever handle)
    val GripLines: ImageVector by lazy {
        vector("GripLines") {
            path(stroke = solid, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 7.5f); horizontalLineTo(18f)
                moveTo(5f, 12f); horizontalLineTo(19f)
                moveTo(7f, 16.5f); horizontalLineTo(17f)
            }
        }
    }

    // Wrench (Accessibility & Setup section header)
    val Wrench: ImageVector by lazy {
        vector("Wrench") {
            path(stroke = solid, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(14.5f, 6.5f)
                curveTo(13f, 8f, 13f, 10f, 14.5f, 11.5f)
                curveTo(16f, 13f, 18f, 13f, 19.5f, 11.5f)
                moveTo(13.5f, 11f); lineTo(5f, 19.5f)
                moveTo(17f, 4.5f); lineTo(14.5f, 7f)
                moveTo(20f, 7.5f); lineTo(17.5f, 10f)
            }
        }
    }

    // User Circle (Top-right Profile / Settings drawer button)
    val UserCircle: ImageVector by lazy {
        vector("UserCircle") {
            path(stroke = solid, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f)
                curveTo(17f, 3f, 21f, 7f, 21f, 12f)
                curveTo(21f, 17f, 17f, 21f, 12f, 21f)
                curveTo(7f, 21f, 3f, 17f, 3f, 12f)
                curveTo(3f, 7f, 7f, 3f, 12f, 3f); close()
                moveTo(12f, 8.5f)
                curveTo(13.5f, 8.5f, 14.5f, 9.5f, 14.5f, 11f)
                curveTo(14.5f, 12.5f, 13.5f, 13.5f, 12f, 13.5f)
                curveTo(10.5f, 13.5f, 9.5f, 12.5f, 9.5f, 11f)
                curveTo(9.5f, 9.5f, 10.5f, 8.5f, 12f, 8.5f)
                moveTo(7f, 18.5f)
                curveTo(8.3f, 16.5f, 10f, 15.8f, 12f, 15.8f)
                curveTo(14f, 15.8f, 15.7f, 16.5f, 17f, 18.5f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        vector("ChevronUp") {
            path(stroke = solid, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 14.5f); lineTo(12f, 8.5f); lineTo(18f, 14.5f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        vector("ChevronDown") {
            path(stroke = solid, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 9.5f); lineTo(12f, 15.5f); lineTo(18f, 9.5f)
            }
        }
    }

    val Gear: ImageVector by lazy {
        vector("Gear") {
            path(stroke = solid, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 8.5f)
                curveTo(13.9f, 8.5f, 15.5f, 10.1f, 15.5f, 12f)
                curveTo(15.5f, 13.9f, 13.9f, 15.5f, 12f, 15.5f)
                curveTo(10.1f, 15.5f, 8.5f, 13.9f, 8.5f, 12f)
                curveTo(8.5f, 10.1f, 10.1f, 8.5f, 12f, 8.5f)
                moveTo(12f, 3f); verticalLineTo(5.5f)
                moveTo(12f, 18.5f); verticalLineTo(21f)
                moveTo(3f, 12f); horizontalLineTo(5.5f)
                moveTo(18.5f, 12f); horizontalLineTo(21f)
                moveTo(5.6f, 5.6f); lineTo(7.4f, 7.4f)
                moveTo(16.6f, 16.6f); lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f); lineTo(16.6f, 7.4f)
                moveTo(7.4f, 16.6f); lineTo(5.6f, 18.4f)
            }
        }
    }

    val TourSteps: ImageVector by lazy {
        vector("TourSteps") {
            path(fill = solid) {
                moveTo(5f, 15f); horizontalLineTo(9f); verticalLineTo(19f); horizontalLineTo(5f); close()
                moveTo(10f, 10f); horizontalLineTo(14f); verticalLineTo(14f); horizontalLineTo(10f); close()
                moveTo(15f, 5f); horizontalLineTo(19f); verticalLineTo(9f); horizontalLineTo(15f); close()
            }
        }
    }

    private inline fun vector(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }
}
