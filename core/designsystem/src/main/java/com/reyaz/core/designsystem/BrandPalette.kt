package com.reyaz.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** The colours that tell one app from another. Neutral and error colours are shared by all of them. */
@Immutable
data class BrandColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val inversePrimary: Color
) {
    internal fun applyTo(neutral: ColorScheme): ColorScheme = neutral.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        inversePrimary = inversePrimary
    )
}

@Immutable
data class BrandPalette(val light: BrandColors, val dark: BrandColors) {
    companion object {
        /** Olive and teal, for the Hijri calendar. */
        val Calendar = BrandPalette(
            light = BrandColors(
                primary = Color(0xFF5B631E),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFDFE995),
                onPrimaryContainer = Color(0xFF434B05),
                secondary = Color(0xFF5E6144),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFE3E5C1),
                onSecondaryContainer = Color(0xFF46492F),
                tertiary = Color(0xFF3B665B),
                onTertiary = Color(0xFFFFFFFF),
                tertiaryContainer = Color(0xFFBEECDD),
                onTertiaryContainer = Color(0xFF224E43),
                inversePrimary = Color(0xFFC3CD7B)
            ),
            dark = BrandColors(
                primary = Color(0xFFC3CD7B),
                onPrimary = Color(0xFF2E3400),
                primaryContainer = Color(0xFF434B05),
                onPrimaryContainer = Color(0xFFDFE995),
                secondary = Color(0xFFC7C9A7),
                onSecondary = Color(0xFF2F321A),
                secondaryContainer = Color(0xFF46492F),
                onSecondaryContainer = Color(0xFFE3E5C1),
                tertiary = Color(0xFFA2D0C1),
                onTertiary = Color(0xFF06372D),
                tertiaryContainer = Color(0xFF224E43),
                onTertiaryContainer = Color(0xFFBEECDD),
                inversePrimary = Color(0xFF5B631E)
            )
        )
    }
}
