package com.reyaz.namaztime.masjid

import com.reyaz.feature.prayertimes.AsrMadhab
import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerMethod
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.PrayerTimesCalculator
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

class MasjidTest {
    private val zone = TimeZone.getDefault()

    @Before
    fun inDelhi() = TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"))

    @After
    fun restoreZone() = TimeZone.setDefault(zone)

    /** Days of December 2026. The 25th is a Friday. */
    private fun december(day: Int): PrayerDay =
        PrayerTimesCalculator.day(2026, 12, day, 28.61, 77.21, PrayerMethod.KARACHI, AsrMadhab.HANAFI)

    private fun at(day: Int, hour: Int, minute: Int): Date = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.DECEMBER, day, hour, minute)
    }.time

    private val masjid = Masjid(
        id = "home",
        name = "Home",
        times = mapOf(
            Jamaat.FAJR to JamaatTime.Fixed(6 * 60 + 15),
            Jamaat.DHUHR to JamaatTime.Fixed(13 * 60 + 15),
            Jamaat.JUMUAH to JamaatTime.Fixed(13 * 60 + 45),
            Jamaat.MAGHRIB to JamaatTime.AfterAzaan(5),
            Jamaat.ISHA to JamaatTime.Fixed(20 * 60)
        ),
        updatedAt = at(20, 9, 0).time
    )

    @Test
    fun fixedTimesFollowTheClock() {
        assertEquals(at(26, 13, 15), masjid.timeOf(PrayerSlot.DHUHR, december(26)))
        assertEquals(at(27, 6, 15), masjid.timeOf(PrayerSlot.FAJR, december(27)))
    }

    @Test
    fun timesAfterTheAzaanFollowTheSun() {
        for (day in listOf(1, 27)) {
            val azaan = december(day).window(PrayerSlot.MAGHRIB).start
            assertEquals(azaan.time + 5 * 60_000L, masjid.timeOf(PrayerSlot.MAGHRIB, december(day))!!.time)
        }
    }

    @Test
    fun jumuahTakesTheDhuhrPlaceOnlyOnFridays() {
        assertEquals(at(25, 13, 45), masjid.timeOf(PrayerSlot.DHUHR, december(25)))
        assertEquals(Jamaat.DHUHR, masjid.jamaat(PrayerSlot.DHUHR, december(26).solarNoon))
        val without = masjid.copy(times = masjid.times - Jamaat.JUMUAH)
        assertEquals(at(25, 13, 15), without.timeOf(PrayerSlot.DHUHR, december(25)))
    }

    @Test
    fun ishaAfterMidnightBelongsToTheEveningBefore() {
        val late = masjid.copy(times = mapOf(Jamaat.ISHA to JamaatTime.Fixed(15)))
        assertEquals(at(27, 0, 15), late.timeOf(PrayerSlot.ISHA, december(26)))
        // Just after midnight it is still to come.
        assertEquals(at(27, 0, 15), late.next(listOf(december(26), december(27), december(28)), at(27, 0, 5))!!.time)
    }

    @Test
    fun nextIsTheCongregationEvenWhenItsAzaanHasPassed() {
        val days = listOf(december(25), december(26), december(27))
        val next = masjid.next(days, at(26, 13, 0))!!
        assertEquals(PrayerSlot.DHUHR, next.slot)
        assertEquals(at(26, 13, 15), next.time)
        assertTrue(next.azaan.before(at(26, 13, 0)))
        // Asr has no time, so its azaan counts, and after Isha comes tomorrow's Fajr.
        assertEquals(december(26).window(PrayerSlot.ASR).start, masjid.next(days, at(26, 13, 15))!!.time)
        assertEquals(at(27, 6, 15), masjid.next(days, at(26, 20, 0))!!.time)
    }

    @Test
    fun remindersFallBackToTheAzaan() {
        val state = MasjidState(
            masjids = listOf(masjid),
            reminders = mapOf(
                PrayerSlot.DHUHR to JamaatReminder("home", 15),
                PrayerSlot.ASR to JamaatReminder("home", 15),
                PrayerSlot.ISHA to JamaatReminder("deleted", 15)
            )
        )
        val day = december(26)
        assertEquals(at(26, 13, 0), state.reminderTime(PrayerSlot.DHUHR, day))
        for (slot in listOf(PrayerSlot.ASR, PrayerSlot.ISHA, PrayerSlot.FAJR)) {
            assertEquals(day.window(slot).start, state.reminderTime(slot, day))
        }
    }

    @Test
    fun asksAgainAfterAMonthOrWhenTheAzaanHasOvertakenATime() {
        assertFalse(masjid.mayHaveChanged(at(27, 9, 0), december(27)))
        assertTrue(masjid.copy(updatedAt = at(27, 9, 0).time - 31L * 86_400_000).mayHaveChanged(at(27, 9, 0), december(27)))
        val early = masjid.copy(times = mapOf(Jamaat.FAJR to JamaatTime.Fixed(4 * 60)))
        assertTrue(early.mayHaveChanged(at(27, 9, 0), december(27)))
    }

    @Test
    fun savedTimesAreReadBack() {
        for (time in masjid.times.values) assertEquals(time, JamaatTime.decode(time.encode()))
        for (bad in listOf(null, "", "F", "F1440", "A-1", "X5")) assertNull(JamaatTime.decode(bad))
    }
}
