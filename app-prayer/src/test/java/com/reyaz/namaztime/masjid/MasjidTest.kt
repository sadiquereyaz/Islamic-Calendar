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
            Jamaat.FAJR to 6 * 60 + 15,
            Jamaat.DHUHR to 13 * 60 + 15,
            Jamaat.JUMUAH to 13 * 60 + 45,
            Jamaat.MAGHRIB to 17 * 60 + 40,
            Jamaat.ISHA to 20 * 60
        ),
        updatedAt = at(20, 9, 0).time
    )

    @Test
    fun fixedTimesFollowTheClock() {
        assertEquals(at(26, 13, 15), masjid.timeOf(PrayerSlot.DHUHR, december(26)))
        assertEquals(at(27, 6, 15), masjid.timeOf(PrayerSlot.FAJR, december(27)))
    }

    @Test
    fun aNewMasjidStartsFromTheCalculatedTimes() {
        val day = december(26)
        val times = suggestedTimes(day)
        assertEquals(Jamaat.entries.toSet(), times.keys)
        for ((jamaat, minute) in times) {
            assertEquals(0, minute % 5)
            val late = masjid.copy(times = mapOf(jamaat to minute)).timeOf(jamaat.slot, day)?.time ?: continue
            assertTrue(late - day.window(jamaat.slot).start.time in 0 until 5 * 60_000L)
        }
        assertEquals(13 * 60 + 15, roundedMinute(at(26, 13, 11)))
        assertEquals(13 * 60 + 15, roundedMinute(at(26, 13, 15)))
        assertEquals(0, roundedMinute(at(26, 23, 58)))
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
        val late = masjid.copy(times = mapOf(Jamaat.ISHA to 15))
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
        val early = masjid.copy(times = mapOf(Jamaat.FAJR to 4 * 60))
        val now = at(27, 9, 0)
        assertFalse(early.copy(updatedAt = now.time - 86_400_000L).mayHaveChanged(now, december(27)))
        assertTrue(early.copy(updatedAt = now.time - 8 * 86_400_000L).mayHaveChanged(now, december(27)))
    }

    @Test
    fun remindsOnEveryDayUnlessSomeWereChosen() {
        // 27 December 2026 is a Sunday.
        val state = MasjidState(days = mapOf(PrayerSlot.FAJR to setOf(Calendar.MONDAY, Calendar.FRIDAY)))
        assertFalse(state.remindsOn(PrayerSlot.FAJR, december(27)))
        assertTrue(state.remindsOn(PrayerSlot.FAJR, december(28)))
        assertTrue(state.remindsOn(PrayerSlot.ISHA, december(27)))
        assertEquals(setOf(Calendar.MONDAY, Calendar.FRIDAY), decodeDays("26"))
        for (none in listOf(null, "", "89x")) assertNull(decodeDays(none))
    }

    @Test
    fun savedTimesAreReadBack() {
        assertEquals(795, decodeMinute("F795"))
        for (bad in listOf(null, "", "F", "F1440", "F-1", "A5", "X5")) assertNull(decodeMinute(bad))
    }
}
