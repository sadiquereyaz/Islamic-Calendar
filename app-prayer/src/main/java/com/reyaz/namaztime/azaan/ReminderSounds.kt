package com.reyaz.namaztime.azaan

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.REMINDER_SLOTS
import com.reyaz.namaztime.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** What is known of a recording: who shared it, on which terms, and where. */
data class Credit(val title: String, val author: String? = null, val licence: String? = null, val url: String? = null)

/** What a reminder sounds like. The names are saved, so they must not change. */
enum class ReminderSound(
    @get:StringRes val label: Int,
    /** The recording, for the azaans. */
    @get:RawRes val recording: Int? = null,
    val credit: Credit? = null
) {
    AAQIB_AZEEZ(
        R.string.sound_aaqib_azeez, R.raw.azaan_aaqib_azeez,
        Credit(
            "The Adhan - Muslim Call to Prayer", "Atcovi", "CC0 1.0",
            "https://commons.wikimedia.org/wiki/File:The_Adhan_-_Muslim_Call_to_Prayer_-_Aaqib_Azeez.mp3"
        )
    ),
    BEAUTIFUL_ADHAN(
        R.string.sound_beautiful_adhan, R.raw.azaan_beautiful_adhan,
        Credit("Beautiful adhan", "Adam-synagda", "CC0 1.0", "https://commons.wikimedia.org/wiki/File:Beautiful_adhan.ogg")
    ),
    ABDUL_BASIT(R.string.sound_abdul_basit, R.raw.azaan_abdul_basit, Credit("Abdul-Basit", "PrayTimes.org")),
    NAJEE_QAZAZ(R.string.sound_najee_qazaz, R.raw.azaan_najee_qazaz, Credit("Najee Qazaz, Palestine")),
    OMAR_AL_KAZABRI(R.string.sound_omar_al_kazabri, R.raw.azaan_omar_al_kazabri, Credit("Omar Al-Kazabri, Morocco")),
    PHONE(R.string.sound_phone),
    SILENT(R.string.sound_silent);

    val isAzaan: Boolean get() = recording != null

    companion object {
        /** Null for a sound that has been taken out since it was chosen, so the default is used instead. */
        fun fromName(name: String?): ReminderSound? = entries.firstOrNull { it.name == name }
    }
}

/** The sound of each prayer: [main], unless the prayer was given another. */
data class SoundChoices(
    val main: ReminderSound = ReminderSound.AAQIB_AZEEZ,
    val own: Map<PrayerSlot, ReminderSound> = emptyMap(),
    /** Plays the azaan as an alarm, which silent and vibrate mode do not hold back. */
    val playWhenQuiet: Boolean = false
) {
    fun of(slot: PrayerSlot): ReminderSound = own[slot] ?: main

    /** The sound that every prayer has, or null when they differ. */
    val common: ReminderSound? get() = REMINDER_SLOTS.map { of(it) }.distinct().singleOrNull()
}

/**
 * Whether the phone's own settings hold an azaan back. Do Not Disturb always counts, except that Android itself
 * decides about alarms: it mutes them when the user's Do Not Disturb does not let them through.
 */
internal fun isHeldBack(ringerMode: Int, interruptionFilter: Int, playWhenQuiet: Boolean): Boolean {
    if (playWhenQuiet) return interruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE
    return ringerMode != AudioManager.RINGER_MODE_NORMAL ||
        (interruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            interruptionFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN)
}

private val Context.soundDataStore by preferencesDataStore(name = "reminder_sounds")

class SoundRepository(context: Context) {
    private val dataStore = context.applicationContext.soundDataStore

    val choices: Flow<SoundChoices> = dataStore.data.map { pref ->
        SoundChoices(
            main = ReminderSound.fromName(pref[MAIN]) ?: ReminderSound.AAQIB_AZEEZ,
            own = REMINDER_SLOTS.mapNotNull { slot -> ReminderSound.fromName(pref[key(slot)])?.let { slot to it } }.toMap(),
            playWhenQuiet = pref[WHEN_QUIET] ?: false
        )
    }.distinctUntilChanged()

    /** Gives every prayer this sound. */
    suspend fun setAll(sound: ReminderSound) {
        dataStore.edit { pref ->
            pref[MAIN] = sound.name
            REMINDER_SLOTS.forEach { pref.remove(key(it)) }
        }
    }

    suspend fun setOwn(slot: PrayerSlot, sound: ReminderSound) {
        dataStore.edit { it[key(slot)] = sound.name }
    }

    suspend fun setPlayWhenQuiet(play: Boolean) {
        dataStore.edit { it[WHEN_QUIET] = play }
    }

    private companion object {
        val WHEN_QUIET = booleanPreferencesKey("play_when_quiet")
        val MAIN = stringPreferencesKey("main")
        fun key(slot: PrayerSlot) = stringPreferencesKey("own_${slot.name}")
    }
}
