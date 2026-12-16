package com.hazem.familyhealth.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import com.hazem.familyhealth.data.settings.AppFont
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Teal700,
    onPrimary = Color.White,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TealOnContainerLight,
    secondary = Sage,
    onSecondary = SageOnLight,
    secondaryContainer = SageContainerLight,
    onSecondaryContainer = SageOnContainerLight,
    tertiary = CatRadiologyLight,
    onTertiary = Color.White,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = BackgroundLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = OutlineVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = CardLight,
    surfaceContainerLow = Color(0xFFF4F7FA),
    surfaceContainer = Color(0xFFEEF2F6),
    surfaceContainerHigh = Color(0xFFE8EDF2),
    surfaceContainerHighest = OutlineVariantLight,
    surfaceBright = CardLight,
    surfaceDim = Color(0xFFDDE3EA),
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = TealDark,
    onPrimary = TealOnDark,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = TealOnContainerDark,
    secondary = SageDark,
    onSecondary = SageOnDark,
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = SageOnContainerDark,
    tertiary = CatRadiologyDark,
    onTertiary = BackgroundDark,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = BackgroundDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = OutlineVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = CardDark,
    surfaceContainerLow = Color(0xFF172033),
    surfaceContainer = CardDark,
    surfaceContainerHigh = Color(0xFF263347),
    surfaceContainerHighest = Color(0xFF2E3B50),
    surfaceBright = Color(0xFF2E3B50),
    surfaceDim = BackgroundDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    onError = BackgroundDark,
)

/** Colors that Material3 has no slot for: status colors and the per-category accents. */
@Immutable
data class ExtendedColors(
    val card: Color,
    val success: Color,
    val warning: Color,
    val catVisit: Color,
    val catPharmacy: Color,
    val catLabs: Color,
    val catRadiology: Color,
    val catSurgery: Color,
)

private val LightExtended = ExtendedColors(
    card = CardLight,
    success = SuccessLight,
    warning = WarningLight,
    catVisit = CatVisitLight,
    catPharmacy = CatPharmacyLight,
    catLabs = CatLabsLight,
    catRadiology = CatRadiologyLight,
    catSurgery = CatSurgeryLight,
)

private val DarkExtended = ExtendedColors(
    card = CardDark,
    success = SuccessDark,
    warning = WarningDark,
    catVisit = CatVisitDark,
    catPharmacy = CatPharmacyDark,
    catLabs = CatLabsDark,
    catRadiology = CatRadiologyDark,
    catSurgery = CatSurgeryDark,
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtended }

@Composable
fun FamilyHealthTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    font: AppFont = AppFont.TAJAWAL,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    val extended = if (darkTheme) DarkExtended else LightExtended
    val typography = remember(font) { appTypography(font.fontFamily()) }
    CompositionLocalProvider(LocalExtendedColors provides extended) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            shapes = AppShapes,
            content = content,
        )
    }
}

/** Shortcut: `FamilyHealthTheme.extended.catVisit` */
object FamilyHealthTheme {
    val extended: ExtendedColors
        @Composable get() = LocalExtendedColors.current
}
