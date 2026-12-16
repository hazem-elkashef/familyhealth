package com.hazem.familyhealth.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.settings.AppFont

val TajawalFamily = FontFamily(
    Font(R.font.tajawal_light, FontWeight.Light),
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    // Tajawal has no SemiBold; Bold covers both
    Font(R.font.tajawal_bold, FontWeight.SemiBold),
    Font(R.font.tajawal_bold, FontWeight.Bold),
)

val CairoFamily = FontFamily(
    Font(R.font.cairo_light, FontWeight.Light),
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_medium, FontWeight.Medium),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
)

fun AppFont.fontFamily(): FontFamily = when (this) {
    AppFont.TAJAWAL -> TajawalFamily
    AppFont.CAIRO -> CairoFamily
    AppFont.SYSTEM -> FontFamily.Default
}

/**
 * Material3 type scale using the chosen family, with slightly heavier titles and
 * a little more line height for comfortable reading of long records.
 */
fun appTypography(family: FontFamily): Typography {
    val base = Typography()
    fun TextStyle.f(weight: FontWeight? = null, size: Int? = null, lineHeight: Int? = null) = copy(
        fontFamily = family,
        fontWeight = weight ?: fontWeight,
        fontSize = size?.sp ?: fontSize,
        lineHeight = lineHeight?.sp ?: this.lineHeight,
    )
    return Typography(
        displayLarge = base.displayLarge.f(),
        displayMedium = base.displayMedium.f(),
        displaySmall = base.displaySmall.f(),
        headlineLarge = base.headlineLarge.f(FontWeight.Bold),
        headlineMedium = base.headlineMedium.f(FontWeight.Bold),
        headlineSmall = base.headlineSmall.f(FontWeight.Bold),
        titleLarge = base.titleLarge.f(FontWeight.Bold, size = 21),
        titleMedium = base.titleMedium.f(FontWeight.SemiBold),
        titleSmall = base.titleSmall.f(FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.f(lineHeight = 26),
        bodyMedium = base.bodyMedium.f(lineHeight = 22),
        bodySmall = base.bodySmall.f(lineHeight = 18),
        labelLarge = base.labelLarge.f(FontWeight.SemiBold),
        labelMedium = base.labelMedium.f(FontWeight.Medium),
        labelSmall = base.labelSmall.f(FontWeight.Medium),
    )
}
