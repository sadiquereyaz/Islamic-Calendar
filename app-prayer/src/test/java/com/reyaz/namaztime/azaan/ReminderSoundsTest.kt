package com.reyaz.namaztime.azaan

import android.app.NotificationManager
import android.media.AudioManager
import com.reyaz.feature.prayertimes.PrayerSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSoundsTest {
    @Test
    fun everyPrayerHasTheFirstAzaanUntilItIsGivenAnother() {
        assertEquals(ReminderSound.AAQIB_AZEEZ, SoundChoices().common)
        assertNull(SoundChoices(own = mapOf(PrayerSlot.FAJR to ReminderSound.SILENT)).common)
        assertEquals(ReminderSound.AAQIB_AZEEZ, SoundChoices(own = mapOf(PrayerSlot.FAJR to ReminderSound.AAQIB_AZEEZ)).common)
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
    fun aFileOfTheUserIsReadBackWithItsTitle() {
        val file = ReminderSound.ofOwn(OwnRecording("1f-2", "Makkah: live"))
        assertEquals(file, ReminderSound.fromName(file.name))
        assertTrue(file.isAzaan)
        for (bad in listOf("OWN:", "OWN::x", "OWN:../prefs:x")) assertNull(ReminderSound.fromName(bad))
        // One that was removed no longer counts.
        assertEquals(file, soundOf(file.name, listOf(file)))
        assertNull(soundOf(file.name, emptyList()))
        assertEquals(ReminderSound.SILENT, soundOf("SILENT", emptyList()))
    }

    @Test
    fun aFileIsCalledByItsNameWithoutTheEnding() {
        assertEquals("Azaan 1.2", titleOf("Azaan 1.2.mp3"))
        assertEquals("a b", titleOf("a\nb"))
        assertEquals(".mp3", titleOf(".mp3"))
        assertEquals("Audio", titleOf(null))
    }

    @Test
    fun silentModeHoldsTheAzaanBackUnlessItPlaysAsAnAlarm() {
        val all = NotificationManager.INTERRUPTION_FILTER_ALL
        val none = NotificationManager.INTERRUPTION_FILTER_NONE
        val priority = NotificationManager.INTERRUPTION_FILTER_PRIORITY
        assertFalse(SoundChoices().playWhenQuiet)
        assertFalse(isHeldBack(AudioManager.RINGER_MODE_NORMAL, all, playWhenQuiet = false))
        for (mode in listOf(AudioManager.RINGER_MODE_SILENT, AudioManager.RINGER_MODE_VIBRATE)) {
            assertTrue(isHeldBack(mode, all, playWhenQuiet = false))
            assertFalse(isHeldBack(mode, all, playWhenQuiet = true))
            assertTrue(isHeldBack(mode, none, playWhenQuiet = true))
        }
        assertTrue(isHeldBack(AudioManager.RINGER_MODE_NORMAL, priority, playWhenQuiet = false))
        assertFalse(isHeldBack(AudioManager.RINGER_MODE_NORMAL, priority, playWhenQuiet = true))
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
