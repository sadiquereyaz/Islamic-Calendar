package com.reyaz.islamiccalendar.data.local.PrefDataStore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "app_preferences")

class PrefDataStore(private val dataStore: DataStore<Preferences>) {
    companion object {
        private val HIJRI_ADJUSTMENT = intPreferencesKey("hijri_adjustment")
        private val SWIPE_HINT_SEEN = booleanPreferencesKey("swipe_hint_seen")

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
}
