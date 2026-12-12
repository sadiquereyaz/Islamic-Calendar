package com.reyaz.islamiccalendar.ui.screen.calendar.components

import org.junit.Assert.assertEquals
import org.junit.Test

class PagesToSnapTest {
    private fun snap(offset: Float, velocity: Float) = pagesToSnap(offset, velocity, flickVelocity = 100f)

    @Test
    fun `slow release settles on the nearest month`() {
        assertEquals(-0.3f, snap(offset = 0.3f, velocity = 50f), 0.001f)
        assertEquals(0.3f, snap(offset = -0.3f, velocity = -50f), 0.001f)
    }

    @Test
    fun `flick carries on to the next month in its direction`() {
        assertEquals(0.9f, snap(offset = 0.1f, velocity = 500f), 0.001f)
        assertEquals(-0.9f, snap(offset = -0.1f, velocity = -500f), 0.001f)
    }

    @Test
    fun `flick back towards the month just left returns to it`() {
        assertEquals(-0.3f, snap(offset = 0.3f, velocity = -500f), 0.001f)
        assertEquals(0.3f, snap(offset = -0.3f, velocity = 500f), 0.001f)
    }
}
