package com.reyaz.feature.prayertimes

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.reyaz.core.location.LocationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** The user's prayer time choices. AUTO is resolved for [countryCode]. */
data class PrayerSettingsState(
    val method: PrayerMethod,
    val madhab: AsrMadhab,
    val countryCode: String,
    /** Prayers that ring a reminder when they begin. */
    val reminders: Set<PrayerSlot> = emptySet()
) {
    val resolvedMethod: PrayerMethod get() = method.resolve(countryCode)
    val resolvedMadhab: AsrMadhab get() = madhab.resolve(countryCode)
}

private val Context.prayerDataStore by preferencesDataStore(name = "prayer_preferences")

class PrayerRepository(context: Context, private val location: LocationRepository) {
    private val dataStore = context.applicationContext.prayerDataStore

    val settings: Flow<PrayerSettingsState> = dataStore.data.map { pref ->
        PrayerSettingsState(
            method = PrayerMethod.fromName(pref[METHOD]),
            madhab = AsrMadhab.fromName(pref[MADHAB]),
            countryCode = location.countryCode(),
            reminders = pref[REMINDERS].orEmpty()
                .mapNotNull { name -> PrayerSlot.entries.firstOrNull { it.name == name } }
                .toSet()
        )
    }.distinctUntilChanged()

    suspend fun setMethod(method: PrayerMethod) {
        dataStore.edit { it[METHOD] = method.name }
    }

    suspend fun setMadhab(madhab: AsrMadhab) {
        dataStore.edit { it[MADHAB] = madhab.name }
    }

    suspend fun setReminder(slot: PrayerSlot, enabled: Boolean) {
        dataStore.edit { pref ->
            val current = pref[REMINDERS].orEmpty()
            pref[REMINDERS] = if (enabled) current + slot.name else current - slot.name
        }
    }

    private companion object {
        val REMINDERS = stringSetPreferencesKey("reminders")
        val METHOD = stringPreferencesKey("method")
        val MADHAB = stringPreferencesKey("asr_madhab")
    }
}
