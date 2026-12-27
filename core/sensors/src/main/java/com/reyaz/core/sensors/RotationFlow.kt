package com.reyaz.core.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.WindowManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** [matrix] turns device axes into world axes (east, north, up), row by row. */
internal class Rotation(val matrix: FloatArray, val needsCalibration: Boolean)

/**
 * The phone's rotation as it changes, from the rotation vector, or from the accelerometer and
 * magnetometer on phones without one. Every reading is delivered, because smoothing counts them.
 */
internal fun Context.rotationFlow(): Flow<SensorReading<Rotation>> = callbackFlow {
    val manager = sensorManager
    val rotationSensor = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val magnetometer = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    if (!hasCompass()) {
        send(SensorReading.Unavailable)
        close()
        return@callbackFlow
    }
    val listener = object : SensorEventListener {
        private var gravity: FloatArray? = null
        private var unreliable = false

        override fun onSensorChanged(event: SensorEvent) {
            val matrix = FloatArray(9)
            when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    SensorManager.getRotationMatrixFromVector(matrix, event.values)
                    trySend(SensorReading.Value(Rotation(matrix, unreliable)))
                }

                Sensor.TYPE_ACCELEROMETER -> gravity = event.values.clone()
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    // Beside the rotation vector, the magnetometer is only there for its accuracy.
                    if (rotationSensor != null) return
                    val g = gravity ?: return
                    if (SensorManager.getRotationMatrix(matrix, null, g, event.values)) {
                        trySend(SensorReading.Value(Rotation(matrix, unreliable)))
                    }
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
            if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                unreliable = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
            }
        }
    }
    val started = if (rotationSensor != null) {
        // Only the accuracy comes from the magnetometer here, so the compass works without it.
        magnetometer?.let { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        manager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
    } else {
        manager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME) &&
            manager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_GAME)
    }
    if (!started) {
        send(SensorReading.Unavailable)
        close()
    }
    awaitClose { manager.unregisterListener(listener) }
}

/** Takes the display's rotation from a context of the screen, which must not be the application's. */
internal fun Context.displayRotation(): Int {
    @Suppress("DEPRECATION")
    return (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
}
