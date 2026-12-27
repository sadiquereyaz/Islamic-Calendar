package com.reyaz.namaztime.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.reyaz.core.ui.WithoutRipple
import com.reyaz.feature.qibla.QiblaColors

val Sun = Color(0xFFFFD08A)
private val NightBlue = Color(0xFF0B1030)
private val Raised = Color(0xFF1E2650)
/** For times when salah is not offered. */
val Caution = Color(0xFFFFB3A0)
/** White that steps back. Still readable on every sky. */
private val Soft = Color(0xFFE3E7F5)

val SkyQiblaColors = QiblaColors(ink = Color.White, accent = Sun, mat = Raised)

/** White on the sky, with the sun's colour for what matters now. Screens draw the sky themselves. */
private val Scheme = darkColorScheme(
    primary = Sun,
    onPrimary = NightBlue,
    secondaryContainer = Sun,
    onSecondaryContainer = NightBlue,
    background = NightBlue,
    onBackground = Color.White,
    surface = NightBlue,
    onSurface = Color.White,
    surfaceVariant = Raised,
    onSurfaceVariant = Soft,
    // Dialogs are lifted with this. The primary colour would turn them brown.
    surfaceTint = Color(0xFF8FA3D9),
    error = Color(0xFFFF6B6B),
    // The chosen parts of the time picker.
    primaryContainer = Color(0xFF3A4A86),
    onPrimaryContainer = Color.White,
    tertiaryContainer = Color(0xFF3A4A86),
    onTertiaryContainer = Color.White,
    surfaceContainerLowest = Raised,
    surfaceContainerLow = Raised,
    surfaceContainer = Raised,
    surfaceContainerHigh = Raised,
    surfaceContainerHighest = Raised,
    outline = Soft,
    outlineVariant = Color(0x40FFFFFF)
)

private fun sans(weight: FontWeight, size: Int, line: Int) =
    TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private val Type = Typography().copy(
    displayLarge = sans(FontWeight.Thin, 76, 84),
    displayMedium = sans(FontWeight.Light, 50, 58),
    displaySmall = sans(FontWeight.Light, 34, 42),
    headlineSmall = sans(FontWeight.Light, 24, 32),
    titleMedium = sans(FontWeight.Normal, 18, 26)
)

@Composable
fun NamazTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = Type) {
        CompositionLocalProvider(LocalContentColor provides Color.White) { WithoutRipple(content) }
    }
}
