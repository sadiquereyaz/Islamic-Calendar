package com.reyaz.islamiccalendar.data.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class PrayerTimesCalculatorTest {
    private val delhi = PrayerTimesCalculator.windows(
        year = 2026, month = 12, day = 12,
        latitude = 28.6139, longitude = 77.2090,
        method = PrayerMethod.KARACHI, madhab = AsrMadhab.HANAFI
    )

    private fun istTime(date: Date): String = SimpleDateFormat("HH:mm", Locale.ROOT)
        .apply { timeZone = TimeZone.getTimeZone("Asia/Kolkata") }
        .format(date)

    private fun window(slot: PrayerSlot) = delhi.first { it.slot == slot }

    @Test
    fun listsEveryWindowInOrder() {
        assertEquals(PrayerSlot.entries, delhi.map { it.slot })
        delhi.forEach { assertTrue("${it.slot} ends after it starts", it.end.after(it.start)) }
    }

    @Test
    fun eachPrayerEndsWhenTheNextBegins() {
        assertEquals(window(PrayerSlot.SUNRISE).start, window(PrayerSlot.FAJR).end)
        assertEquals(window(PrayerSlot.ASR).start, window(PrayerSlot.DHUHR).end)
        assertEquals(window(PrayerSlot.MAGHRIB).start, window(PrayerSlot.ASR).end)
        assertEquals(window(PrayerSlot.ISHA).start, window(PrayerSlot.MAGHRIB).end)
        assertEquals(window(PrayerSlot.DHUHR).start, window(PrayerSlot.ZAWAL).end)
    }

    @Test
    fun ishaLastsUntilTheNextFajr() {
        val nextFajr = PrayerTimesCalculator.windows(
            2026, 12, 13, 28.6139, 77.2090, PrayerMethod.KARACHI, AsrMadhab.HANAFI
        ).first().start
        assertEquals(istTime(nextFajr), istTime(window(PrayerSlot.ISHA).end))
    }

    @Test
    fun delhiTimesAreAsPublished() {
        // Published Karachi/Hanafi times for New Delhi on 12 Dec 2026, within a couple of minutes.
        assertNear("05:4", istTime(window(PrayerSlot.FAJR).start))
        assertNear("12:1", istTime(window(PrayerSlot.DHUHR).start))
        assertNear("17:2", istTime(window(PrayerSlot.MAGHRIB).start))
    }

    @Test
    fun hanafiAsrIsLaterThanShafi() {
        val shafi = PrayerTimesCalculator.windows(
            2026, 12, 12, 28.6139, 77.2090, PrayerMethod.KARACHI, AsrMadhab.SHAFI
        ).first { it.slot == PrayerSlot.ASR }
        assertTrue(window(PrayerSlot.ASR).start.after(shafi.start))
    }

    @Test
    fun autoPicksTheRegionsMethod() {
        assertEquals(PrayerMethod.KARACHI, PrayerMethod.AUTO.resolve("IN"))
        assertEquals(PrayerMethod.NORTH_AMERICA, PrayerMethod.AUTO.resolve("us"))
        assertEquals(PrayerMethod.MUSLIM_WORLD_LEAGUE, PrayerMethod.AUTO.resolve(""))
        assertEquals(AsrMadhab.HANAFI, AsrMadhab.AUTO.resolve("PK"))
        assertEquals(AsrMadhab.SHAFI, AsrMadhab.AUTO.resolve("MY"))
        assertEquals(PrayerMethod.QATAR, PrayerMethod.QATAR.resolve("IN"))
    }

    @Test
    fun qiblaFromDelhiIsWestSouthWest() {
        assertEquals(266.6, QiblaDirection.from(28.61, 77.21), 0.1)
        assertEquals(58.5, QiblaDirection.from(40.7128, -74.0060), 0.5)
    }

    private fun assertNear(prefix: String, actual: String) =
        assertTrue("Expected $prefix*, was $actual", actual.startsWith(prefix))
}
