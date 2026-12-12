package com.reyaz.islamiccalendar.data.calendar

/**
 * Moves a Hijri (month, year) pair by [by] months, rolling the year over in either direction.
 * Months are 1..12. Returns the new (month, year).
 */
fun shiftHijriMonth(month: Int, year: Int, by: Int): Pair<Int, Int> {
    val zeroBased = (month - 1) + by
    val newYear = year + Math.floorDiv(zeroBased, 12)
    val newMonth = Math.floorMod(zeroBased, 12) + 1
    return newMonth to newYear
}

/** Numbers Hijri months in order across years. Used as the calendar's page number. */
fun hijriMonthOrdinal(month: Int, year: Int): Int = year * 12 + (month - 1)

/** The (month, year) for a number from [hijriMonthOrdinal]. */
fun hijriMonthFromOrdinal(ordinal: Int): Pair<Int, Int> = (ordinal % 12 + 1) to (ordinal / 12)
