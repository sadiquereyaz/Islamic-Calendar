package com.reyaz.qibla.ui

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

/** A quiet night: ivory on near-black green, with gold kept for the Qibla and what can be tapped. */
val Night = Color(0xFF07100E)
val Ivory = Color(0xFFF3EDDC)
val Gold = Color(0xFFD9B66B)
private val Mist = Color(0xFFA7B0A6)
private val Raised = Color(0xFF14201C)

val QiblaPalette = QiblaColors(ink = Ivory, accent = Gold, mat = Color(0xFF12352C))

private val Scheme = darkColorScheme(
    primary = Gold,
    onPrimary = Night,
    secondary = Gold,
    onSecondary = Night,
    secondaryContainer = Color(0xFF2B3A30),
    onSecondaryContainer = Ivory,
    background = Night,
    onBackground = Ivory,
    surface = Night,
    onSurface = Ivory,
    surfaceVariant = Raised,
    onSurfaceVariant = Mist,
    surfaceContainerLowest = Night,
    surfaceContainerLow = Raised,
    surfaceContainer = Raised,
    surfaceContainerHigh = Raised,
    surfaceContainerHighest = Color(0xFF1C2A25),
    outline = Mist,
    outlineVariant = Color(0xFF26332E)
)

private val Type = Typography().run {
    copy(
        displayLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Light, fontSize = 72.sp, lineHeight = 80.sp),
        headlineSmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal, fontSize = 24.sp, lineHeight = 32.sp),
        titleMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal, fontSize = 20.sp, lineHeight = 28.sp)
    )
}

@Composable
fun QiblaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = Type) {
        CompositionLocalProvider(LocalContentColor provides Ivory) { WithoutRipple(content) }
    }
}
