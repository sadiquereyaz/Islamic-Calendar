package com.reyaz.namaztime.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerSlot
import java.util.Date
import kotlin.math.PI
import kotlin.math.cos

private const val HOUR = 3_600_000L
private const val DAY = 24 * HOUR

/** The colours of the sky from the top of the screen to the bottom. White text reads on all of them. */
data class Sky(val top: Color, val bottom: Color) {
    companion object {
        val Night = Sky(Color(0xFF070B22), Color(0xFF1A2150))
        val Dawn = Sky(Color(0xFF1A2250), Color(0xFF6B4668))
        val Sunrise = Sky(Color(0xFF33457C), Color(0xFFA0563A))
        val Day = Sky(Color(0xFF18517F), Color(0xFF2F6E98))
        val Sunset = Sky(Color(0xFF38295F), Color(0xFFA44B34))
    }
}

/** The sky at a time of [day], blending from one part of the day to the next. */
fun skyAt(now: Date, day: PrayerDay): Sky {
    val fajr = day.window(PrayerSlot.FAJR).start.time
    val isha = day.window(PrayerSlot.ISHA).start.time
    val sunrise = day.sunrise.time
    val sunset = day.sunset.time
    // Held apart, so short days and far northern summers keep the right order.
    val keys = listOf(
        fajr - HOUR to Sky.Night,
        fajr + (sunrise - fajr) / 3 to Sky.Dawn,
        sunrise to Sky.Sunrise,
        minOf(sunrise + HOUR, day.solarNoon.time) to Sky.Day,
        maxOf(sunset - HOUR, day.solarNoon.time) to Sky.Day,
        sunset to Sky.Sunset,
        maxOf(isha, sunset + 1) to Sky.Night
    )
    val time = now.time
    if (time <= keys.first().first || time >= keys.last().first) return Sky.Night
    val after = keys.indexOfFirst { it.first > time }
    val (start, from) = keys[after - 1]
    val (end, to) = keys[after]
    val part = (time - start).toFloat() / (end - start)
    return Sky(lerp(from.top, to.top, part), lerp(from.bottom, to.bottom, part))
}

/** Where a time falls across the day from midnight to midnight by the sun: 0 to 1, with noon at a half. */
fun dayFraction(time: Date, solarNoon: Date): Float =
    Math.floorMod(time.time - solarNoon.time + DAY / 2, DAY).toFloat() / DAY

/** How high the sun's path is there: 1 at noon, -1 at midnight. */
fun sunHeight(fraction: Float): Float = -cos(2 * PI * fraction).toFloat()
