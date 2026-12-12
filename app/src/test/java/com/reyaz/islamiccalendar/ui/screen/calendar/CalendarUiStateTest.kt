package com.reyaz.islamiccalendar.ui.screen.calendar

import com.reyaz.islamiccalendar.domain.model.CalDate
import com.reyaz.islamiccalendar.domain.model.CompleteCalendar
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarUiStateTest {

    /** Two padding days from the previous month, then days 1 to 5. */
    private fun month(todayIndex: Int?) = CompleteCalendar(
        hijriMonth = 7,
        hijriMonthName = "Rajab",
        hijriYear = 1448,
        currentHijriMonthDayIndex = todayIndex,
        dateList = (listOf(29, 30) + (1..5)).mapIndexed { index, day ->
            CalDate(
                weekday = "",
                hijriDate = day,
                gregorianDate = day,
                gregorianMonthName = "December",
                gregorianYear = 2026,
                holidays = emptyList(),
                isIncluded = index >= 2
            )
        }
    )

    @Test
    fun `another month selects its first day, not a padding day`() {
        val state = CalendarUiState.Success(month(todayIndex = null))

        assertEquals(2, state.selectedIndex)
        assertEquals("1 December 2026", state.selectedGregorianDate)
    }

    @Test
    fun `the current month selects today`() {
        assertEquals(4, CalendarUiState.Success(month(todayIndex = 4)).selectedIndex)
    }
}
