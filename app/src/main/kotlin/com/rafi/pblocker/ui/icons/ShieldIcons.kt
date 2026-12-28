package com.rafi.pblocker.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object ShieldIcons {

    private val strokeBrush = SolidColor(Color.White)

    val ShieldCheck: ImageVector by lazy {
        vector("ShieldCheck") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.5f)
                lineTo(19.5f, 5.8f)
                verticalLineTo(11.5f)
                curveTo(19.5f, 16.5f, 16.3f, 20.5f, 12f, 22f)
                curveTo(7.7f, 20.5f, 4.5f, 16.5f, 4.5f, 11.5f)
                verticalLineTo(5.8f)
                close()
            }
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 12.2f)
                lineTo(11.2f, 14.4f)
                lineTo(15.5f, 9.8f)
            }
        }
    }

    val ShieldOff: ImageVector by lazy {
        vector("ShieldOff") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.5f)
                lineTo(19.5f, 5.8f)
                verticalLineTo(11.5f)
                curveTo(19.5f, 16.5f, 16.3f, 20.5f, 12f, 22f)
                curveTo(7.7f, 20.5f, 4.5f, 16.5f, 4.5f, 11.5f)
                verticalLineTo(5.8f)
                close()
            }
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(9.5f, 9.5f)
                lineTo(14.5f, 14.5f)
                moveTo(14.5f, 9.5f)
                lineTo(9.5f, 14.5f)
            }
        }
    }

    val Sliders: ImageVector by lazy {
        vector("Sliders") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4f, 6f); lineTo(20f, 6f)
                moveTo(4f, 12f); lineTo(20f, 12f)
                moveTo(4f, 18f); lineTo(20f, 18f)
                moveTo(9f, 4f); lineTo(9f, 8f)
                moveTo(15f, 10f); lineTo(15f, 14f)
                moveTo(11f, 16f); lineTo(11f, 20f)
            }
        }
    }

    val Layers: ImageVector by lazy {
        vector("Layers") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); lineTo(21f, 7.5f); lineTo(12f, 12f); lineTo(3f, 7.5f); close()
                moveTo(3f, 12f); lineTo(12f, 16.5f); lineTo(21f, 12f)
                moveTo(3f, 16.5f); lineTo(12f, 21f); lineTo(21f, 16.5f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        vector("Lock") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 11f); lineTo(18f, 11f); lineTo(18f, 20f); lineTo(6f, 20f); close()
                moveTo(8.5f, 11f); verticalLineTo(7.5f)
                curveTo(8.5f, 5.3f, 10f, 4f, 12f, 4f)
                curveTo(14f, 4f, 15.5f, 5.3f, 15.5f, 7.5f)
                verticalLineTo(11f)
            }
        }
    }

    val Terminal: ImageVector by lazy {
        vector("Terminal") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
                moveTo(8f, 10f); lineTo(11f, 12.5f); lineTo(8f, 15f)
                moveTo(13f, 15f); lineTo(16.5f, 15f)
            }
        }
    }

    val Power: ImageVector by lazy {
        vector("Power") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 3f); lineTo(12f, 11f)
                moveTo(6.8f, 6.5f)
                curveTo(4.2f, 8.8f, 3.8f, 12.8f, 5.7f, 15.8f)
                curveTo(7.8f, 19f, 12f, 20.2f, 15.5f, 18.8f)
                curveTo(19f, 17.3f, 20.6f, 13.4f, 19.3f, 9.8f)
                curveTo(18.7f, 8.4f, 18f, 7.3f, 17.2f, 6.5f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        vector("Refresh") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 12f)
                curveTo(20f, 16.4f, 16.4f, 20f, 12f, 20f)
                curveTo(7.6f, 20f, 4f, 16.4f, 4f, 12f)
                curveTo(4f, 7.6f, 7.6f, 4f, 12f, 4f)
                curveTo(15f, 4f, 17.6f, 5.6f, 19f, 8f)
                moveTo(19.5f, 4f); lineTo(19.5f, 8.5f); lineTo(15f, 8.5f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        vector("Plus") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        vector("Trash") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(9f, 7f); verticalLineTo(4f); horizontalLineTo(15f); verticalLineTo(7f)
                moveTo(7f, 7f); lineTo(8f, 20f); lineTo(16f, 20f); lineTo(17f, 7f)
            }
        }
    }

    val Send: ImageVector by lazy {
        vector("Send") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 3f); lineTo(10f, 14f)
                moveTo(21f, 3f); lineTo(14f, 21f); lineTo(10f, 14f); lineTo(3f, 10f); close()
            }
        }
    }

    val Check: ImageVector by lazy {
        vector("Check") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12.5f); lineTo(9.5f, 17f); lineTo(19f, 7f)
            }
        }
    }

    val Alert: ImageVector by lazy {
        vector("Alert") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.5f); lineTo(21f, 19.5f); lineTo(3f, 19.5f); close()
                moveTo(12f, 9.5f); lineTo(12f, 14f)
                moveTo(12f, 17f); lineTo(12f, 17.2f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        vector("Eye") {
            path(
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2.5f, 12f)
                curveTo(5f, 7.5f, 8.2f, 5.5f, 12f, 5.5f)
                curveTo(15.8f, 5.5f, 19f, 7.5f, 21.5f, 12f)
                curveTo(19f, 16.5f, 15.8f, 18.5f, 12f, 18.5f)
                curveTo(8.2f, 18.5f, 5f, 16.5f, 2.5f, 12f)
                close()
                moveTo(12f, 10f)
                curveTo(13.1f, 10f, 14f, 10.9f, 14f, 12f)
                curveTo(14f, 13.1f, 13.1f, 14f, 12f, 14f)
                curveTo(10.9f, 14f, 10f, 13.1f, 10f, 12f)
                curveTo(10f, 10.9f, 10.9f, 10f, 12f, 10f)
            }
        }
    }

    private inline fun vector(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }
}
