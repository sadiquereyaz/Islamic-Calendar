package com.reyaz.namaztime.ui

import com.reyaz.feature.prayertimes.AsrMadhab
import com.reyaz.feature.prayertimes.PrayerMethod
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.PrayerTimesCalculator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class NowLineTest {
    private val day = PrayerTimesCalculator.day(2026, 12, 27, 28.61, 77.21, PrayerMethod.KARACHI, AsrMadhab.HANAFI)

    @Test
    fun onlyTheLastQuarterHourOfAsrIsNearlyOver() {
        val asr = day.window(PrayerSlot.ASR)
        assertFalse(isAsrNearlyOver(asr, Date(day.sunset.time - 16 * 60_000L)))
        assertTrue(isAsrNearlyOver(asr, Date(day.sunset.time - 15 * 60_000L)))
        assertTrue(isAsrNearlyOver(asr, Date(day.sunset.time - 60_000L)))
        val dhuhr = day.window(PrayerSlot.DHUHR)
        assertFalse(isAsrNearlyOver(dhuhr, Date(dhuhr.end.time - 60_000L)))
    }
}
