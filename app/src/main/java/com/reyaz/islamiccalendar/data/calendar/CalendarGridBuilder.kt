package com.reyaz.islamiccalendar.data.calendar

import com.reyaz.islamiccalendar.data.local.entity.CalDateEntity
import com.reyaz.islamiccalendar.data.mapper.toEntity
import com.reyaz.islamiccalendar.domain.model.CalDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

private val MONDAY_FIRST_COLUMN = mapOf(
    "Monday" to 0, "Tuesday" to 1, "Wednesday" to 2, "Thursday" to 3,
    "Friday" to 4, "Saturday" to 5, "Sunday" to 6
)

/**
 * Builds the month grid shown on screen: weeks start on Monday, the first row is padded with the
 * last days of [leading] and the last row is padded with the first days of [trailing], so the
 * result is always a whole number of weeks. Padding days have isIncluded = false.
 */
fun buildCalendarGrid(
    leading: List<CalDateEntity>,
    current: List<CalDateEntity>,
    trailing: List<CalDateEntity>
): List<CalDate> {
    val leadingRequired = MONDAY_FIRST_COLUMN[current.first().weekday] ?: 6

    val result = mutableListOf<CalDate>()
    result += leading.takeLast(leadingRequired).map { it.toEntity(isIncluded = false) }
    result += current.map { it.toEntity(isIncluded = true) }

    val remainder = result.size % 7
    val trailingRequired = if (remainder == 0) 0 else 7 - remainder
    result += trailing.take(trailingRequired).map { it.toEntity(isIncluded = false) }

    return result
}

/** Index of [today] among the current month's days in [grid], or null when it isn't shown. */
fun findTodayIndex(grid: List<CalDate>, today: LocalDate): Int? =
    grid.indexOfFirst { day ->
        day.isIncluded &&
            day.gregorianDate == today.dayOfMonth &&
            day.gregorianMonthName.equals(today.month.name, ignoreCase = true) &&
            day.gregorianYear == today.year
    }.takeIf { it != -1 }

/**
 * Applies the user's Hijri adjustment to a month from AlAdhan's standard calendar. With +1,
 * every Gregorian day shows the Hijri date one day later, so each Hijri day falls one Gregorian
 * day earlier. Holidays belong to the Hijri day and move with it.
 */
fun List<CalDateEntity>.withHijriAdjustment(days: Int): List<CalDateEntity> =
    if (days == 0) this else map { entity ->
        val (day, month, year) = entity.gregorianDate.split("-").map { it.toInt() }
        val shifted = LocalDate(year, month, day).plus(-days, DateTimeUnit.DAY)
        entity.copy(
            gregorianDate = shifted.toAlAdhanDate(),
            weekday = shifted.dayOfWeek.name.toEnglishName(),
            gregorianMonthName = shifted.month.name.toEnglishName()
        )
    }

/** AlAdhan's date format, "dd-MM-yyyy". */
fun LocalDate.toAlAdhanDate(): String =
    "${dayOfMonth.toString().padStart(2, '0')}-${monthNumber.toString().padStart(2, '0')}-$year"

/** "MONDAY" -> "Monday", as AlAdhan spells it. */
private fun String.toEnglishName(): String = lowercase().replaceFirstChar { it.uppercase() }
