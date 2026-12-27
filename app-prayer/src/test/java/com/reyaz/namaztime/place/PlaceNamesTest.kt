package com.reyaz.namaztime.place

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceNamesTest {
    @Test
    fun onlyRoughCoordinatesAreUsed() {
        assertEquals(RoughPlace(28.61, 77.21), RoughPlace.of(28.613912, 77.209021))
        assertEquals(RoughPlace(-33.87, -70.65), RoughPlace.of(-33.8688, -70.6483))
    }

    @Test
    fun aNameIsKeptNearbyButNotInAnotherCity() {
        val delhi = RoughPlace(28.61, 77.21)
        assertTrue(delhi.isNear(RoughPlace(28.62, 77.22)))
        assertFalse(delhi.isNear(RoughPlace(28.46, 77.03)))
        assertTrue(RoughPlace(-17.0, 180.0).isNear(RoughPlace(-17.0, -179.99)))
    }

    @Test
    fun aPlaceWithoutACityIsNamedAfterWhatIsAroundIt() {
        assertEquals("New Delhi", placeName("New Delhi", "South Delhi", "Delhi"))
        assertEquals("Lahaul and Spiti", placeName(null, "Lahaul and Spiti", "Himachal Pradesh"))
        assertEquals("Himachal Pradesh", placeName("", " ", "Himachal Pradesh"))
        assertNull(placeName(null, null, null))
    }
}
