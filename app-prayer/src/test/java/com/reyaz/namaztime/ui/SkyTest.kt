package com.reyaz.namaztime.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.reyaz.feature.prayertimes.AsrMadhab
import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerMethod
import com.reyaz.feature.prayertimes.PrayerTimesCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class SkyTest {
    private fun day(month: Int, latitude: Double, longitude: Double): PrayerDay =
        PrayerTimesCalculator.day(2026, month, 21, latitude, longitude, PrayerMethod.KARACHI, AsrMadhab.HANAFI)

    private val delhi = day(12, 28.61, 77.21)

    @Test
    fun skyFollowsTheSun() {
        assertEquals(Sky.Sunrise, skyAt(delhi.sunrise, delhi))
        assertEquals(Sky.Day, skyAt(delhi.solarNoon, delhi))
        assertEquals(Sky.Sunset, skyAt(delhi.sunset, delhi))
        assertEquals(Sky.Night, skyAt(Date(delhi.solarNoon.time + 11 * 3_600_000L), delhi))
    }

    /** 4.5 to 1 is what small text needs. */
    @Test
    fun whiteTextReadsAtEveryMinute() {
        for (place in listOf(delhi, day(6, 28.61, 77.21), day(6, 59.9, 10.7), day(12, 59.9, 10.7))) {
            for (minute in -720..720) {
                val sky = skyAt(Date(place.solarNoon.time + minute * 60_000L), place)
                for (color in listOf(sky.top, sky.bottom)) {
                    val contrast = 1.05f / (color.luminance() + 0.05f)
                    assertTrue("$contrast at $minute", contrast >= 4.5f)
                }
            }
        }
        assertEquals(1f, Color.White.luminance(), 0.001f)
    }

    @Test
    fun theSunIsHighestAtNoon() {
        assertEquals(0.5f, dayFraction(delhi.solarNoon, delhi.solarNoon), 0.0001f)
        assertEquals(1f, sunHeight(0.5f), 0.0001f)
        assertEquals(-1f, sunHeight(0f), 0.0001f)
        assertEquals(sunHeight(dayFraction(delhi.sunrise, delhi.solarNoon)), sunHeight(dayFraction(delhi.sunset, delhi.solarNoon)), 0.02f)
    }
}
