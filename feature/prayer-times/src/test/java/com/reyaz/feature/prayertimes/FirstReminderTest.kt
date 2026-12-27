package com.reyaz.feature.prayertimes

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class FirstReminderTest {
    /** One reminder at ten on each day of [on], in hours from the start of today. */
    private fun first(nowHour: Int, vararg on: Int) = runBlocking {
        firstReminderAfter(nowHour.toLong(), -1..7) { day -> Date(day * 24L + 10).takeIf { day in on } }?.time
    }

    @Test
    fun skipsDaysWithoutAReminder() {
        assertEquals(10L, first(9, 0, 1))
        assertEquals(24L + 10, first(10, 0, 1))
        assertEquals(4 * 24L + 10, first(9, 4, 5))
    }

    @Test
    fun aSingleDayComesBackNextWeek() {
        assertEquals(7 * 24L + 10, first(11, 0, 7))
        assertNull(first(9))
    }
}
