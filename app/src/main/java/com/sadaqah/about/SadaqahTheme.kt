package com.sadaqah.about

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** Brand palette of the Sadaqah initiative (see brand-notes.md for contrast rules). */
object SadaqahBrand {
    val Primary = Color(0xFF0B6B4A)   // mark, buttons, headings — 6.0:1 on Background
    val Deep = Color(0xFF0E3E31)      // wordmark — 11.0:1
    val Secondary = Color(0xFF16A34A) // large areas only, never small text
    val Sand = Color(0xFFC9A24D)      // decoration only
    val Ink = Color(0xFF1F2D2A)       // body text — 13.2:1
    val Background = Color(0xFFF4F6F3)
}

@Immutable
internal data class SadaqahColors(
    val background: Color,
    val surface: Color,
    val onSurface: Color,
    val muted: Color,
    val accent: Color,
    val accentSoft: Color,
    val headerTop: Color,
    val headerBottom: Color,
    val divider: Color,
)

internal val LightSadaqahColors = SadaqahColors(
    background = SadaqahBrand.Background,
    surface = Color.White,
    onSurface = SadaqahBrand.Ink,
    muted = Color(0xFF52615C),
    accent = SadaqahBrand.Primary,
    accentSoft = Color(0xFFE3EFE9),
    headerTop = Color(0xFF0E7A55),
    headerBottom = SadaqahBrand.Deep,
    divider = Color(0xFFE1E8E4),
)

internal val DarkSadaqahColors = SadaqahColors(
    background = Color(0xFF0C1714),
    surface = Color(0xFF14231F),
    onSurface = Color(0xFFE7EFEB),
    muted = Color(0xFFA3B4AE),
    accent = Color(0xFF5CC497),        // lighter green: 7:1 on the dark surface
    accentSoft = Color(0xFF1D3A31),
    headerTop = Color(0xFF0B6B4A),
    headerBottom = Color(0xFF0A2E24),
    divider = Color(0xFF223631),
)

@Composable
internal fun rememberSadaqahColors(): SadaqahColors =
    if (isSystemInDarkTheme()) DarkSadaqahColors else LightSadaqahColors

/**
 * Tajawal, loaded from `assets/fonts/` so this package needs no R class
 * and can be dropped into any app unchanged.
 */
@OptIn(ExperimentalTextApi::class)
@Composable
internal fun rememberTajawal(): FontFamily {
    val assets = LocalContext.current.assets
    return remember(assets) {
        FontFamily(
            Font("fonts/tajawal_regular.ttf", assets, FontWeight.Normal),
            Font("fonts/tajawal_medium.ttf", assets, FontWeight.Medium),
            Font("fonts/tajawal_bold.ttf", assets, FontWeight.Bold),
        )
    }
}
