package com.reyaz.feature.qibla

import org.junit.Assert.assertEquals
import org.junit.Test

class QiblaDirectionTest {
    @Test
    fun qiblaFromDelhiIsWestSouthWest() {
        assertEquals(266.6, QiblaDirection.from(28.61, 77.21), 0.1)
        assertEquals(58.5, QiblaDirection.from(40.7128, -74.0060), 0.5)
    }
}
