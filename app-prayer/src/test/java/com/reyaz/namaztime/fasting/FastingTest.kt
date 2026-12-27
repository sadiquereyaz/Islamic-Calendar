package com.reyaz.namaztime.fasting

import com.reyaz.feature.prayertimes.AsrMadhab
import com.reyaz.feature.prayertimes.PrayerDate
import com.reyaz.feature.prayertimes.PrayerMethod
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.PrayerTimesCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.Date

class FastingTest {
    private fun day(date: PrayerDate) =
        PrayerTimesCalculator.day(date.year, date.month, date.day, 28.61, 77.21, PrayerMethod.KARACHI, AsrMadhab.HANAFI)

    private val today = PrayerDate(2026, 12, 27)

    private fun state(reminder: FastingReminder, isShown: Boolean = true) =
        FastingState(isShown, FastingTime.entries.associateWith { reminder })

    private fun next(state: FastingState, time: FastingTime, now: Date) = nextReminder(state, time, today, now.time, ::day)

    @Test
    fun suhoorEndsWithFajrAndIftarIsMaghrib() {
        assertEquals(day(today).window(PrayerSlot.FAJR).start, FastingTime.SUHOOR.on(day(today)))
        assertEquals(day(today).window(PrayerSlot.MAGHRIB).start, FastingTime.IFTAR.on(day(today)))
    }

    @Test
    fun remindsBeforeSuhoorEndsAndAtIftar() {
        val on = state(FastingReminder(isOn = true, minutesBefore = 45))
        assertEquals(FastingTime.SUHOOR.on(day(today)).time - 45 * 60_000L, on.reminderTime(FastingTime.SUHOOR, day(today))?.time)
        assertEquals(FastingTime.IFTAR.on(day(today)), on.reminderTime(FastingTime.IFTAR, day(today)))
        assertNull(FastingState().reminderTime(FastingTime.IFTAR, day(today)))
    }

    @Test
    fun remindsOnlyWhileShownAndOn() {
        val noon = day(today).solarNoon
        val on = FastingReminder(isOn = true)
        assertEquals(FastingTime.IFTAR.on(day(today)), next(state(on), FastingTime.IFTAR, noon))
        assertNull(next(state(on, isShown = false), FastingTime.IFTAR, noon))
        assertNull(next(state(FastingReminder()), FastingTime.IFTAR, noon))
    }

    @Test
    fun keepsToTheChosenDays() {
        // 27 December 2026 is a Sunday, so Monday is the next day and Thursday the 31st.
        val fasts = FastingReminder(isOn = true, days = setOf(Calendar.MONDAY, Calendar.THURSDAY))
        val state = state(fasts)
        assertEquals(FastingTime.IFTAR.on(day(today.plusDays(1))), next(state, FastingTime.IFTAR, day(today).solarNoon))
        val afterMonday = Date(FastingTime.IFTAR.on(day(today.plusDays(1))).time)
        assertEquals(FastingTime.IFTAR.on(day(today.plusDays(4))), next(state, FastingTime.IFTAR, afterMonday))
    }
}
