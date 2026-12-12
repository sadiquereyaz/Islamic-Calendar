package com.reyaz.islamiccalendar.ui.screen.calendar

import com.reyaz.islamiccalendar.domain.model.CalDate
import com.reyaz.islamiccalendar.domain.model.CompleteCalendar

sealed class CalendarUiState {
    data object Loading : CalendarUiState()

    data class Success(
        val data: CompleteCalendar,
        /** A newly opened month selects today, or its first day when today is in another month. */
        val selectedIndex: Int? = data.currentHijriMonthDayIndex
            ?: data.dateList.indexOfFirst { it.isIncluded }.takeIf { it != -1 },
        /** Another month is being loaded; this one stays on screen until it is ready. */
        val isLoadingMonth: Boolean = false
    ) : CalendarUiState() {

        /** Orders months across years, to tell which way to animate. */
        val monthOrdinal: Int
            get() = data.hijriYear * 12 + data.hijriMonth

        private val selectedDay: CalDate?
            get() = selectedIndex?.let { data.dateList[it] }

        /** Hijri month of the selected day, which for a padding day is a neighbouring month. */
        val selectedHijriMonthYear: String
            get() {
                val month = selectedDay?.hijriMonth ?: data.hijriMonth
                val year = selectedDay?.hijriYear ?: data.hijriYear
                return "${data.hijriMonthNames[month].orEmpty()} $year"
            }

        /** Like [monthOrdinal], for the selected day's own month. */
        val selectedMonthOrdinal: Int
            get() = selectedDay?.let { it.hijriYear * 12 + it.hijriMonth } ?: monthOrdinal

        val selectedGregorianDate: String?
            get() {
                selectedIndex?.let {
                    val selectedGregorianCellData = data.dateList[it]
                    return "${selectedGregorianCellData.gregorianDate} ${selectedGregorianCellData.gregorianMonthName} ${selectedGregorianCellData.gregorianYear}"
                }
                return null
            }

        val selectedHolidayList : List<String>? =
            selectedIndex?.let {
                data.dateList[it].holidays
            }
    }

    data class Error(val message: String) : CalendarUiState()
}

