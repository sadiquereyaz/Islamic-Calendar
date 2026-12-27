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
    fun behindTheUserIsOutOfSight() = assertNull(lens.project(120f, 0f, size))
}
