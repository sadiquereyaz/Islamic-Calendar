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
        )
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

    private val office = masjid.copy(id = "office", name = "Office", times = masjid.times + (Jamaat.ASR to 16 * 60 + 15))
    private val weekend = setOf(Calendar.SATURDAY, Calendar.SUNDAY)
    private val both = MasjidState(masjids = listOf(masjid, office))

    @Test
    fun aDayBelongsToOneTabOnly() {
        val state = both.withReminder(PrayerSlot.ASR, "office", TabReminder(weekend, 15))
        assertEquals(weekend.associateWith { "office" }, state.takenDays(PrayerSlot.ASR, "home"))
        assertEquals(emptyMap<Int, String?>(), state.takenDays(PrayerSlot.ASR, "office"))
        assertEquals(emptyMap<Int, String?>(), state.takenDays(PrayerSlot.ISHA, "home"))

        val moved = state.withReminder(PrayerSlot.ASR, "home", TabReminder(setOf(Calendar.SATURDAY, Calendar.MONDAY)))
        assertEquals(setOf(Calendar.SUNDAY), moved.reminder(PrayerSlot.ASR, "office")?.days)
        assertEquals(15, moved.reminder(PrayerSlot.ASR, "office")?.minutesBefore)
        assertEquals(setOf(Calendar.SATURDAY, Calendar.MONDAY), moved.reminder(PrayerSlot.ASR, "home")?.days)
        // Losing its last day ends a reminder.
        val taken = moved.withReminder(PrayerSlot.ASR, null, TabReminder(EVERY_DAY))
        assertNull(taken.reminder(PrayerSlot.ASR, "office"))
        assertNull(taken.reminder(PrayerSlot.ASR, "home"))
        assertEquals(EVERY_DAY.associateWith { null }, taken.takenDays(PrayerSlot.ASR, "home"))
    }

    @Test
    fun turningOneOffLeavesTheOthers() {
        val state = both
            .withReminder(PrayerSlot.ASR, "office", TabReminder(weekend))
            .withReminder(PrayerSlot.ASR, "home", TabReminder(EVERY_DAY - weekend))
            .withReminder(PrayerSlot.ASR, "home", null)
        assertNull(state.reminder(PrayerSlot.ASR, "home"))
        assertEquals(weekend, state.reminder(PrayerSlot.ASR, "office")?.days)
    }

    @Test
    fun deletingAMasjidDeletesItsReminders() {
        val state = both
            .withReminder(PrayerSlot.ASR, "office", TabReminder(weekend))
            .withReminder(PrayerSlot.ISHA, "office", TabReminder(EVERY_DAY))
            .withReminder(PrayerSlot.ASR, "home", TabReminder(EVERY_DAY - weekend))
            .without("office")
        assertEquals(listOf(masjid), state.masjids)
        assertEquals(emptyMap<Int, String?>(), state.takenDays(PrayerSlot.ASR, "home"))
        // 26 December 2026 is a Saturday.
        assertNull(state.reminderTime(PrayerSlot.ASR, december(26)))
        assertNull(state.reminderTime(PrayerSlot.ISHA, december(26)))
        assertEquals(december(28).window(PrayerSlot.ASR).start, state.reminderTime(PrayerSlot.ASR, december(28)))
    }

    @Test
    fun remindsByTheTabThatHasTheDay() {
        val state = both
            .withReminder(PrayerSlot.DHUHR, null, TabReminder(EVERY_DAY))
            .withReminder(PrayerSlot.DHUHR, "home", TabReminder(weekend, 15))
        assertEquals(at(26, 13, 0), state.reminderTime(PrayerSlot.DHUHR, december(26)))
        assertEquals(december(28).window(PrayerSlot.DHUHR).start, state.reminderTime(PrayerSlot.DHUHR, december(28)))
        assertTrue(state.remindsOn(PrayerSlot.DHUHR, "home", december(26)))
        assertFalse(state.remindsOn(PrayerSlot.DHUHR, null, december(26)))
        assertNull(state.reminderTime(PrayerSlot.FAJR, december(26)))
        assertEquals("home", state.rangAt(PrayerSlot.DHUHR, at(26, 13, 0))?.first?.id)
        assertNull(state.rangAt(PrayerSlot.DHUHR, december(28).window(PrayerSlot.DHUHR).start))
    }

    @Test
    fun anIshaAfterMidnightKeepsTheDayOfItsEvening() {
        val late = masjid.copy(times = mapOf(Jamaat.ISHA to 15))
        val state = MasjidState(listOf(late)).withReminder(PrayerSlot.ISHA, "home", TabReminder(setOf(Calendar.SATURDAY), 5))
        assertEquals(at(27, 0, 10), state.reminderTime(PrayerSlot.ISHA, december(26)))
        assertEquals("home", state.rangAt(PrayerSlot.ISHA, at(27, 0, 10))?.first?.id)
    }

    @Test
    fun savedRemindersAreReadBack() {
        val tabs = mapOf(null to TabReminder(setOf(2, 3)), "office" to TabReminder(weekend, 15))
        assertEquals(tabs, decodeReminders(encodeReminders(tabs)))
        assertEquals("- 23 0;office 17 15", encodeReminders(tabs))
        for (none in listOf(null, "", "office", "office 89 5", "- 1 x")) assertTrue(decodeReminders(none).isEmpty())
        assertEquals(setOf(Calendar.MONDAY, Calendar.FRIDAY), decodeDays("26"))
        for (none in listOf(null, "", "89x")) assertNull(decodeDays(none))
    }

    @Test
    fun savedTimesAreReadBack() {
        assertEquals(795, decodeMinute("F795"))
        for (bad in listOf(null, "", "F", "F1440", "F-1", "A5", "X5")) assertNull(decodeMinute(bad))
    }
}
