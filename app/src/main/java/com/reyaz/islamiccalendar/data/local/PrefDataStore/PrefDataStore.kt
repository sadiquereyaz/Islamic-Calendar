package com.reyaz.islamiccalendar.data.local.PrefDataStore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "app_preferences")

class PrefDataStore(private val dataStore: DataStore<Preferences>) {
    companion object {
        private val HIJRI_ADJUSTMENT = intPreferencesKey("hijri_adjustment")
        private val SWIPE_HINT_SEEN = booleanPreferencesKey("swipe_hint_seen")
        private val LAST_TAB = stringPreferencesKey("last_tab")

        const val MIN_HIJRI_ADJUSTMENT = -4
        const val MAX_HIJRI_ADJUSTMENT = 4
    }

    /** Days to shift Hijri dates by, from -4 to +4. 0 means no adjustment. */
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

    /** Name of the tab to open the app on, or null when none was saved or it can't be read. */
    suspend fun lastTab(): String? = dataStore.data
        .catch { emit(emptyPreferences()) }
        .first()[LAST_TAB]

    suspend fun setLastTab(name: String) {
        dataStore.edit { pref ->
            pref[LAST_TAB] = name
        }
    }
}
