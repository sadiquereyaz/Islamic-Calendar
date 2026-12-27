package com.reyaz.namaztime.azaan

import android.content.Context
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.REMINDER_SLOTS
import com.reyaz.namaztime.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** What a reminder sounds like. The names are saved, so they must not change. */
enum class ReminderSound(
    @get:StringRes val label: Int,
    /** The recording, for the azaans. */
    @get:RawRes val recording: Int? = null
) {
    AAQIB_AZEEZ(R.string.sound_aaqib_azeez, R.raw.azaan_aaqib_azeez),
    BEAUTIFUL_ADHAN(R.string.sound_beautiful_adhan, R.raw.azaan_beautiful_adhan),
    PHONE(R.string.sound_phone),
    SILENT(R.string.sound_silent);

    val isAzaan: Boolean get() = recording != null

    companion object {
        fun fromName(name: String?): ReminderSound? = entries.firstOrNull { it.name == name }
    }
}

/** One sound for all prayers, and the prayers that have their own. */
data class SoundChoices(
    val main: ReminderSound = ReminderSound.AAQIB_AZEEZ,
    val own: Map<PrayerSlot, ReminderSound> = emptyMap()
) {
    fun of(slot: PrayerSlot): ReminderSound = own[slot] ?: main
}

private val Context.soundDataStore by preferencesDataStore(name = "reminder_sounds")

class SoundRepository(context: Context) {
    private val dataStore = context.applicationContext.soundDataStore

    val choices: Flow<SoundChoices> = dataStore.data.map { pref ->
        SoundChoices(
            main = ReminderSound.fromName(pref[MAIN]) ?: ReminderSound.AAQIB_AZEEZ,
            own = REMINDER_SLOTS.mapNotNull { slot -> ReminderSound.fromName(pref[key(slot)])?.let { slot to it } }.toMap()
        )
    }.distinctUntilChanged()

    suspend fun setMain(sound: ReminderSound) {
        dataStore.edit { it[MAIN] = sound.name }
    }

    /** Null goes back to the main sound. */
    suspend fun setOwn(slot: PrayerSlot, sound: ReminderSound?) {
        dataStore.edit { if (sound == null) it.remove(key(slot)) else it[key(slot)] = sound.name }
    }

    private companion object {
        val MAIN = stringPreferencesKey("main")
        fun key(slot: PrayerSlot) = stringPreferencesKey("own_${slot.name}")
    }
}
