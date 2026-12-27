package com.reyaz.core.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import kotlinx.coroutines.flow.Flow
import kotlin.math.sqrt

/** The Earth's own field is between about 25 and 65 microtesla; far outside that, metal or a magnet is near. */
data class MagneticField(val microtesla: Float, val accuracy: SensorAccuracy) {
    val hasInterference: Boolean get() = microtesla !in 20f..70f
}

/** The strength of the magnetic field around the phone, while collected. */
fun Context.magneticFieldFlow(): Flow<SensorReading<MagneticField>> =
    singleSensorFlow(Sensor.TYPE_MAGNETIC_FIELD) { (x, y, z), accuracy ->
        MagneticField(sqrt(x * x + y * y + z * z), accuracy)
    }

data class Pressure(val hectopascals: Float) {
    /**
     * Height in metres where the air has this pressure, given the pressure at sea level now.
     * Weather moves it by tens of metres unless [seaLevelHectopascals] is today's local value.
     */
    fun altitudeMeters(seaLevelHectopascals: Float = SensorManager.PRESSURE_STANDARD_ATMOSPHERE): Float =
        SensorManager.getAltitude(seaLevelHectopascals, hectopascals)
}

/** Air pressure from the barometer, while collected. */
fun Context.pressureFlow(): Flow<SensorReading<Pressure>> =
    singleSensorFlow(Sensor.TYPE_PRESSURE) { values, _ -> Pressure(values[0]) }
