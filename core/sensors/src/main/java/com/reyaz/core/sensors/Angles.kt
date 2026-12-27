package com.reyaz.core.sensors

/** [degrees] between 0 and 360. */
fun normalizeDegrees(degrees: Float): Float = ((degrees % 360f) + 360f) % 360f

/** The shortest turn from one bearing to another: negative to the left, positive to the right. */
fun shortestTurn(from: Float, to: Float): Float = ((to - from) % 360f + 540f) % 360f - 180f

/** Moves [previous] part of the way to [next] the short way round. The result is not wrapped to 0..360. */
internal fun smoothAngle(previous: Float?, next: Float, amount: Float): Float =
    if (previous == null) normalizeDegrees(next) else previous + shortestTurn(previous, next) * amount
