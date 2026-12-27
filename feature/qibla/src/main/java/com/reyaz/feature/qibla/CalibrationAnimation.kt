package com.reyaz.feature.qibla

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty

/** A hand that tilts a phone through a figure 8, the motion that calibrates the compass. */
@Composable
internal fun CalibrationAnimation(modifier: Modifier = Modifier) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.compass_figure_8))
    val colors = MaterialTheme.colorScheme
    val content = LocalContentColor.current
    // Fills and lines in the file are named after what they colour. The skin tones stay as drawn.
    val themed = listOf(
        "color_path" to content,
        "color_arrow" to content,
        "color_phone" to colors.onSurface,
        "color_rim" to colors.onSurface,
        "color_screen" to colors.surfaceContainerLowest,
        "color_sleeve" to colors.tertiary
    ).flatMap { (name, color) ->
        listOf(LottieProperty.COLOR, LottieProperty.STROKE_COLOR).map { property ->
            rememberLottieDynamicProperty(property, color.toArgb(), "**", name)
        }
    }
    LottieAnimation(
        composition = composition,
        iterations = LottieConstants.IterateForever,
        dynamicProperties = rememberLottieDynamicProperties(*themed.toTypedArray()),
        modifier = modifier
    )
}
