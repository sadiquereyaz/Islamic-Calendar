package com.reyaz.islamiccalendar.data.prayer

import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import kotlin.math.abs

enum class PrayerSlot { FAJR, SUNRISE, ZAWAL, DHUHR, ASR, MAGHRIB, ISHA }

/** When a prayer can be offered. Sunrise and Zawal are times when salah is not offered. */
data class PrayerWindow(val slot: PrayerSlot, val start: Date, val end: Date) {
    val isForbidden: Boolean get() = slot == PrayerSlot.SUNRISE || slot == PrayerSlot.ZAWAL

    operator fun contains(time: Date): Boolean = !time.before(start) && time.before(end)
}

/** Calculates the day's prayer times on the device, without the internet. */
object PrayerTimesCalculator {
    /** Salah is not offered until the sun has fully risen, about this long after sunrise. */
    private const val SUNRISE_WINDOW_MINUTES = 15
    private const val MINUTE_MILLIS = 60_000L

    /** Above this latitude Fajr and Isha may never reach their angles in summer. */
    private const val HIGH_LATITUDE = 48.0

    /**
     * Prayer windows for the Gregorian date [year]-[month]-[day] at the given place.
     * [method] and [madhab] must already be resolved, not AUTO.
     */
    fun windows(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        method: PrayerMethod,
        madhab: AsrMadhab
    ): List<PrayerWindow> {
        val parameters = requireNotNull(method.adhan) { "Resolve the method first" }.parameters.apply {
            this.madhab = requireNotNull(madhab.adhan) { "Resolve the madhab first" }
            highLatitudeRule = if (abs(latitude) > HIGH_LATITUDE) {
                HighLatitudeRule.SEVENTH_OF_THE_NIGHT
            } else {
                HighLatitudeRule.MIDDLE_OF_THE_NIGHT
            }
        }
        val coordinates = Coordinates(latitude, longitude)
        val today = PrayerTimes(coordinates, DateComponents(year, month, day), parameters)
        val tomorrow = PrayerTimes(coordinates, nextDay(year, month, day), parameters)

        // Zawal (istiwa) begins at Dahwa-e-Kubra, halfway between dawn and sunset, and lasts until noon.
        val zawalStart = roundToMinute((today.fajr.time + today.maghrib.time) / 2)
        val sunriseEnd = Date(today.sunrise.time + SUNRISE_WINDOW_MINUTES * MINUTE_MILLIS)

        return listOf(
            PrayerWindow(PrayerSlot.FAJR, today.fajr, today.sunrise),
            PrayerWindow(PrayerSlot.SUNRISE, today.sunrise, sunriseEnd),
            PrayerWindow(PrayerSlot.ZAWAL, zawalStart, today.dhuhr),
            PrayerWindow(PrayerSlot.DHUHR, today.dhuhr, today.asr),
            PrayerWindow(PrayerSlot.ASR, today.asr, today.maghrib),
            PrayerWindow(PrayerSlot.MAGHRIB, today.maghrib, today.isha),
            PrayerWindow(PrayerSlot.ISHA, today.isha, tomorrow.fajr)
        )
    }

    private fun nextDay(year: Int, month: Int, day: Int): DateComponents {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day)
            add(Calendar.DAY_OF_MONTH, 1)
        }
        return DateComponents(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun roundToMinute(millis: Long): Date =
        Date((millis + MINUTE_MILLIS / 2) / MINUTE_MILLIS * MINUTE_MILLIS)
}
