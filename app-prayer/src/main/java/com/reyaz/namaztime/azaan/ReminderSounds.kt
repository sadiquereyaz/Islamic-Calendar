package com.reyaz.namaztime.azaan

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.datastore.preferences.core.Preferences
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

/** A recording from the user's phone, kept by the app under [id]. */
data class OwnRecording(val id: String, val title: String)

/** What a reminder sounds like: one of [entries], or a file of the user's. */
data class ReminderSound(
    /** It is saved, so it must not change. */
    val name: String,
    /** Null for a file of the user's, which goes by its title. */
    @get:StringRes val label: Int?,
    /** The recording, for the azaans that come with the app. */
    @get:RawRes val recording: Int? = null,
    val credit: Credit? = null,
    val own: OwnRecording? = null
) {
    val isAzaan: Boolean get() = recording != null || own != null

    companion object {
        val AAQIB_AZEEZ = ReminderSound(
            "AAQIB_AZEEZ", R.string.sound_aaqib_azeez, R.raw.azaan_aaqib_azeez,
            Credit(
                "The Adhan - Muslim Call to Prayer", "Atcovi", "CC0 1.0",
                "https://commons.wikimedia.org/wiki/File:The_Adhan_-_Muslim_Call_to_Prayer_-_Aaqib_Azeez.mp3"
            )
        )
        val BEAUTIFUL_ADHAN = ReminderSound(
            "BEAUTIFUL_ADHAN", R.string.sound_beautiful_adhan, R.raw.azaan_beautiful_adhan,
            Credit("Beautiful adhan", "Adam-synagda", "CC0 1.0", "https://commons.wikimedia.org/wiki/File:Beautiful_adhan.ogg")
        )
        val ABDUL_BASIT = ReminderSound(
            "ABDUL_BASIT", R.string.sound_abdul_basit, R.raw.azaan_abdul_basit, Credit("Abdul-Basit", "PrayTimes.org")
        )
        val NAJEE_QAZAZ = ReminderSound(
            "NAJEE_QAZAZ", R.string.sound_najee_qazaz, R.raw.azaan_najee_qazaz, Credit("Najee Qazaz, Palestine")
        )
        val OMAR_AL_KAZABRI = ReminderSound(
            "OMAR_AL_KAZABRI", R.string.sound_omar_al_kazabri, R.raw.azaan_omar_al_kazabri, Credit("Omar Al-Kazabri, Morocco")
        )
        val PHONE = ReminderSound("PHONE", R.string.sound_phone)
        val SILENT = ReminderSound("SILENT", R.string.sound_silent)

        /** The sounds that come with the app. */
        val entries = listOf(AAQIB_AZEEZ, BEAUTIFUL_ADHAN, ABDUL_BASIT, NAJEE_QAZAZ, OMAR_AL_KAZABRI, PHONE, SILENT)

        private const val OWN = "OWN:"

        fun ofOwn(recording: OwnRecording) = ReminderSound("$OWN${recording.id}:${recording.title}", label = null, own = recording)

        /** Null for a sound that has been taken out since it was chosen, so the default is used instead. */
        fun fromName(name: String?): ReminderSound? {
            if (name == null || !name.startsWith(OWN)) return entries.firstOrNull { it.name == name }
            val id = name.removePrefix(OWN).substringBefore(':')
            // The id is a file's name too, so nothing else gets in.
            if (id.isEmpty() || !id.all { it.isLetterOrDigit() || it == '-' }) return null
            return ofOwn(OwnRecording(id, name.removePrefix("$OWN$id:")))
        }
    }
}

/** The sound of each prayer: [main], unless the prayer was given another. */
data class SoundChoices(
    val main: ReminderSound = ReminderSound.AAQIB_AZEEZ,
    val own: Map<PrayerSlot, ReminderSound> = emptyMap(),
    /** The user's own files to choose from. */
    val files: List<ReminderSound> = emptyList(),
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

    private val recordings = OwnRecordings(context.applicationContext)

    /** The user's own files. One that is gone, as after moving to another phone, is left out. */
    val files: Flow<List<ReminderSound>> = dataStore.data.map { it.files() }.distinctUntilChanged()

    val choices: Flow<SoundChoices> = dataStore.data.map { pref ->
        val files = pref.files()
        SoundChoices(
            main = soundOf(pref[MAIN], files) ?: ReminderSound.AAQIB_AZEEZ,
            own = REMINDER_SLOTS.mapNotNull { slot -> soundOf(pref[key(slot)], files)?.let { slot to it } }.toMap(),
            files = files,
            playWhenQuiet = pref[WHEN_QUIET] ?: false
        )
    }.distinctUntilChanged()

    /** Copies the file, so that it still plays when the original is moved or deleted. Null when it cannot be played. */
    suspend fun addFile(uri: Uri): ReminderSound? {
        val sound = ReminderSound.ofOwn(recordings.add(uri) ?: return null)
        dataStore.edit { it[FILES] = (it.files() + sound).joinToString("\n") { file -> file.name } }
        return sound
    }

    /** What used it goes back to the default. */
    suspend fun removeFile(sound: ReminderSound) {
        val recording = sound.own ?: return
        dataStore.edit { pref ->
            pref[FILES] = (pref.files() - sound).joinToString("\n") { it.name }
            if (pref[MAIN] == sound.name) pref.remove(MAIN)
            REMINDER_SLOTS.forEach { if (pref[key(it)] == sound.name) pref.remove(key(it)) }
        }
        recordings.remove(recording)
    }

    private fun Preferences.files(): List<ReminderSound> = this[FILES].orEmpty().split('\n')
        .mapNotNull { ReminderSound.fromName(it) }
        .filter { sound -> sound.own != null && recordings.fileOf(sound.own).exists() }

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
        val FILES = stringPreferencesKey("files")
        fun key(slot: PrayerSlot) = stringPreferencesKey("own_${slot.name}")
    }
}

/** The saved sound, or null when it is not there any more. */
internal fun soundOf(name: String?, files: List<ReminderSound>): ReminderSound? =
    ReminderSound.fromName(name)?.takeIf { it.own == null || it in files }
