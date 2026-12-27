package com.reyaz.feature.qibla

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.reyaz.core.location.leftToRight
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** "You are facing the Qibla", or which way to turn and how far. */
@Composable
fun QiblaReading.instruction(): String {
    val degrees = leftToRight("${abs(turn).roundToInt()}°")
    return when {
        isAligned -> stringResource(R.string.facing_qibla)
        turn > 0 -> stringResource(R.string.turn_right, degrees)
        else -> stringResource(R.string.turn_left, degrees)
    }
}

@Composable
fun QiblaPlace.bearingLabel(): String = stringResource(R.string.qibla_direction, leftToRight("${bearing.roundToInt()}°"))

@Composable
fun QiblaPlace.distanceLabel(): String = stringResource(
    R.string.distance_to_makkah,
    NumberFormat.getIntegerInstance(Locale.ROOT).apply { isGroupingUsed = true }.format(distanceKm.roundToInt())
)
