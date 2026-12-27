package com.reyaz.namaztime.masjid

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.R as PrayerR
import com.reyaz.feature.prayertimes.REMINDER_SLOTS
import com.reyaz.feature.prayertimes.ReminderSchedule
import com.reyaz.feature.prayertimes.labelRes
import com.reyaz.namaztime.R
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.masjidDataStore by preferencesDataStore(name = "masjids")

/** Reads "F795", the 795th minute of the day. */
internal fun decodeMinute(text: String?): Int? =
    text?.takeIf { it.startsWith("F") }?.drop(1)?.toIntOrNull()?.takeIf { it in 0 until MINUTES_A_DAY }

/** Reads "26", Monday and Friday. Null when no day is left, which stands for all of them. */
internal fun decodeDays(text: String?): Set<Int>? =
    text?.mapNotNull { it.digitToIntOrNull() }?.filter { it in EVERY_DAY }?.toSet()?.ifEmpty { null }

/** Stands for the tab of the calculated times. A masjid's id is a UUID, so it cannot be this. */
private const val CALCULATED = "-"

/** Writes "- 23456 0;id 17 15": the tab, its days, and the minutes before. */
internal fun encodeReminders(tabs: Map<String?, TabReminder>): String = tabs.entries.joinToString(";") { (tab, reminder) ->
    "${tab ?: CALCULATED} ${reminder.days.sorted().joinToString("")} ${reminder.minutesBefore}"
}

internal fun decodeReminders(text: String?): Map<String?, TabReminder> = text.orEmpty().split(';').mapNotNull { entry ->
    val parts = entry.split(' ')
    val days = decodeDays(parts.getOrNull(1)) ?: return@mapNotNull null
    val minutes = parts.getOrNull(2)?.toIntOrNull() ?: return@mapNotNull null
    parts[0].takeIf { it != CALCULATED } to TabReminder(days, minutes)
}.toMap()

/** The user's masjids, the open tab, and the reminders of every tab. */
class MasjidRepository(context: Context) {
    private val dataStore = context.applicationContext.masjidDataStore

    val state: Flow<MasjidState> = dataStore.data.map { it.toState() }.distinctUntilChanged()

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
            Jamaat.entries.forEach { jamaat ->
                val time = masjid.times[jamaat]
                if (time == null) pref.remove(time(masjid.id, jamaat)) else pref[time(masjid.id, jamaat)] = "F$time"
            }
        }
    }

    /** Deletes the masjid with its times and reminders. */
    suspend fun delete(id: String) {
        dataStore.edit { pref ->
            pref.saveReminders(pref.toState().without(id))
            pref[IDS] = (pref.ids() - id).joinToString(" ")
            if (pref[SELECTED] == id) pref.remove(SELECTED)
            pref.remove(name(id))
            Jamaat.entries.forEach { pref.remove(time(id, it)) }
        }
    }

    /** Null deletes the reminder of [tab]. Days that other tabs have are moved to this one. */
    suspend fun setReminder(slot: PrayerSlot, tab: String?, reminder: TabReminder?) {
        dataStore.edit { pref -> pref.saveReminders(pref.toState().withReminder(slot, tab, reminder)) }
    }

    /**
     * Each prayer once had a single reminder, kept for the prayers in [on]. It goes to the tab it was set for.
     * To be taken out before the first release: only test versions saved such reminders.
     */
    suspend fun moveOldReminders(on: Set<PrayerSlot>) {
        dataStore.edit { pref ->
            var state = pref.toState()
            for (slot in REMINDER_SLOTS) {
                val old = stringPreferencesKey("reminder_${slot.name}")
                val oldDays = stringPreferencesKey("days_${slot.name}")
                val saved = pref[old]?.split(' ')
                val tab = saved?.firstOrNull()?.takeIf { id -> state.masjids.any { it.id == id } }
                val minutes = if (tab == null) 0 else saved?.getOrNull(1)?.toIntOrNull() ?: 0
                if (slot in on) state = state.withReminder(slot, tab, TabReminder(decodeDays(pref[oldDays]) ?: EVERY_DAY, minutes))
                pref.remove(old)
                pref.remove(oldDays)
            }
            pref.saveReminders(state)
        }
    }

    private companion object {
        val IDS = stringPreferencesKey("ids")
        val SELECTED = stringPreferencesKey("selected")
        fun name(id: String) = stringPreferencesKey("name_$id")
        fun time(id: String, jamaat: Jamaat) = stringPreferencesKey("time_${id}_${jamaat.name}")
        fun reminders(slot: PrayerSlot) = stringPreferencesKey("reminders_${slot.name}")
        fun Preferences.ids(): List<String> = this[IDS].orEmpty().split(' ').filter { it.isNotEmpty() }

        fun Preferences.toState(): MasjidState {
            val masjids = ids().map { id ->
                Masjid(
                    id = id,
                    name = this[name(id)].orEmpty(),
                    times = Jamaat.entries.mapNotNull { jamaat ->
                        decodeMinute(this[time(id, jamaat)])?.let { jamaat to it }
                    }.toMap()
                )
            }
            return MasjidState(
                masjids = masjids,
                selectedId = this[SELECTED]?.takeIf { id -> masjids.any { it.id == id } },
                reminders = REMINDER_SLOTS.associateWith { decodeReminders(this[reminders(it)]) }
            )
        }

        fun MutablePreferences.saveReminders(state: MasjidState) {
            for (slot in REMINDER_SLOTS) this[reminders(slot)] = encodeReminders(state.reminders[slot].orEmpty())
        }
    }
}

/** Reminds by the times of whichever tab has the reminder of that day. */
class MasjidSchedule(private val repository: MasjidRepository) : ReminderSchedule {
    override val changes: Flow<Any?> = repository.state

    override suspend fun timeOf(slot: PrayerSlot, day: PrayerDay): Date? = repository.state.first().reminderTime(slot, day)

    override suspend fun words(context: Context, slot: PrayerSlot, time: Date): Pair<String, String>? {
        val (masjid, reminder) = repository.state.first().rangAt(slot, time) ?: return null
        val stands = Date(time.time + reminder.minutesBefore * 60_000L)
        val prayer = context.getString(if (masjid.jamaat(slot, stands) == Jamaat.JUMUAH) R.string.jumuah else slot.labelRes())
        val clock = DateFormat.getTimeInstance(DateFormat.SHORT).format(stands)
        val title = if (reminder.minutesBefore == 0) context.getString(PrayerR.string.reminder_prayer_title, prayer)
        else context.getString(R.string.jamaat_reminder_title, prayer, reminder.minutesBefore.toString())
        return title to "${masjid.name} · $clock"
    }
}
