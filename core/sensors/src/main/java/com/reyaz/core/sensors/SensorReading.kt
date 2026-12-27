package com.reyaz.core.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/** What a sensor gives: a value, or word that this phone does not have the sensor or could not start it. */
sealed interface SensorReading<out T> {
    data object Unavailable : SensorReading<Nothing>
    data class Value<T>(val value: T) : SensorReading<T>
}

fun <T> SensorReading<T>?.valueOrNull(): T? = (this as? SensorReading.Value<T>)?.value

/** How far a sensor trusts itself. [LOW] and [UNRELIABLE] mean it needs calibrating. */
enum class SensorAccuracy {
    UNRELIABLE, LOW, MEDIUM, HIGH;

    val needsCalibration: Boolean get() = this <= LOW

    internal companion object {
        fun from(status: Int): SensorAccuracy = when {
            status >= SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> HIGH
            status == SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> MEDIUM
            status == SensorManager.SENSOR_STATUS_ACCURACY_LOW -> LOW
            else -> UNRELIABLE
        }
    }
}

internal val Context.sensorManager: SensorManager
    get() = applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager

/** One sensor as a cold flow: it listens while collected, and skips readings a slow collector misses. */
internal fun <T> Context.singleSensorFlow(
    type: Int,
    read: (values: FloatArray, accuracy: SensorAccuracy) -> T
): Flow<SensorReading<T>> = callbackFlow {
    val manager = sensorManager
    val sensor = manager.getDefaultSensor(type)
    if (sensor == null) {
        send(SensorReading.Unavailable)
        close()
        return@callbackFlow
    }
    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            trySend(SensorReading.Value(read(event.values, SensorAccuracy.from(event.accuracy))))
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
    }
    if (!manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)) {
        send(SensorReading.Unavailable)
        close()
    }
    awaitClose { manager.unregisterListener(listener) }
}.conflate()
