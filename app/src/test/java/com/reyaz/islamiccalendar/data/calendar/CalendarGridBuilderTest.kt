package com.reyaz.islamiccalendar.data.calendar

import com.reyaz.islamiccalendar.data.local.entity.CalDateEntity
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.DatePeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarGridBuilderTest {

    /** A run of consecutive days as AlAdhan returns them: "dd-MM-yyyy", English names. */
    private fun days(start: LocalDate, count: Int, hijriStartDay: Int = 1, monthId: String = "m") =
        (0 until count).map { i ->
            val d = start.plus(DatePeriod(days = i))
            CalDateEntity(
                gregorianDate = "%02d-%02d-%04d".format(d.dayOfMonth, d.monthNumber, d.year),
                hijriDate = "%02d-01-1447".format(hijriStartDay + i),
                weekday = d.dayOfWeek.englishName(),
                gregorianMonthName = d.month.name.lowercase().replaceFirstChar { it.uppercase() },
                holidays = emptyList(),
                monthId = monthId
            )
        }

    private fun DayOfWeek.englishName() = name.lowercase().replaceFirstChar { it.uppercase() }

    /** Builds a grid for a month of [length] days starting on [start], with 30-day neighbours. */
    private fun gridFor(start: LocalDate, length: Int) = buildCalendarGrid(
        leading = days(start.plus(DatePeriod(days = -30)), 30, monthId = "prev"),
        current = days(start, length),
        trailing = days(start.plus(DatePeriod(days = length)), 30, monthId = "next")
    )

    @Test
    fun `month starting on Monday has no leading padding`() {
        val start = LocalDate(2025, 6, 30) // Monday
        val grid = gridFor(start, 30)

        assertTrue(grid.first().isIncluded)
        assertEquals(1, grid.first().hijriDate)
        assertEquals("Monday", grid.first().weekday)
    }

    @Test
    fun `month starting on Sunday gets six leading days`() {
        val start = LocalDate(2025, 6, 29) // Sunday
        val grid = gridFor(start, 29)

        assertEquals(6, grid.takeWhile { !it.isIncluded }.size)
        assertEquals("Monday", grid.first().weekday)
        assertEquals("Sunday", grid[6].weekday)
        assertTrue(grid[6].isIncluded)
    }

    @Test
    fun `leading days are the last days of the previous month in order`() {
        val start = LocalDate(2025, 7, 3) // Thursday -> 3 leading days (Mon, Tue, Wed)
        val grid = gridFor(start, 30)

        val leading = grid.takeWhile { !it.isIncluded }
        assertEquals(listOf(30, 1, 2), leading.map { it.gregorianDate })
        assertEquals(listOf("Monday", "Tuesday", "Wednesday"), leading.map { it.weekday })
    }

    @Test
    fun `every weekday as first day gives the right number of leading days`() {
        // 2025-06-30 is a Monday; each following day shifts the start by one column.
        for (offset in 0..6) {
            val start = LocalDate(2025, 6, 30).plus(DatePeriod(days = offset))
            val grid = gridFor(start, 30)
            assertEquals("start ${start.dayOfWeek}", offset, grid.takeWhile { !it.isIncluded }.size)
            assertEquals("start ${start.dayOfWeek}", "Monday", grid.first().weekday)
        }
    }

    @Test
    fun `grid is always whole weeks for 29 and 30 day months`() {
        for (offset in 0..6) {
            for (length in listOf(29, 30)) {
                val start = LocalDate(2025, 6, 30).plus(DatePeriod(days = offset))
                val grid = gridFor(start, length)
                assertEquals("offset $offset length $length", 0, grid.size % 7)
                assertTrue(grid.size in 35..42)
            }
        }
    }

    @Test
    fun `every current month day is included once and in order`() {
        val grid = gridFor(LocalDate(2025, 7, 3), 29)
        val included = grid.filter { it.isIncluded }

        assertEquals((1..29).toList(), included.map { it.hijriDate })
    }

    @Test
    fun `trailing days are the first days of the next month`() {
        val start = LocalDate(2025, 7, 3) // Thursday, 3 leading + 30 = 33 -> 2 trailing
        val grid = gridFor(start, 30)

        val trailing = grid.takeLastWhile { !it.isIncluded }
        assertEquals(2, trailing.size)
        assertEquals(listOf(2, 3), trailing.map { it.gregorianDate }) // Aug 2, Aug 3
        assertEquals("Sunday", grid.last().weekday)
    }

    @Test
    fun `no trailing days when the month ends on Sunday`() {
        val start = LocalDate(2025, 7, 5) // Saturday: 5 leading + 30 days = 35, ends Sunday
        val grid = gridFor(start, 30)

        assertEquals(35, grid.size)
        assertTrue(grid.last().isIncluded)
        assertEquals("Sunday", grid.last().weekday)
    }

    @Test
    fun `grid crosses a Gregorian year boundary with correct years`() {
        val start = LocalDate(2025, 12, 21) // Sunday
        val grid = gridFor(start, 30)

        val dec31 = grid.first { it.isIncluded && it.gregorianDate == 31 }
        val jan1 = grid[grid.indexOf(dec31) + 1]
        assertEquals(2025, dec31.gregorianYear)
        assertEquals(1, jan1.gregorianDate)
        assertEquals(2026, jan1.gregorianYear)
        assertEquals("January", jan1.gregorianMonthName)
    }

    @Test
    fun `holidays are carried into the grid`() {
        val current = days(LocalDate(2025, 6, 30), 30).toMutableList()
        current[9] = current[9].copy(holidays = listOf("Ashura"))
        val grid = buildCalendarGrid(
            leading = days(LocalDate(2025, 5, 31), 30),
            current = current,
            trailing = days(LocalDate(2025, 7, 30), 30)
        )

        assertEquals(listOf("Ashura"), grid.first { it.hijriDate == 10 && it.isIncluded }.holidays)
    }

    @Test
    fun `today index points at today's cell`() {
        val start = LocalDate(2025, 7, 3)
        val grid = gridFor(start, 30)

        val index = findTodayIndex(grid, LocalDate(2025, 7, 10))

        val cell = grid[index!!]
        assertEquals(10, cell.gregorianDate)
        assertEquals("July", cell.gregorianMonthName)
        assertTrue(cell.isIncluded)
    }

    @Test
    fun `today index ignores padding cells from neighbouring months`() {
        val start = LocalDate(2025, 7, 3) // leading cells are Jun 30, Jul 1, Jul 2
        val grid = gridFor(start, 30)

        assertNull(findTodayIndex(grid, LocalDate(2025, 7, 1)))
    }

    @Test
    fun `today index is null when today is outside the month`() {
        val grid = gridFor(LocalDate(2025, 7, 3), 30)

        assertNull(findTodayIndex(grid, LocalDate(2026, 7, 10)))
        assertNull(findTodayIndex(grid, LocalDate(2025, 9, 15)))
    }

    /** Real case: the standard calendar has 1 Rajab 1448 on 10 Dec 2026, so 12 Dec is 3 Rajab. */
    private fun hijriDayOn12Dec2026(adjustment: Int): Int? {
        val start = LocalDate(2026, 12, 10)
        val grid = buildCalendarGrid(
            leading = days(start.plus(DatePeriod(days = -30)), 30).withHijriAdjustment(adjustment),
            current = days(start, 30).withHijriAdjustment(adjustment),
            trailing = days(start.plus(DatePeriod(days = 30)), 30).withHijriAdjustment(adjustment)
        )
        assertEquals("Monday", grid.first().weekday)
        assertEquals(0, grid.size % 7)
        return findTodayIndex(grid, LocalDate(2026, 12, 12))?.let { grid[it].hijriDate }
    }

    @Test
    fun `each adjustment moves today's Hijri date by that many days`() {
        assertEquals(listOf(1, 2, 3, 4, 5), (-2..2).map { hijriDayOn12Dec2026(it) })
    }

    @Test
    fun `adjustment crosses a Gregorian year and keeps holidays on their Hijri day`() {
        val jan1 = days(LocalDate(2027, 1, 1), 1).map { it.copy(holidays = listOf("Holiday")) }

        val shifted = jan1.withHijriAdjustment(1).single()

        assertEquals("31-12-2026", shifted.gregorianDate)
        assertEquals("December", shifted.gregorianMonthName)
        assertEquals("Thursday", shifted.weekday)
        assertEquals(jan1.single().hijriDate, shifted.hijriDate)
        assertEquals(listOf("Holiday"), shifted.holidays)
    }
}
