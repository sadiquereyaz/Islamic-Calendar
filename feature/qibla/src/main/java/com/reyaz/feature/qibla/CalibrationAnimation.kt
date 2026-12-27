package com.reyaz.feature.qibla

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty

/** Asks to calibrate the compass, and shows how. */
@Composable
fun CalibrationHint(
    /** For the words and the sleeve of the hand. */
    accent: Color,
    modifier: Modifier = Modifier
) = Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    modifier = modifier
) {
    CalibrationAnimation(modifier = Modifier.size(104.dp), sleeve = accent)
    Text(
        text = stringResource(com.reyaz.core.sensors.R.string.compass_calibrate),
        style = MaterialTheme.typography.bodyMedium,
        color = accent,
        modifier = Modifier.weight(1f, fill = false)
    )
}

/** A hand that tilts a phone through a figure 8, the motion that calibrates the compass. */
@Composable
internal fun CalibrationAnimation(modifier: Modifier = Modifier, sleeve: Color = MaterialTheme.colorScheme.tertiary) {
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
        "color_sleeve" to sleeve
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
