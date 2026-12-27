package com.reyaz.namaztime.masjid

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.REMINDER_SLOTS
import com.reyaz.feature.prayertimes.ReminderSchedule
import com.reyaz.feature.prayertimes.labelRes
import com.reyaz.namaztime.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.DateFormat
import java.util.Date

private val Context.masjidDataStore by preferencesDataStore(name = "masjids")

/** Reads "F795", the 795th minute of the day. */
internal fun decodeMinute(text: String?): Int? =
    text?.takeIf { it.startsWith("F") }?.drop(1)?.toIntOrNull()?.takeIf { it in 0 until MINUTES_A_DAY }

/** Reads "26", Monday and Friday. Null when no day is left, which stands for all of them. */
internal fun decodeDays(text: String?): Set<Int>? =
    text?.mapNotNull { it.digitToIntOrNull() }?.filter { it in EVERY_DAY }?.toSet()?.ifEmpty { null }

/** The user's masjids, the open tab, and which prayers remind before a congregation. */
class MasjidRepository(context: Context) {
    private val dataStore = context.applicationContext.masjidDataStore

    val state: Flow<MasjidState> = dataStore.data.map { pref ->
        val masjids = pref.ids().map { id ->
            Masjid(
                id = id,
                name = pref[name(id)].orEmpty(),
                times = Jamaat.entries.mapNotNull { jamaat ->
                    decodeMinute(pref[time(id, jamaat)])?.let { jamaat to it }
                }.toMap(),
                updatedAt = pref[updated(id)] ?: 0L
            )
        }
        MasjidState(
            masjids = masjids,
            selectedId = pref[SELECTED]?.takeIf { id -> masjids.any { it.id == id } },
            reminders = REMINDER_SLOTS.mapNotNull { slot ->
                val saved = pref[reminder(slot)]?.split(' ') ?: return@mapNotNull null
                val minutes = saved.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                slot to JamaatReminder(saved[0], minutes)
            }.toMap(),
            days = REMINDER_SLOTS.mapNotNull { slot -> decodeDays(pref[days(slot)])?.let { slot to it } }.toMap()
        )
    }.distinctUntilChanged()

    /** Null opens the calculated times. */
    suspend fun select(id: String?) {
        dataStore.edit { if (id == null) it.remove(SELECTED) else it[SELECTED] = id }
    }

    /** Adds the masjid or changes the one with its id. A new one is opened. */
    suspend fun save(masjid: Masjid) {
        dataStore.edit { pref ->
            if (masjid.id !in pref.ids()) {
                pref[IDS] = (pref.ids() + masjid.id).joinToString(" ")
                pref[SELECTED] = masjid.id
            }
            pref[name(masjid.id)] = masjid.name
            pref[updated(masjid.id)] = masjid.updatedAt
            Jamaat.entries.forEach { jamaat ->
                val time = masjid.times[jamaat]
                if (time == null) pref.remove(time(masjid.id, jamaat)) else pref[time(masjid.id, jamaat)] = "F$time"
            }
        }
    }

    /**
     * Times could once be set as minutes after the azaan. They become times by the clock, as of [day].
     * To be taken out before the first release: only test versions saved such times.
     */
    suspend fun fixTimesAfterAzaan(day: PrayerDay) {
        dataStore.edit { pref ->
            for (id in pref.ids()) for (jamaat in Jamaat.entries) {
                val minutes = pref[time(id, jamaat)]?.takeIf { it.startsWith("A") }?.drop(1)?.toIntOrNull() ?: continue
                val stands = Date(day.window(jamaat.slot).start.time + minutes * 60_000L)
                pref[time(id, jamaat)] = "F${roundedMinute(stands)}"
            }
        }
    }

    /** Its reminders go back to the azaan. */
    suspend fun delete(id: String) {
        dataStore.edit { pref ->
            pref[IDS] = (pref.ids() - id).joinToString(" ")
            if (pref[SELECTED] == id) pref.remove(SELECTED)
            pref.remove(name(id))
            pref.remove(updated(id))
            Jamaat.entries.forEach { pref.remove(time(id, it)) }
            REMINDER_SLOTS.forEach { if (pref[reminder(it)]?.startsWith("$id ") == true) pref.remove(reminder(it)) }
        }
    }

    /** Null reminds at the azaan. */
    suspend fun setReminder(slot: PrayerSlot, reminder: JamaatReminder?) {
        dataStore.edit { pref ->
            if (reminder == null) pref.remove(reminder(slot))
            else pref[reminder(slot)] = "${reminder.masjidId} ${reminder.minutesBefore}"
        }
    }

    /** Reminds of the prayer on these days of the week only. */
    suspend fun setReminderDays(slot: PrayerSlot, days: Set<Int>) {
        dataStore.edit { it[days(slot)] = days.sorted().joinToString("") }
    }

    private companion object {
        val IDS = stringPreferencesKey("ids")
        val SELECTED = stringPreferencesKey("selected")
        fun name(id: String) = stringPreferencesKey("name_$id")
        fun updated(id: String) = longPreferencesKey("updated_$id")
        fun time(id: String, jamaat: Jamaat) = stringPreferencesKey("time_${id}_${jamaat.name}")
        fun days(slot: PrayerSlot) = stringPreferencesKey("days_${slot.name}")
        fun reminder(slot: PrayerSlot) = stringPreferencesKey("reminder_${slot.name}")
        fun Preferences.ids(): List<String> = this[IDS].orEmpty().split(' ').filter { it.isNotEmpty() }
    }
}

/** Moves the reminders the user wants before a congregation, and leaves out the days without one. */
class MasjidSchedule(private val repository: MasjidRepository) : ReminderSchedule {
    override val changes: Flow<Any?> = repository.state

    override suspend fun timeOf(slot: PrayerSlot, day: PrayerDay): Date? {
        val state = repository.state.first()
        return if (state.remindsOn(slot, day)) state.reminderTime(slot, day) else null
    }

    override suspend fun words(context: Context, slot: PrayerSlot, time: Date): Pair<String, String>? {
        val state = repository.state.first()
        val reminder = state.reminders[slot] ?: return null
        val masjid = state.masjids.firstOrNull { it.id == reminder.masjidId } ?: return null
        val stands = Date(time.time + reminder.minutesBefore * 60_000L)
        val jamaat = masjid.jamaat(slot, stands)
        if (jamaat !in masjid.times) return null
        val prayer = context.getString(if (jamaat == Jamaat.JUMUAH) R.string.jumuah else slot.labelRes())
        val clock = DateFormat.getTimeInstance(DateFormat.SHORT).format(stands)
        return context.getString(R.string.jamaat_reminder_title, prayer, reminder.minutesBefore.toString()) to "${masjid.name} · $clock"
    }
}
