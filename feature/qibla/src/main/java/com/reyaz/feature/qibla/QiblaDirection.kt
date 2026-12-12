package com.reyaz.feature.qibla

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** The direction of the Kaaba from a place, in degrees clockwise from true north. */
object QiblaDirection {
    const val KAABA_LATITUDE = 21.4225
    const val KAABA_LONGITUDE = 39.8262

    fun from(latitude: Double, longitude: Double): Double {
        val phi = Math.toRadians(latitude)
        val deltaLambda = Math.toRadians(KAABA_LONGITUDE - longitude)
        val bearing = atan2(
            sin(deltaLambda),
            cos(phi) * tan(Math.toRadians(KAABA_LATITUDE)) - sin(phi) * cos(deltaLambda)
        )
        return (Math.toDegrees(bearing) + 360) % 360
    }
}
