package com.reyaz.islamiccalendar.domain.model

data class CalDate(
    val weekday: String,
    val hijriDate: Int,
    val hijriMonth: Int,
    val hijriYear: Int,
    val gregorianDate: Int,
    val gregorianMonthName: String,
    val gregorianYear: Int,
    val holidays: List<String>,
    val isIncluded: Boolean
)



private val ENGLISH_MONTHS = java.text.DateFormatSymbols.getInstance(java.util.Locale.ENGLISH).months

/** 1 for January to 12 for December, or null when the month name is not recognised. */
val CalDate.gregorianMonth: Int?
    get() = ENGLISH_MONTHS.indexOfFirst { it.equals(gregorianMonthName, ignoreCase = true) }
        .takeIf { it in 0..11 }
        ?.plus(1)
