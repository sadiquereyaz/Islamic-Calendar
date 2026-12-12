package com.reyaz.feature.prayertimes

import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

enum class PrayerSlot { FAJR, SUNRISE, ZAWAL, DHUHR, ASR, MAGHRIB, ISHA }

/** When a prayer can be offered. Sunrise and Zawal are times when salah is not offered. */
data class PrayerWindow(val slot: PrayerSlot, val start: Date, val end: Date) {
    val isForbidden: Boolean get() = slot == PrayerSlot.SUNRISE || slot == PrayerSlot.ZAWAL

    operator fun contains(time: Date): Boolean = !time.before(start) && time.before(end)
}

/** A day's prayer windows, with the sun's rise, highest point and setting. */
data class PrayerDay(
    val windows: List<PrayerWindow>,
    val sunrise: Date,
    val solarNoon: Date,
    val sunset: Date
) {
    fun window(slot: PrayerSlot): PrayerWindow = windows.first { it.slot == slot }
}

/**
 * Calculates the day's prayer times on the device, without the internet, from the sun's
 * position (the low-precision formulas of the US Naval Observatory, good to about a minute).
 */
object PrayerTimesCalculator {
    /** Salah is not offered until the sun has fully risen, about this long after sunrise. */
    private const val SUNRISE_WINDOW_MINUTES = 15

    /** The sun's upper edge touches the horizon, allowing for refraction. */
    private const val SUNRISE_ANGLE = 0.833

    /** Dhuhr is a little after the sun passes its highest point. */
    private const val DHUHR_DELAY_MINUTES = 1.0

    /** Above this latitude Fajr and Isha may never reach their angles in summer. */
    private const val HIGH_LATITUDE = 48.0

    private const val MINUTE_MILLIS = 60_000L
    private const val HOUR_MILLIS = 3_600_000L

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
    ): List<PrayerWindow> = day(year, month, day, latitude, longitude, method, madhab).windows

    /** Like [windows], with the sun's times too. */
    fun day(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        method: PrayerMethod,
        madhab: AsrMadhab
    ): PrayerDay {
        require(method != PrayerMethod.AUTO && madhab != AsrMadhab.AUTO) { "Resolve the method and madhab first" }
        val today = dayTimes(year, month, day, latitude, longitude, method, madhab)
        val next = nextDay(year, month, day)
        val tomorrow = dayTimes(next[0], next[1], next[2], latitude, longitude, method, madhab)

        // Zawal (istiwa) begins at Dahwa-e-Kubra, halfway between dawn and sunset, and lasts until noon.
        val zawalStart = roundToMinute((today.fajr + today.maghrib) / 2)

        val windows = listOf(
            PrayerWindow(PrayerSlot.FAJR, Date(today.fajr), Date(today.sunrise)),
            PrayerWindow(PrayerSlot.SUNRISE, Date(today.sunrise), Date(today.sunrise + SUNRISE_WINDOW_MINUTES * MINUTE_MILLIS)),
            PrayerWindow(PrayerSlot.ZAWAL, Date(zawalStart), Date(today.dhuhr)),
            PrayerWindow(PrayerSlot.DHUHR, Date(today.dhuhr), Date(today.asr)),
            PrayerWindow(PrayerSlot.ASR, Date(today.asr), Date(today.maghrib)),
            PrayerWindow(PrayerSlot.MAGHRIB, Date(today.maghrib), Date(today.isha)),
            PrayerWindow(PrayerSlot.ISHA, Date(today.isha), Date(tomorrow.fajr))
        )
        return PrayerDay(
            windows = windows,
            sunrise = Date(today.sunrise),
            solarNoon = Date(today.dhuhr - (DHUHR_DELAY_MINUTES * MINUTE_MILLIS).toLong()),
            sunset = Date(today.maghrib)
        )
    }

    /** Times of one day, as milliseconds since the epoch, rounded to the minute. */
    private class DayTimes(
        val fajr: Long, val sunrise: Long, val dhuhr: Long,
        val asr: Long, val maghrib: Long, val isha: Long
    )

    private fun dayTimes(
        year: Int, month: Int, day: Int,
        latitude: Double, longitude: Double,
        method: PrayerMethod, madhab: AsrMadhab
    ): DayTimes {
        // Julian date of local noon's day, so the sun's position is taken near the right moment.
        val julianDate = julianDate(year, month, day) - longitude / (15 * 24)
        val sun = SunCalculator(julianDate, latitude)

        // Hours of the day in local solar time. A second pass starts from the first, to refine.
        var fajr = 5.0
        var sunrise = 6.0
        var dhuhr = 12.0
        var asr = 13.0
        var sunset = 18.0
        var isha = 18.0
        repeat(2) {
            fajr = sun.angleTime(method.fajrAngle, fajr / 24, before = true)
            sunrise = sun.angleTime(SUNRISE_ANGLE, sunrise / 24, before = true)
            dhuhr = sun.noon(dhuhr / 24)
            asr = sun.asrTime(madhab.shadowFactor, asr / 24)
            sunset = sun.angleTime(SUNRISE_ANGLE, sunset / 24, before = false)
            isha = sun.angleTime(method.ishaAngle, isha / 24, before = false)
        }

        // Where dawn or nightfall never comes, or comes too late, use a share of the night.
        val night = 24 - (sunset - sunrise)
        val portion = if (abs(latitude) > HIGH_LATITUDE) 1.0 / 7 else 1.0 / 2
        val earliestFajr = sunrise - portion * night
        if (fajr.isNaN() || fajr < earliestFajr) fajr = earliestFajr
        if (method.ishaIntervalMinutes > 0) {
            isha = sunset + method.ishaIntervalMinutes / 60.0
        } else {
            val latestIsha = sunset + portion * night
            if (isha.isNaN() || isha > latestIsha) isha = latestIsha
        }
        dhuhr += DHUHR_DELAY_MINUTES / 60

        // Local solar hours to moments: UTC hours of the day from midnight UTC.
        val midnightUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day)
        }.timeInMillis
        fun moment(hours: Double): Long =
            roundToMinute(midnightUtc + ((hours - longitude / 15) * HOUR_MILLIS).roundToLong())

        return DayTimes(
            fajr = moment(fajr),
            sunrise = moment(sunrise),
            dhuhr = moment(dhuhr),
            asr = moment(asr),
            maghrib = moment(sunset),
            isha = moment(isha)
        )
    }

    /** Julian date at 0h UT of a Gregorian date. */
    internal fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun nextDay(year: Int, month: Int, day: Int): IntArray {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day)
            add(Calendar.DAY_OF_MONTH, 1)
        }
        return intArrayOf(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun roundToMinute(millis: Long): Long =
        Math.floorDiv(millis + MINUTE_MILLIS / 2, MINUTE_MILLIS) * MINUTE_MILLIS
}

/** The sun's place in the sky through one day at [latitude], in degrees, hours in local solar time. */
private class SunCalculator(private val julianDate: Double, private val latitude: Double) {

    private class Position(val declination: Double, val equationOfTime: Double)

    /** Declination and equation of time at [dayFraction] of the day. */
    private fun position(dayFraction: Double): Position {
        val d = julianDate + dayFraction - 2451545.0
        val meanAnomaly = fixAngle(357.529 + 0.98560028 * d)
        val meanLongitude = fixAngle(280.459 + 0.98564736 * d)
        val eclipticLongitude = fixAngle(meanLongitude + 1.915 * dsin(meanAnomaly) + 0.020 * dsin(2 * meanAnomaly))
        val obliquity = 23.439 - 0.00000036 * d
        val rightAscension = fixHour(datan2(dcos(obliquity) * dsin(eclipticLongitude), dcos(eclipticLongitude)) / 15)
        return Position(
            declination = dasin(dsin(obliquity) * dsin(eclipticLongitude)),
            equationOfTime = meanLongitude / 15 - rightAscension
        )
    }

    /** When the sun is highest. */
    fun noon(dayFraction: Double): Double = fixHour(12 - position(dayFraction).equationOfTime)

    /** When the sun is [angle] degrees below the horizon, [before] or after noon. NaN if it never is. */
    fun angleTime(angle: Double, dayFraction: Double, before: Boolean): Double {
        val declination = position(dayFraction).declination
        val cosine = (-dsin(angle) - dsin(declination) * dsin(latitude)) / (dcos(declination) * dcos(latitude))
        if (cosine < -1 || cosine > 1) return Double.NaN
        val hours = dacos(cosine) / 15
        return noon(dayFraction) + if (before) -hours else hours
    }

    /** When a shadow is [factor] times an object's length longer than at noon. */
    fun asrTime(factor: Int, dayFraction: Double): Double {
        val declination = position(dayFraction).declination
        val angle = -Math.toDegrees(atan(1 / (factor + tan(Math.toRadians(abs(latitude - declination))))))
        return angleTime(angle, dayFraction, before = false)
    }

    private fun dsin(degrees: Double) = sin(Math.toRadians(degrees))
    private fun dcos(degrees: Double) = cos(Math.toRadians(degrees))
    private fun dasin(x: Double) = Math.toDegrees(asin(x))
    private fun dacos(x: Double) = Math.toDegrees(acos(x))
    private fun datan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
    private fun fixAngle(a: Double) = a - 360 * floor(a / 360)
    private fun fixHour(h: Double) = h - 24 * floor(h / 24)
}
