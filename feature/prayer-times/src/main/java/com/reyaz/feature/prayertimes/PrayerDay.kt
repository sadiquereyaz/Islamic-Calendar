package com.reyaz.feature.prayertimes

import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** A Gregorian date. [month] is 1 for January. */
data class PrayerDate(val year: Int, val month: Int, val day: Int) {
    fun plusDays(days: Int): PrayerDate {
        val calendar = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day)
            add(Calendar.DAY_OF_MONTH, days)
        }
        return calendar.toPrayerDate()
    }

    fun isToday(): Boolean = this == today()

    /** Noon of this day, which is safe from daylight saving changes. */
    fun toDate(): Date = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day, 12, 0)
    }.time

    companion object {
        fun today(): PrayerDate = Calendar.getInstance().toPrayerDate()
    }
}

private fun Calendar.toPrayerDate() = PrayerDate(get(Calendar.YEAR), get(Calendar.MONTH) + 1, get(Calendar.DAY_OF_MONTH))

fun PrayerTimesCalculator.day(date: PrayerDate, latitude: Double, longitude: Double, settings: PrayerSettingsState): PrayerDay =
    day(date.year, date.month, date.day, latitude, longitude, settings.resolvedMethod, settings.resolvedMadhab)

/** Formats the Umm al-Qura Hijri date of a day, such as "3 Rajab 1448", moved by [adjustmentDays]. */
fun hijriDateLabel(date: PrayerDate, adjustmentDays: Int, locale: Locale): String {
    val uLocale = ULocale.forLocale(locale).setKeywordValue("calendar", "islamic-umalqura")
    return SimpleDateFormat("d MMMM y", uLocale).format(date.plusDays(adjustmentDays).toDate())
}
