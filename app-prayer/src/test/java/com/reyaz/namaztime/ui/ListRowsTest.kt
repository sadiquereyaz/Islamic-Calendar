package com.reyaz.namaztime.ui

import com.reyaz.feature.prayertimes.AsrMadhab
import com.reyaz.feature.prayertimes.PrayerMethod
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.PrayerTimesCalculator
import com.reyaz.feature.prayertimes.REMINDER_SLOTS
import com.reyaz.namaztime.fasting.FastingTime
import com.reyaz.namaztime.masjid.Jamaat
import com.reyaz.namaztime.masjid.Masjid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class ListRowsTest {
    private val day = PrayerTimesCalculator.day(2026, 12, 27, 28.61, 77.21, PrayerMethod.KARACHI, AsrMadhab.HANAFI)

    private fun minute(slot: PrayerSlot) = Calendar.getInstance().run {
        time = day.window(slot).start
        get(Calendar.HOUR_OF_DAY) * 60 + get(Calendar.MINUTE)
    }

    private fun names(masjid: Masjid?, withFasting: Boolean = true) =
        listRows(day, masjid, withFasting).map { listOfNotNull(it.slot?.name, it.fasting?.name).joinToString("/") }

    @Test
    fun calculatedTimesShareTheirRows() {
        assertEquals(listOf("FAJR/SUHOOR", "DHUHR", "ASR", "MAGHRIB/IFTAR", "ISHA"), names(null))
        assertEquals(REMINDER_SLOTS.map { it.name }, names(null, withFasting = false))
    }

    @Test
    fun aMasjidsLaterTimesLeaveSuhoorAndIftarOnTheirOwn() {
        val times = mapOf(
            Jamaat.FAJR to minute(PrayerSlot.FAJR) + 30, Jamaat.DHUHR to 795, Jamaat.ASR to 975,
            Jamaat.MAGHRIB to minute(PrayerSlot.MAGHRIB) + 5, Jamaat.ISHA to 1200
        )
        val masjid = Masjid("a", "Office", times)
        assertEquals(listOf("SUHOOR", "FAJR", "DHUHR", "ASR", "IFTAR", "MAGHRIB", "ISHA"), names(masjid))
        assertEquals(REMINDER_SLOTS.map { it.name }, names(masjid, withFasting = false))
        assertEquals(day.window(PrayerSlot.MAGHRIB).start, listRows(day, masjid, true).first { it.fasting == FastingTime.IFTAR }.time)
        // Only the prayer that is at its calculated time shares its row.
        val sameMaghrib = masjid.copy(times = times + (Jamaat.MAGHRIB to minute(PrayerSlot.MAGHRIB)))
        assertEquals(listOf("SUHOOR", "FAJR", "DHUHR", "ASR", "MAGHRIB/IFTAR", "ISHA"), names(sameMaghrib))
    }

    @Test
    fun staysInOrderOfTime() {
        // A Maghrib set before the sunset comes before iftar.
        val early = Masjid("a", "Office", mapOf(Jamaat.MAGHRIB to minute(PrayerSlot.MAGHRIB) - 10))
        assertEquals(listOf("SUHOOR", "FAJR", "DHUHR", "ASR", "MAGHRIB", "IFTAR", "ISHA"), names(early))
        assertNull(listRows(day, early, true).first { it.slot == PrayerSlot.FAJR }.time)
    }
}
