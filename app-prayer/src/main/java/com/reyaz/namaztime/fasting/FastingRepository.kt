package com.reyaz.namaztime.fasting

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.reyaz.namaztime.azaan.SoundRepository
import com.reyaz.namaztime.azaan.soundOf
import com.reyaz.namaztime.masjid.EVERY_DAY
import com.reyaz.namaztime.masjid.decodeDays
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

private val Context.fastingDataStore by preferencesDataStore(name = "fasting")

/** Whether suhoor and iftar are in the list, and their reminders. */
class FastingRepository(context: Context, sounds: SoundRepository) {
    private val dataStore = context.applicationContext.fastingDataStore

    val state: Flow<FastingState> = combine(dataStore.data, sounds.files) { pref, files ->
        val usual = FastingReminder()
        val usualState = FastingState()
        FastingState(
            isShown = pref[SHOWN] ?: usualState.isShown,
            reminders = FastingTime.entries.associateWith { time ->
                FastingReminder(
                    isOn = pref[on(time)] ?: usual.isOn,
                    days = decodeDays(pref[days(time)]) ?: EVERY_DAY,
                    minutesBefore = pref[minutes(time)] ?: usual.minutesBefore,
                    sound = soundOf(pref[sound(time)], files) ?: usual.sound
                )
            }
        )
    }.distinctUntilChanged()

    /** Taking them out of the list deletes their reminders. */
    suspend fun setShown(show: Boolean) {
        dataStore.edit { pref ->
            if (!show) pref.clear()
            pref[SHOWN] = show
        }
    }

    suspend fun setReminder(time: FastingTime, reminder: FastingReminder) {
        dataStore.edit { pref ->
            pref[on(time)] = reminder.isOn
            pref[days(time)] = reminder.days.sorted().joinToString("")
            pref[minutes(time)] = reminder.minutesBefore
            pref[sound(time)] = reminder.sound.name
        }
    }

    private companion object {
        val SHOWN = booleanPreferencesKey("shown")
        fun on(time: FastingTime) = booleanPreferencesKey("on_${time.name}")
        fun days(time: FastingTime) = stringPreferencesKey("days_${time.name}")
        fun minutes(time: FastingTime) = intPreferencesKey("minutes_${time.name}")
        fun sound(time: FastingTime) = stringPreferencesKey("sound_${time.name}")
    }
}
