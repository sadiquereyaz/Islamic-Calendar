package com.reyaz.islamiccalendar.data.calendar

import org.junit.Assert.assertEquals
import org.junit.Test

class MonthNavigationTest {

    @Test
    fun `next month within the same year`() {
        assertEquals(6 to 1447, shiftHijriMonth(5, 1447, 1))
    }

    @Test
    fun `previous month within the same year`() {
        assertEquals(4 to 1447, shiftHijriMonth(5, 1447, -1))
    }

    @Test
    fun `Dhul Hijjah forward rolls over to Muharram of next year`() {
        assertEquals(1 to 1448, shiftHijriMonth(12, 1447, 1))
    }

    @Test
    fun `Muharram backward rolls back to Dhul Hijjah of previous year`() {
        assertEquals(12 to 1446, shiftHijriMonth(1, 1447, -1))
    }

    @Test
    fun `shift by zero keeps the month`() {
        assertEquals(1 to 1447, shiftHijriMonth(1, 1447, 0))
        assertEquals(12 to 1447, shiftHijriMonth(12, 1447, 0))
    }

    @Test
    fun `shift by a whole year keeps the month and changes the year`() {
        assertEquals(7 to 1448, shiftHijriMonth(7, 1447, 12))
        assertEquals(7 to 1446, shiftHijriMonth(7, 1447, -12))
    }

    @Test
    fun `shift by more than a year rolls over several years`() {
        assertEquals(3 to 1449, shiftHijriMonth(11, 1447, 16))
        assertEquals(10 to 1445, shiftHijriMonth(2, 1447, -16))
    }

    @Test
    fun `stepping forward twelve times returns to the same month next year`() {
        var monthYear = 9 to 1447
        repeat(12) { monthYear = shiftHijriMonth(monthYear.first, monthYear.second, 1) }
        assertEquals(9 to 1448, monthYear)
    }

    @Test
    fun `month ordinals are consecutive across years and convert back`() {
        assertEquals(hijriMonthOrdinal(12, 1447) + 1, hijriMonthOrdinal(1, 1448))
        for (month in 1..12) {
            assertEquals(month to 1448, hijriMonthFromOrdinal(hijriMonthOrdinal(month, 1448)))
        }
    }
}
