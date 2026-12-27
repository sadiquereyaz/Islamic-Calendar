package com.reyaz.core.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Where the top of the phone points, in degrees clockwise from magnetic north.
 * [heading] is not wrapped to 0..360, so turning past north animates the short way round.
 */
data class CompassReading(val heading: Float, val isUnreliable: Boolean) {
    /** [heading] between 0 and 360. */
    val bearing: Float get() = normalizeDegrees(heading)
}

/** How much of each new reading is taken in, to steady the needle. */
internal const val SMOOTHING = 0.15f

/** True when the phone can work out a heading. */
fun Context.hasCompass(): Boolean {
    val manager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
    return manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
        (manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null &&
            manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null)
}

/** Listens to the compass while on screen. Null until the first reading, or with no compass. */
@Composable
fun rememberCompassReading(): State<CompassReading?> {
    val context = LocalContext.current
    val reading = remember { mutableStateOf<CompassReading?>(null) }
    LaunchedEffect(context) {
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        var smoothed: Float? = null
        context.rotationFlow().collect { sensor ->
            val rotation = sensor.valueOrNull() ?: return@collect
            // Keep the heading right when the screen is turned sideways.
            val (axisX, axisY) = when (context.displayRotation()) {
                Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            }
            SensorManager.remapCoordinateSystem(rotation.matrix, axisX, axisY, remapped)
            SensorManager.getOrientation(remapped, orientation)
            val next = smoothAngle(smoothed, Math.toDegrees(orientation[0].toDouble()).toFloat(), SMOOTHING)
            smoothed = next
            reading.value = CompassReading(heading = next, isUnreliable = rotation.needsCalibration)
        }
    }
    return reading
}
