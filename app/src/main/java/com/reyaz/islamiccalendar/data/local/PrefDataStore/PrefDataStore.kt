package com.reyaz.islamiccalendar.data.local.PrefDataStore

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.reyaz.islamiccalendar.utils.toFormattedDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "app_preferences")

private const val TAG = "PREF_DATA_STORE"
class PrefDataStore(private val dataStore: DataStore<Preferences>) {
    companion object {
        private val KEY_EXPIRED_TIMESTAMP = longPreferencesKey("expired_date")
        private val CURR_HIJRI_MONTH = intPreferencesKey("curr_hijri_month")
        private val CURR_HIJRI_YEAR = intPreferencesKey("curr_hijri_year")
        private val HIJRI_ADJUSTMENT = intPreferencesKey("hijri_adjustment")
        private val SWIPE_HINT_SEEN = booleanPreferencesKey("swipe_hint_seen")

        const val MIN_HIJRI_ADJUSTMENT = -2
        const val MAX_HIJRI_ADJUSTMENT = 2
    }

    val expiredTimestamp = dataStore.data.map { pref ->
        pref[KEY_EXPIRED_TIMESTAMP] ?: 0
    }

    val hijriMonth = dataStore.data.map { pref ->
        pref[CURR_HIJRI_MONTH]
    }

    val hijriYear = dataStore.data.map { pref ->
        pref[CURR_HIJRI_YEAR]
    }

    /** Days to shift Hijri dates by, from -2 to +2. 0 means no adjustment. */
    val hijriAdjustment: Flow<Int> = dataStore.data.map { pref ->
        (pref[HIJRI_ADJUSTMENT] ?: 0).coerceIn(MIN_HIJRI_ADJUSTMENT, MAX_HIJRI_ADJUSTMENT)
    }

    /**
     * Saves a new Hijri adjustment and forgets the cached current month, year and expiry,
     * because they were worked out with the old adjustment.
     */
    suspend fun setHijriAdjustment(days: Int) {
        dataStore.edit { pref ->
            pref[HIJRI_ADJUSTMENT] = days.coerceIn(MIN_HIJRI_ADJUSTMENT, MAX_HIJRI_ADJUSTMENT)
            pref[KEY_EXPIRED_TIMESTAMP] = 0L
            pref.remove(CURR_HIJRI_MONTH)
            pref.remove(CURR_HIJRI_YEAR)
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

    suspend fun setExpiryDate(timestamp: Long){
        Log.d(TAG, "setExpiryDate: ${timestamp.toFormattedDateTime()}")
        dataStore.edit { pref ->
            pref[KEY_EXPIRED_TIMESTAMP] = timestamp
        }
    }

    suspend fun setCurrHijriMonth(month: Int){
        dataStore.edit { pref ->
            pref[CURR_HIJRI_MONTH] = month
        }
    }

    suspend fun setCurrHijriYear(year: Int){
        dataStore.edit {
            pref -> pref[CURR_HIJRI_YEAR] = year
        }
    }
}