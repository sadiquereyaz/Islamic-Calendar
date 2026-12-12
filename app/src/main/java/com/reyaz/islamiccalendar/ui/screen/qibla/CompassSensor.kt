package com.reyaz.islamiccalendar.ui.screen.qibla

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
    val bearing: Float get() = ((heading % 360f) + 360f) % 360f
}

/** How much of each new reading is taken in, to steady the needle. */
private const val SMOOTHING = 0.15f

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
    DisposableEffect(context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val rotation = FloatArray(9)
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        var gravity: FloatArray? = null
        var unreliable = false
        var smoothed: Float? = null

        fun publish() {
            // Keep the heading right when the screen is turned sideways.
            @Suppress("DEPRECATION")
            val displayRotation = (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
                .defaultDisplay.rotation
            val (axisX, axisY) = when (displayRotation) {
                Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            }
            SensorManager.remapCoordinateSystem(rotation, axisX, axisY, remapped)
            SensorManager.getOrientation(remapped, orientation)
            val raw = Math.toDegrees(orientation[0].toDouble()).toFloat()
            val previous = smoothed
            val next = if (previous == null) {
                (raw + 360f) % 360f
            } else {
                // The shortest turn from the last heading, so 359° to 1° is a 2° step.
                val delta = ((raw - previous) % 360f + 540f) % 360f - 180f
                previous + delta * SMOOTHING
            }
            smoothed = next
            reading.value = CompassReading(heading = next, isUnreliable = unreliable)
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotation, event.values)
                        publish()
                    }

                    Sensor.TYPE_ACCELEROMETER -> gravity = event.values.clone()
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        val g = gravity ?: return
                        if (SensorManager.getRotationMatrix(rotation, null, g, event.values)) publish()
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    unreliable = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
                }
            }
        }

        if (rotationSensor != null) {
            manager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
            // Only for its accuracy, which says when the compass needs calibrating.
            magnetometer?.let { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        } else if (accelerometer != null && magnetometer != null) {
            manager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
            manager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose { manager.unregisterListener(listener) }
    }
    return reading
}
