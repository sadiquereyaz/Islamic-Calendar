package com.reyaz.namaztime.ui

import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.REMINDER_SLOTS
import com.reyaz.namaztime.fasting.FastingTime
import com.reyaz.namaztime.fasting.on
import com.reyaz.namaztime.masjid.Masjid
import java.util.Date

/** A line of the list. */
internal sealed interface ListRow {
    /** [time] is null when the masjid has none for the prayer. */
    data class Prayer(val slot: PrayerSlot, val time: Date?) : ListRow

    data class Fast(val end: FastingTime, val time: Date) : ListRow
}

/**
 * The prayers of [day] at [masjid], or as calculated when it is null, with suhoor and iftar among them by time.
 * These two keep to the sun on every tab. At the same time as a prayer, they come before it.
 */
internal fun listRows(day: PrayerDay, masjid: Masjid?, withFasting: Boolean): List<ListRow> {
    val fasts = if (withFasting) FastingTime.entries.map { ListRow.Fast(it, it.on(day)) } else emptyList()
    val prayers = REMINDER_SLOTS.map { ListRow.Prayer(it, if (masjid == null) day.window(it).start else masjid.timeOf(it, day)) }
    return (fasts + prayers).sortedBy {
        when (it) {
            is ListRow.Fast -> it.time
            // A prayer without a time keeps its calculated place.
            is ListRow.Prayer -> it.time ?: day.window(it.slot).start
        }
    }
}
