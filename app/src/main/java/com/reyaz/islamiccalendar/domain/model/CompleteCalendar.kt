package com.reyaz.islamiccalendar.domain.model

data class CompleteCalendar(
    val hijriMonth: Int,
    /** Month number to name, for this month and the neighbours whose days pad the grid. */
    val hijriMonthNames: Map<Int, String>,
    val hijriYear: Int,
    val currentHijriMonthDayIndex: Int?,
    val dateList: List<CalDate>
)