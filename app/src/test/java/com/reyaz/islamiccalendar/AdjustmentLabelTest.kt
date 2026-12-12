package com.reyaz.islamiccalendar

import com.reyaz.islamiccalendar.ui.components.signedDays
import org.junit.Assert.assertEquals
import org.junit.Test

class AdjustmentLabelTest {
    @Test
    fun `day counts carry a sign`() {
        assertEquals(
            listOf("-2", "-1", "0", "+1", "+2"),
            (-2..2).map(::signedDays)
        )
    }
}
