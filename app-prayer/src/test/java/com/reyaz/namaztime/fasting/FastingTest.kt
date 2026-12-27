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
    private val ramadanStart = PrayerDate(2027, 2, 8)

    private fun state(reminder: FastingReminder, everyDay: Boolean) =
        FastingState(everyDay, FastingTime.entries.associateWith { reminder })

    private fun next(state: FastingState, time: FastingTime, now: Date) = nextReminder(
        state, time, today, now.time,
        isRamadan = { it.toDate() >= ramadanStart.toDate() && it.toDate() < ramadanStart.plusDays(30).toDate() },
        dayOf = ::day
    )

    @Test
    fun suhoorEndsWithFajrAndIftarIsMaghrib() {
        assertEquals(day(today).window(PrayerSlot.FAJR).start, FastingTime.SUHOOR.on(day(today)))
        assertEquals(day(today).window(PrayerSlot.MAGHRIB).start, FastingTime.IFTAR.on(day(today)))
    }

    @Test
    fun remindsBeforeSuhoorEndsAndAtIftar() {
        val on = state(FastingReminder(isOn = true, minutesBefore = 45), everyDay = true)
        assertEquals(FastingTime.SUHOOR.on(day(today)).time - 45 * 60_000L, on.reminderTime(FastingTime.SUHOOR, day(today))?.time)
        assertEquals(FastingTime.IFTAR.on(day(today)), on.reminderTime(FastingTime.IFTAR, day(today)))
        assertNull(FastingState(everyDay = true).reminderTime(FastingTime.IFTAR, day(today)))
    }

    @Test
    fun waitsForRamadanUnlessShownEveryDay() {
        val noon = day(today).solarNoon
        val reminder = FastingReminder(isOn = true)
        assertEquals(FastingTime.IFTAR.on(day(today)), next(state(reminder, everyDay = true), FastingTime.IFTAR, noon))
        assertEquals(FastingTime.IFTAR.on(day(ramadanStart)), next(state(reminder, everyDay = false), FastingTime.IFTAR, noon))
        assertNull(next(state(FastingReminder(), everyDay = true), FastingTime.IFTAR, noon))
    }

    @Test
    fun keepsToTheChosenDays() {
        // 27 December 2026 is a Sunday, so Monday is the next day and Thursday the 31st.
        val fasts = FastingReminder(isOn = true, days = setOf(Calendar.MONDAY, Calendar.THURSDAY))
        val state = state(fasts, everyDay = true)
        assertEquals(FastingTime.IFTAR.on(day(today.plusDays(1))), next(state, FastingTime.IFTAR, day(today).solarNoon))
        val afterMonday = Date(FastingTime.IFTAR.on(day(today.plusDays(1))).time)
        assertEquals(FastingTime.IFTAR.on(day(today.plusDays(4))), next(state, FastingTime.IFTAR, afterMonday))
    }
}
