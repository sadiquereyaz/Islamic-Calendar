package com.reyaz.feature.qibla

import android.hardware.GeomagneticField
import android.location.Location
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.reyaz.core.sensors.Orientation
import com.reyaz.core.sensors.SensorReading
import com.reyaz.core.sensors.orientationFlow
import com.reyaz.core.sensors.shortestTurn
import com.reyaz.core.sensors.valueOrNull
import kotlin.math.abs

/** What stays the same for as long as the user does not move: where the Kaaba is from here. */
data class QiblaPlace(
    /** Degrees clockwise from true north. */
    val bearing: Float,
    val distanceKm: Float,
    /** How far magnetic north is off true north here. */
    val declination: Float
) {
    companion object {
        fun from(latitude: Double, longitude: Double) = QiblaPlace(
            bearing = QiblaDirection.from(latitude, longitude).toFloat(),
            distanceKm = FloatArray(1).also {
                Location.distanceBetween(latitude, longitude, QiblaDirection.KAABA_LATITUDE, QiblaDirection.KAABA_LONGITUDE, it)
            }[0] / 1000f,
            declination = GeomagneticField(latitude.toFloat(), longitude.toFloat(), 0f, System.currentTimeMillis()).declination
        )
    }
}

/** Where the Qibla is from the way the phone is held now. */
data class QiblaReading(
    val place: QiblaPlace,
    /** Degrees from true north, not wrapped to 0..360, so turning past north animates the short way. */
    val heading: Float,
    val isAligned: Boolean,
    val orientation: Orientation
) {
    /** Negative to turn left, positive to turn right. */
    val turn: Float get() = shortestTurn(heading, place.bearing)
}

/** Facing the Qibla begins within the first of these many degrees and ends beyond the second, so it does not flicker. */
private const val ALIGN_WITHIN = 3f
private const val ALIGN_UNTIL = 5f

internal fun isAligned(turn: Float, wasAligned: Boolean): Boolean =
    abs(turn) <= if (wasAligned) ALIGN_UNTIL else ALIGN_WITHIN

/** Follows the Qibla while on screen, and vibrates when the user comes to face it. Null until the first reading. */
@Composable
fun rememberQiblaReading(latitude: Double, longitude: Double): State<SensorReading<QiblaReading>?> {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val haptics = LocalHapticFeedback.current
    val reading = remember(latitude, longitude) { mutableStateOf<SensorReading<QiblaReading>?>(null) }
    LaunchedEffect(context, lifecycle, latitude, longitude) {
        val place = QiblaPlace.from(latitude, longitude)
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            context.orientationFlow().collect { sensor ->
                val orientation = sensor.valueOrNull()
                if (orientation == null) {
                    reading.value = SensorReading.Unavailable
                    return@collect
                }
                val heading = orientation.azimuth + place.declination
                val wasAligned = reading.value.valueOrNull()?.isAligned == true
                val aligned = isAligned(shortestTurn(heading, place.bearing), wasAligned)
                reading.value = SensorReading.Value(QiblaReading(place, heading, aligned, orientation))
                if (aligned && !wasAligned) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }
    return reading
}
