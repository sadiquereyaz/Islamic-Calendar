package com.reyaz.islamiccalendar.ui.screen.calendar

import com.reyaz.islamiccalendar.data.calendar.hijriMonthFromOrdinal
import com.reyaz.islamiccalendar.data.calendar.hijriMonthOrdinal
import com.reyaz.islamiccalendar.domain.model.CalDate
import com.reyaz.islamiccalendar.domain.model.CompleteCalendar
import com.reyaz.islamiccalendar.domain.model.gregorianMonth

sealed class CalendarUiState {
    data object Loading : CalendarUiState()

    /** Months are keyed by [hijriMonthOrdinal]. One that is missing from [months] is loading. */
    data class Success(
        val todayMonth: Int,
        val months: Map<Int, MonthPage>
    ) : CalendarUiState() {

        fun loaded(month: Int): MonthPage.Loaded? = months[month] as? MonthPage.Loaded

        /** For example "Rajab 1448". [monthNames] are the twelve names, Muharram first. */
        fun hijriMonthYear(month: Int, monthNames: List<String>): String {
            val (number, year) = hijriMonthFromOrdinal(month)
            return "${monthNames.getOrNull(number - 1).orEmpty()} $year".trim()
        }
    }

    data class Error(val message: String) : CalendarUiState()
}

/** Ramadan is the ninth Hijri month. */
private const val RAMADAN = 9

sealed class MonthPage {
    data class Loaded(
        val data: CompleteCalendar,
        /** A newly opened month selects today, or its first day when today is in another month. */
        val selectedIndex: Int? = data.currentHijriMonthDayIndex
            ?: data.dateList.indexOfFirst { it.isIncluded }.takeIf { it != -1 }
    ) : MonthPage() {

        private val selectedDay: CalDate?
            get() = selectedIndex?.let { data.dateList[it] }

        val monthOrdinal: Int
            get() = hijriMonthOrdinal(data.hijriMonth, data.hijriYear)

        /** Month of the selected day, which for a padding day is a neighbouring month. */
        val selectedMonthOrdinal: Int
            get() = selectedDay?.let { hijriMonthOrdinal(it.hijriMonth, it.hijriYear) } ?: monthOrdinal

        /** For example "1 December 2026", with the month named by [monthName]. */
        fun selectedGregorianDate(monthName: (String) -> String = { it }): String? =
            selectedDay?.let { "${it.gregorianDate} ${monthName(it.gregorianMonthName)} ${it.gregorianYear}" }

        /** The selected day as year, month and day of the Gregorian calendar. */
        val selectedGregorianDay: GregorianDay?
            get() = selectedDay?.let { day ->
                day.gregorianMonth?.let { GregorianDay(day.gregorianYear, it, day.gregorianDate) }
            }

        /** Whether the selected day is in Ramadan, following the Hijri adjustment. */
        val isRamadanSelected: Boolean
            get() = selectedDay?.hijriMonth == RAMADAN

        val selectedHolidayList: List<String>
            get() = selectedDay?.holidays.orEmpty()
    }

    data class Failed(val message: String) : MonthPage()
}


/** A Gregorian date. [month] is 1 for January. */
data class GregorianDay(val year: Int, val month: Int, val day: Int)
