package com.reyaz.islamiccalendar.data.calendar

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

/**
 * The cached current month stays valid until 23:59:59 local time on the last Gregorian day of the
 * Hijri month. [lastGregorianDate] is in the AlAdhan "dd-MM-yyyy" format. Returns null when the
 * date is missing or malformed. Parsing is numeric only, so it does not depend on the device locale.
 */
fun cacheExpiryMillis(
    lastGregorianDate: String?,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): Long? {
    val parts = lastGregorianDate?.trim()?.split("-") ?: return null
    if (parts.size != 3) return null
    val (day, month, year) = parts.map { it.toIntOrNull() ?: return null }
    val date = try {
        LocalDate(year, month, day)
    } catch (e: IllegalArgumentException) {
        return null
    }
    return LocalDateTime(date.year, date.monthNumber, date.dayOfMonth, 23, 59, 59)
        .toInstant(timeZone)
        .toEpochMilliseconds()
}

/** True while the stored expiry is still in the future. */
fun isCacheValid(nowMillis: Long, expiryMillis: Long): Boolean = nowMillis < expiryMillis
