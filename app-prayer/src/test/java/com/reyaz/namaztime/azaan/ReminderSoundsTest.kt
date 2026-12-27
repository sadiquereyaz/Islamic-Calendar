package com.reyaz.namaztime.azaan

import com.reyaz.feature.prayertimes.PrayerSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSoundsTest {
    @Test
    fun aPrayerUsesTheMainSoundUntilItHasItsOwn() {
        val choices = SoundChoices(ReminderSound.BEAUTIFUL_ADHAN, mapOf(PrayerSlot.FAJR to ReminderSound.SILENT))
        assertEquals(ReminderSound.SILENT, choices.of(PrayerSlot.FAJR))
        assertEquals(ReminderSound.BEAUTIFUL_ADHAN, choices.of(PrayerSlot.ISHA))
    }

    @Test
    fun aSoundThatWasTakenOutIsForgotten() {
        assertNull(ReminderSound.fromName("MADINAH"))
        for (sound in ReminderSound.entries) assertEquals(sound, ReminderSound.fromName(sound.name))
    }

    @Test
    fun theAzaanRisesSlowlyToFullVolume() {
        val volumes = (0L..12_000L step 500).map { fadeVolume(it, 12_000) }
        assertTrue(volumes.first() < 0.01f)
        assertEquals(0.25f, fadeVolume(6_000, 12_000), 0.001f)
        assertEquals(1f, volumes.last(), 0f)
        assertEquals(volumes.sorted(), volumes)
    }
}
