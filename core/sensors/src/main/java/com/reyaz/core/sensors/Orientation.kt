package com.reyaz.core.sensors

import android.content.Context
import android.view.Surface
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2

/** How the phone is held, in degrees. The azimuth is from magnetic north. */
data class Orientation(
    /**
     * Where the user faces: the top of a phone lying flat, or the back camera of one held upright.
     * Not wrapped to 0..360, so turning past north animates the short way round. See [bearing].
     */
    val azimuth: Float,
    /** How far the back camera points above (positive) or below the horizon: -90 lying flat, 0 upright. */
    val pitch: Float,
    /** How far an upright phone is turned clockwise, as seen on the screen. */
    val roll: Float,
    /** How far the right edge is raised: 0 lying flat. For a level. */
    val tiltX: Float,
    /** How far the top edge is raised: 0 lying flat. For a level. */
    val tiltY: Float,
    val needsCalibration: Boolean = false
) {
    /** [azimuth] between 0 and 360. */
    val bearing: Float get() = normalizeDegrees(azimuth)

    val isUpright: Boolean get() = abs(pitch) < 45f

    /** Moves from [previous] part of the way to this one. */
    internal fun smoothedFrom(previous: Orientation?, amount: Float): Orientation {
        if (previous == null) return copy(azimuth = normalizeDegrees(azimuth))
        fun ease(from: Float, to: Float) = from + (to - from) * amount
        return copy(
            azimuth = smoothAngle(previous.azimuth, azimuth, amount),
            pitch = ease(previous.pitch, pitch),
            roll = smoothAngle(previous.roll, roll, amount),
            tiltX = ease(previous.tiltX, tiltX),
            tiltY = ease(previous.tiltY, tiltY)
        )
    }

    companion object {
        /** Reads a row-major matrix from device to world axes (east, north, up). */
        internal fun from(r: FloatArray, needsCalibration: Boolean = false): Orientation {
            fun degrees(radians: Float) = Math.toDegrees(radians.toDouble()).toFloat()
            val pitch = degrees(asin((-r[8]).coerceIn(-1f, 1f)))
            // Both agree where they change over, at 45 degrees, so the azimuth does not jump.
            val azimuth = if (pitch > -45f) atan2(-r[2], -r[5]) else atan2(r[1], r[4])
            return Orientation(
                azimuth = degrees(azimuth),
                pitch = pitch,
                roll = degrees(atan2(-r[6], r[7])),
                tiltX = degrees(asin(r[6].coerceIn(-1f, 1f))),
                tiltY = degrees(asin(r[7].coerceIn(-1f, 1f))),
                needsCalibration = needsCalibration
            )
        }
    }
}

/**
 * How the phone is held, smoothed, while collected. Call it on the screen's context, so it follows
 * the way the screen is turned. [smoothing] is how much of each new reading is taken in, up to 1.
 */
fun Context.orientationFlow(smoothing: Float = SMOOTHING): Flow<SensorReading<Orientation>> {
    val rotations = rotationFlow()
    return kotlinx.coroutines.flow.flow {
        // Inside the flow, so each collector starts afresh.
        var smoothed: Orientation? = null
        rotations.map { reading ->
            when (reading) {
                SensorReading.Unavailable -> SensorReading.Unavailable
                is SensorReading.Value -> {
                    val matrix = reading.value.matrix.forDisplay(displayRotation())
                    val next = Orientation.from(matrix, reading.value.needsCalibration).smoothedFrom(smoothed, smoothing)
                    smoothed = next
                    SensorReading.Value(next)
                }
            }
        }.collect { emit(it) }
    }
}

/** The same matrix with its x and y axes along the screen as it is turned now. */
internal fun FloatArray.forDisplay(displayRotation: Int): FloatArray {
    val out = copyOf()
    for (row in 0..6 step 3) {
        val x = this[row]
        val y = this[row + 1]
        when (displayRotation) {
            Surface.ROTATION_90 -> { out[row] = -y; out[row + 1] = x }
            Surface.ROTATION_180 -> { out[row] = -x; out[row + 1] = -y }
            Surface.ROTATION_270 -> { out[row] = y; out[row + 1] = -x }
        }
    }
    return out
}
