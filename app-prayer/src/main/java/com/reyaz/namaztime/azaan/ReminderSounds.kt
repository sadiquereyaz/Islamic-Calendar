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

/** Who recorded an azaan, and on which terms it may be used. The words are as given at [url]. */
data class Credit(val title: String, val author: String, val licence: String, val url: String)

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
    MADINAH(
        R.string.sound_madinah, R.raw.azaan_madinah,
        Credit("Call to prayer from the Prophet's Mosque", "ejaz215", "CC BY 3.0", "https://freesound.org/people/ejaz215/sounds/33937/")
    ),
    CAIRO(
        R.string.sound_cairo, R.raw.azaan_cairo,
        Credit("Call to prayer (Khan El Khalili rooftop)", "3bagbrew", "CC0 1.0", "https://freesound.org/people/3bagbrew/sounds/511003/")
    ),
    MARDIN(
        R.string.sound_mardin, R.raw.azaan_mardin,
        Credit("mardin_ezan_emrahddd", "emrahddd", "CC0 1.0", "https://freesound.org/people/emrahddd/sounds/168652/")
    ),
    HAMTRAMCK(
        R.string.sound_hamtramck, R.raw.azaan_hamtramck,
        Credit(
            "Islamic Call to Prayer (Dhuhr Adhan Audiophile Field Recording from Hamtramck, MI)", "RJStefanski", "CC BY 3.0",
            "https://freesound.org/people/RJStefanski/sounds/255231/"
        )
    ),
    MALDIVES_FAJR(
        R.string.sound_maldives, R.raw.azaan_maldives_fajr,
        Credit(
            "Morning call to prayer on Bodufolhudhoo, Maldives", "jrosin", "CC BY 4.0",
            "https://freesound.org/people/jrosin/sounds/861625/"
        )
    ),
    PATARA_FAJR(
        R.string.sound_patara, R.raw.azaan_patara_fajr,
        Credit("patara-ezan", "sazman", "CC BY 4.0", "https://freesound.org/people/sazman/sounds/28775/")
    ),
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
