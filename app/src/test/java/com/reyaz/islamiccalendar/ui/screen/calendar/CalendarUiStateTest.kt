package com.reyaz.islamiccalendar.ui.screen.calendar

import com.reyaz.islamiccalendar.domain.model.CalDate
import com.reyaz.islamiccalendar.domain.model.CompleteCalendar
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarUiStateTest {

    /** Two padding days from the previous month, then days 1 to 5. */
    private fun month(todayIndex: Int?) = CompleteCalendar(
        hijriMonth = 7,
        hijriMonthNames = mapOf(6 to "Jumada II", 7 to "Rajab"),
        hijriYear = 1448,
        currentHijriMonthDayIndex = todayIndex,
        dateList = (listOf(29, 30) + (1..5)).mapIndexed { index, day ->
            CalDate(
                weekday = "",
                hijriDate = day,
                hijriMonth = if (index >= 2) 7 else 6,
                hijriYear = 1448,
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
        val state = MonthPage.Loaded(month(todayIndex = null))

        assertEquals(2, state.selectedIndex)
        assertEquals("1 December 2026", state.selectedGregorianDate())
        assertEquals("1 décembre 2026", state.selectedGregorianDate { "décembre" })
    }

    @Test
    fun `title follows the selected day into a neighbouring month`() {
        val page = MonthPage.Loaded(month(todayIndex = 4))
        val padding = page.copy(selectedIndex = 0)
        val state = CalendarUiState.Success(page.monthOrdinal, mapOf(page.monthOrdinal to padding))

        val names = (1..12).map { "M$it" }
        assertEquals("M7 1448", state.hijriMonthYear(page.selectedMonthOrdinal, names))
        assertEquals("M6 1448", state.hijriMonthYear(padding.selectedMonthOrdinal, names))
        assertEquals("the grid stays on its month", page.monthOrdinal, padding.monthOrdinal)
    }

    @Test
    fun `Ramadan is decided by the selected day, not by the month on screen`() {
        val rajab = month(todayIndex = 4)
        // Days 1 to 5 become Ramadan; the two padding days stay in Sha'ban.
        val ramadan = rajab.copy(
            hijriMonth = 9,
            dateList = rajab.dateList.map { it.copy(hijriMonth = if (it.isIncluded) 9 else 8) }
        )

        assertEquals(true, MonthPage.Loaded(ramadan).isRamadanSelected)
        assertEquals(false, MonthPage.Loaded(ramadan, selectedIndex = 0).isRamadanSelected)
        assertEquals(false, MonthPage.Loaded(rajab).isRamadanSelected)
    }

    @Test
    fun `the current month selects today`() {
        assertEquals(4, MonthPage.Loaded(month(todayIndex = 4)).selectedIndex)
    }
}
