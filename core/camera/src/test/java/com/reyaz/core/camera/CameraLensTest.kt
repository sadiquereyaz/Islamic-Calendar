package com.reyaz.core.camera

import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraLensTest {
    private val lens = CameraLens(focalToLongSide = 0.5f)
    private val size = Size(1000f, 2000f)

    @Test
    fun straightAheadIsTheMiddle() {
        val point = lens.project(0f, 0f, size)!!
        assertEquals(500f, point.x, 0.1f)
        assertEquals(1000f, point.y, 0.1f)
    }

    @Test
    fun rightAndUpMoveRightAndUp() {
        // Half the long side at the focal length is 45 degrees: the top edge.
        val point = lens.project(45f, 45f, size)!!
        assertEquals(1500f, point.x, 0.1f)
        assertEquals(0f, point.y, 0.1f)
    }

    @Test
    fun levelCameraSeesTheFloorBelowTheMiddle() {
        // As far down as ahead is 45 degrees down: the bottom edge. Farther off is nearer the horizon.
        val near = lens.projectFloor(right = 0f, ahead = 1f, below = 1f, pitch = 0f, size = size)!!
        val far = lens.projectFloor(right = 0f, ahead = 100f, below = 1f, pitch = 0f, size = size)!!
        assertEquals(2000f, near.y, 0.1f)
        assertEquals(1010f, far.y, 0.1f)
    }

    @Test
    fun cameraFacingDownSeesTheFloorAsAPlan() {
        val feet = lens.projectFloor(right = 0f, ahead = 0f, below = 1f, pitch = -90f, size = size)!!
        val aheadRight = lens.projectFloor(right = 0.5f, ahead = 0.5f, below = 1f, pitch = -90f, size = size)!!
        assertEquals(500f, feet.x, 0.1f)
        assertEquals(1000f, feet.y, 0.1f)
        assertEquals(1000f, aheadRight.x, 0.1f)
        assertEquals(500f, aheadRight.y, 0.1f)
    }

    @Test
    fun floorBehindTheCameraIsOutOfSight() =
        assertNull(lens.projectFloor(right = 0f, ahead = -1f, below = 1f, pitch = 0f, size = size))

    @Test
    fun behindTheUserIsOutOfSight() = assertNull(lens.project(120f, 0f, size))
}
