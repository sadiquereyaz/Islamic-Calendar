package com.reyaz.islamiccalendar.data.local.PrefDataStore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "app_preferences")

class PrefDataStore(private val dataStore: DataStore<Preferences>) {
    companion object {
        private val HIJRI_ADJUSTMENT = intPreferencesKey("hijri_adjustment")
        private val SWIPE_HINT_SEEN = booleanPreferencesKey("swipe_hint_seen")
        private val PRAYER_METHOD = stringPreferencesKey("prayer_method")
        private val ASR_MADHAB = stringPreferencesKey("asr_madhab")
        private val LOCATION_LATITUDE = doublePreferencesKey("location_latitude")
        private val LOCATION_LONGITUDE = doublePreferencesKey("location_longitude")
        private val LOCATION_TIME = longPreferencesKey("location_time")
        private val LOCATION_PERMISSION_DENIED = booleanPreferencesKey("location_permission_denied")

        const val MIN_HIJRI_ADJUSTMENT = -2
        const val MAX_HIJRI_ADJUSTMENT = 2
    }

    /** Days to shift Hijri dates by, from -2 to +2. 0 means no adjustment. */
    val hijriAdjustment: Flow<Int> = dataStore.data.map { pref ->
        (pref[HIJRI_ADJUSTMENT] ?: 0).coerceIn(MIN_HIJRI_ADJUSTMENT, MAX_HIJRI_ADJUSTMENT)
    }

    suspend fun setHijriAdjustment(days: Int) {
        dataStore.edit { pref ->
            pref[HIJRI_ADJUSTMENT] = days.coerceIn(MIN_HIJRI_ADJUSTMENT, MAX_HIJRI_ADJUSTMENT)
        }
    }

    /** True once the user has dismissed the "swipe to change months" hint. */
    val swipeHintSeen: Flow<Boolean> = dataStore.data.map { pref ->
        pref[SWIPE_HINT_SEEN] ?: false
    }

    suspend fun setSwipeHintSeen() {
        dataStore.edit { pref ->
            pref[SWIPE_HINT_SEEN] = true
        }
    }

    /** Name of the chosen prayer time calculation method, or null for automatic. */
    val prayerMethod: Flow<String?> = dataStore.data.map { it[PRAYER_METHOD] }

    suspend fun setPrayerMethod(name: String) {
        dataStore.edit { it[PRAYER_METHOD] = name }
    }

    /** Name of the chosen madhab for Asr, or null for automatic. */
    val asrMadhab: Flow<String?> = dataStore.data.map { it[ASR_MADHAB] }

    suspend fun setAsrMadhab(name: String) {
        dataStore.edit { it[ASR_MADHAB] = name }
    }

    /** The last location found, kept so prayer times show at once and without a fix. */
    val savedLocation: Flow<SavedLocation?> = dataStore.data.map { pref ->
        val latitude = pref[LOCATION_LATITUDE] ?: return@map null
        val longitude = pref[LOCATION_LONGITUDE] ?: return@map null
        SavedLocation(latitude, longitude, pref[LOCATION_TIME] ?: 0L)
    }

    suspend fun setSavedLocation(location: SavedLocation) {
        dataStore.edit { pref ->
            pref[LOCATION_LATITUDE] = location.latitude
            pref[LOCATION_LONGITUDE] = location.longitude
            pref[LOCATION_TIME] = location.timeMillis
        }
    }

    /** True when the user denied location for good, so only the system settings can allow it. */
    val locationPermissionDenied: Flow<Boolean> = dataStore.data.map { it[LOCATION_PERMISSION_DENIED] ?: false }

    suspend fun setLocationPermissionDenied(denied: Boolean) {
        dataStore.edit { it[LOCATION_PERMISSION_DENIED] = denied }
    }
}

data class SavedLocation(val latitude: Double, val longitude: Double, val timeMillis: Long)
