package com.reyaz.islamiccalendar

import com.reyaz.islamiccalendar.ui.screen.calendar.components.adjustmentLabel
import org.junit.Assert.assertEquals
import org.junit.Test

class AdjustmentLabelTest {
    @Test
    fun `labels carry a sign and the right plural`() {
        assertEquals(
            listOf("-2 days", "-1 day", "No adjustment", "+1 day", "+2 days"),
            (-2..2).map(::adjustmentLabel)
        )
    }
}
