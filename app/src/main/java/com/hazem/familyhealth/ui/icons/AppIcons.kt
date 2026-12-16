package com.hazem.familyhealth.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Custom icons that Material Icons doesn't provide. */
object AppIcons {

    /** Chest X-ray: rounded frame, spine and ribs. Used for the Radiology category. */
    val XRay: ImageVector by lazy {
        ImageVector.Builder(
            name = "XRay",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Frame
                moveTo(6f, 3f)
                lineTo(18f, 3f)
                curveTo(19.66f, 3f, 21f, 4.34f, 21f, 6f)
                lineTo(21f, 18f)
                curveTo(21f, 19.66f, 19.66f, 21f, 18f, 21f)
                lineTo(6f, 21f)
                curveTo(4.34f, 21f, 3f, 19.66f, 3f, 18f)
                lineTo(3f, 6f)
                curveTo(3f, 4.34f, 4.34f, 3f, 6f, 3f)
                close()
                // Spine
                moveTo(12f, 6f)
                lineTo(12f, 18f)
                // Ribs
                moveTo(7.5f, 8.8f)
                curveTo(9.2f, 8f, 10.8f, 8f, 12f, 8.6f)
                moveTo(16.5f, 8.8f)
                curveTo(14.8f, 8f, 13.2f, 8f, 12f, 8.6f)
                moveTo(7.5f, 12f)
                curveTo(9.2f, 11.2f, 10.8f, 11.2f, 12f, 11.8f)
                moveTo(16.5f, 12f)
                curveTo(14.8f, 11.2f, 13.2f, 11.2f, 12f, 11.8f)
                moveTo(8.5f, 15.2f)
                curveTo(9.8f, 14.5f, 11f, 14.5f, 12f, 15f)
                moveTo(15.5f, 15.2f)
                curveTo(14.2f, 14.5f, 13f, 14.5f, 12f, 15f)
            }
        }.build()
    }
}
