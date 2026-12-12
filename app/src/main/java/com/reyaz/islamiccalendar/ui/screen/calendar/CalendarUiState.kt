package com.reyaz.islamiccalendar.ui.screen.calendar

import com.reyaz.islamiccalendar.data.calendar.hijriMonthFromOrdinal
import com.reyaz.islamiccalendar.data.calendar.hijriMonthOrdinal
import com.reyaz.islamiccalendar.domain.model.CalDate
import com.reyaz.islamiccalendar.domain.model.CompleteCalendar

sealed class CalendarUiState {
    data object Loading : CalendarUiState()

    /** Months are keyed by [hijriMonthOrdinal]. One that is missing from [months] is loading. */
    data class Success(
        val todayMonth: Int,
        val months: Map<Int, MonthPage>
    ) : CalendarUiState() {

        fun loaded(month: Int): MonthPage.Loaded? = months[month] as? MonthPage.Loaded

        /** For example "Rajab 1448". Neighbouring months supply the name while one loads. */
        fun hijriMonthYear(month: Int): String {
            val (number, year) = hijriMonthFromOrdinal(month)
            val name = months.values.firstNotNullOfOrNull {
                (it as? MonthPage.Loaded)?.data?.hijriMonthNames?.get(number)
            }
            return "${name.orEmpty()} $year".trim()
        }
    }

    data class Error(val message: String) : CalendarUiState()
}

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

        val selectedGregorianDate: String?
            get() = selectedDay?.let { "${it.gregorianDate} ${it.gregorianMonthName} ${it.gregorianYear}" }

        val selectedHolidayList: List<String>
            get() = selectedDay?.holidays.orEmpty()
    }

    data class Failed(val message: String) : MonthPage()
}
