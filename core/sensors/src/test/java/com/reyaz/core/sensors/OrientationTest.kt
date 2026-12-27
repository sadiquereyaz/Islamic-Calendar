package com.reyaz.core.sensors

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

/** Matrices are device to world, row by row: east, north, up. Columns are the phone's right, top and screen. */
class OrientationTest {
    /** Held upright, with the back camera towards [azimuth] and raised by [pitch]. */
    private fun upright(azimuth: Double, pitch: Double = 0.0): FloatArray {
        val a = Math.toRadians(azimuth)
        val p = Math.toRadians(pitch)
        val right = doubleArrayOf(cos(a), -sin(a), 0.0)
        val forward = doubleArrayOf(sin(a) * cos(p), cos(a) * cos(p), sin(p))
        val top = doubleArrayOf(-sin(a) * sin(p), -cos(a) * sin(p), cos(p))
        return FloatArray(9) { i ->
            when (i % 3) {
                0 -> right[i / 3]
                1 -> top[i / 3]
                else -> -forward[i / 3]
            }.toFloat()
        }
    }

    @Test
    fun flatPhoneFacingNorth() {
        val phone = Orientation.from(floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f))
        assertEquals(0f, phone.azimuth, 0.01f)
        assertEquals(-90f, phone.pitch, 0.01f)
        assertEquals(0f, phone.tiltX, 0.01f)
        assertEquals(0f, phone.tiltY, 0.01f)
        assertFalse(phone.isUpright)
    }

    @Test
    fun uprightPhoneUsesTheCamera() {
        val east = Orientation.from(upright(90.0))
        assertEquals(90f, east.azimuth, 0.01f)
        assertEquals(0f, east.pitch, 0.01f)
        assertEquals(0f, east.roll, 0.01f)
        assertTrue(east.isUpright)
        assertEquals(20f, Orientation.from(upright(200.0, 20.0)).pitch, 0.01f)
    }

    @Test
    fun headingDoesNotJumpBetweenFlatAndUpright() {
        val below = Orientation.from(upright(130.0, -44.9))
        val above = Orientation.from(upright(130.0, -45.1))
        assertEquals(130f, below.azimuth, 0.01f)
        assertEquals(130f, above.azimuth, 0.01f)
    }

    @Test
    fun turnsTakeTheShortWay() {
        assertEquals(20f, shortestTurn(350f, 10f), 0.001f)
        assertEquals(-20f, shortestTurn(10f, 350f), 0.001f)
        assertEquals(350f, normalizeDegrees(-10f), 0.001f)
        assertEquals(362f, smoothAngle(359f, 5f, 0.5f), 0.001f)
        assertEquals(-2f, smoothAngle(1f, 355f, 0.5f), 0.001f)
    }

    @Test
    fun smoothingCrossesNorthWithoutSpinningRound() {
        var phone: Orientation? = null
        repeat(5) { phone = Orientation.from(upright(355.0)).smoothedFrom(phone, 0.5f) }
        assertEquals(355f, phone!!.bearing, 0.01f)
        val next = Orientation.from(upright(5.0)).smoothedFrom(phone, 0.5f)
        assertEquals(0f, shortestTurn(0f, next.bearing), 0.01f)
        assertEquals(360f, next.azimuth, 0.01f)
    }

    /** Turned on its side, the edge that is now up must read as up, whichever way it was turned. */
    @Test
    fun sidewaysScreenStaysLevel() {
        val r = upright(70.0)
        // The phone's right edge up, its top to the left: Android calls that ROTATION_90.
        val rightUp = FloatArray(9) { i -> when (i % 3) { 0 -> r[i + 1]; 1 -> -r[i - 1]; else -> r[i] } }
        val phone = Orientation.from(rightUp.forDisplay(android.view.Surface.ROTATION_90))
        assertEquals(0f, phone.roll, 0.01f)
        assertEquals(70f, phone.azimuth, 0.01f)
        // The phone's left edge up, its top to the right: ROTATION_270.
        val leftUp = FloatArray(9) { i -> when (i % 3) { 0 -> -r[i + 1]; 1 -> r[i - 1]; else -> r[i] } }
        assertEquals(0f, Orientation.from(leftUp.forDisplay(android.view.Surface.ROTATION_270)).roll, 0.01f)
    }
}
