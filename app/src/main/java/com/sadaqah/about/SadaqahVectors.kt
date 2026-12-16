// Generated from the Sadaqah brand kit — do not edit by hand.
package com.sadaqah.about

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Brand vectors. Drawn in black; tint them with ColorFilter.tint(...). */
internal object SadaqahVectors {

    /** The Sadaqah mark (two interlocking leaves). */
    val Mark: ImageVector by lazy {
        ImageVector.Builder(
            name = "SadaqahMark",
            defaultWidth = 32.7.dp,
            defaultHeight = 48.dp,
            viewportWidth = 490.29f,
            viewportHeight = 719.77f,
        ).addPath(
            pathData = addPathNodes(MARK_PATH),
            fill = SolidColor(Color.Black),
        ).build()
    }

    val Free: ImageVector by lazy { strokeIcon("Free", FREE_PATH) }
    val NoAds: ImageVector by lazy { strokeIcon("NoAds", NO_ADS_PATH) }
    val Safe: ImageVector by lazy { strokeIcon("Safe", SAFE_PATH) }
    val Ongoing: ImageVector by lazy { strokeIcon("Ongoing", ONGOING_PATH) }

    /** Back arrow pointing right (the screen is always right-to-left). */
    val BackRtl: ImageVector by lazy { strokeIcon("Back", "M27 12l12 12-12 12M39 24H9", width = 4f) }
    /** Chevron pointing left (= "forward" in right-to-left). */
    val ChevronRtl: ImageVector by lazy { strokeIcon("Chevron", "M29 12L17 24l12 12", width = 4f) }
    val Check: ImageVector by lazy { strokeIcon("Check", "M12 25l8 8 16-17", width = 4.5f) }

    private fun strokeIcon(name: String, path: String, width: Float = 3.5f): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 48f,
            viewportHeight = 48f,
        ).addPath(
            pathData = addPathNodes(path),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Butt,
            strokeLineJoin = StrokeJoin.Miter,
            strokeLineMiter = 6f,
        ).build()

    private const val MARK_PATH = "M59.01 462.23C45.25 448.47 34.11 431.35 24.75 414.15C-19.71 332.49 -2.58 236.46 62.59 171.28L233.88 0C238.2 2.79 241.3 6.44 244.74 9.87L303.08 68.22C300.92 72.06 297.87 75.23 294.71 78.4L141.72 231.38C140.06 233.05 138.15 235.98 136.36 238C108.15 269.82 94.59 314.59 107.34 356.21C113.68 376.89 127.13 394.94 142.27 410.02C149.91 417.63 162.51 432.76 172.03 436.7L323.37 285.36C331.08 290.11 335.8 302.26 338.86 310.53C349.88 340.38 342.69 376.93 320.12 399.5L159.45 560.17C154.48 557.16 141.03 544.26 136.53 539.75L59.01 462.23ZM133.83 651.67C136.84 645.67 145.61 638.71 150.68 633.9C160.89 624.2 170.32 613.55 180.27 603.59L320.38 463.48C320.57 463.29 320.21 462.94 320.27 462.67C320.54 461.34 328.65 453.52 330.11 452.05C339.51 442.56 349.77 433.45 358.17 423.04C379.6 396.52 391.75 360.73 386.49 326.81C384.61 314.71 381.93 302.09 375.86 291.25C368.5 278.1 360.6 266.38 350.16 255.37C342.19 246.98 330.95 232.97 321.3 227.3L169.85 378.75C162.62 375.27 153.5 356.62 151.17 348.43C149.49 342.54 147.65 336.72 147.12 330.5C145 305.58 155.99 279.82 173.46 262.35L331.12 104.7C335.38 106.43 337.48 109.63 340.48 112.63L431.43 203.58C446.3 218.45 458.67 236.81 467.85 255.6C472.88 265.9 477.78 276.21 481.53 287.07C494.92 325.86 492.11 372.44 478.83 410.77C475.85 419.38 471.7 427.65 467.9 435.91C458.32 456.76 445.73 477.44 429.46 493.71L203.39 719.77C199.23 717.61 196.82 714.66 193.58 711.42L133.83 651.67Z"
    private const val FREE_PATH = "M6 16h36v7H6zM9 23v18h30V23M24 16v25M24 16c-3-8-12-8-12-3.5 0 3 5 3.5 12 3.5zM24 16c3-8 12-8 12-3.5 0 3-5 3.5-12 3.5z"
    private const val NO_ADS_PATH = "M41.15 11.23L41.67 11.51L42.12 11.88L42.49 12.33L42.77 12.85L42.94 13.41L43 14L43 34L42.94 34.59L42.77 35.15L42.49 35.67L42.12 36.12L41.67 36.49L41.15 36.77L40.59 36.94L40 37L19 37M6.85 36.77L6.33 36.49L5.88 36.12L5.51 35.67L5.23 35.15L5.06 34.59L5 34L5 14L5.06 13.41L5.23 12.85L5.51 12.33L5.88 11.88L6.33 11.51L6.85 11.23L7.41 11.06L8 11L29 11M12 19L22.25 19M12 25L17 25M29.25 25L36 25M24 31L30 31M12 38L36 10"
    private const val SAFE_PATH = "M24 5l16 6v13c0 9-7 15-16 19C15 39 8 33 8 24V11zM16.5 24.5l5.5 5.5 10-11"
    private const val ONGOING_PATH = "M24 5C24 5 11 19 11 28a13 13 0 0 0 26 0C37 19 24 5 24 5zM18 30a6.5 6.5 0 0 0 6.5 6.5"
}
