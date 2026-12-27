package com.reyaz.namaztime.ui

import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.REMINDER_SLOTS
import com.reyaz.namaztime.fasting.FastingTime
import com.reyaz.namaztime.fasting.on
import com.reyaz.namaztime.masjid.Masjid
import java.util.Date

/** A line of the list: a prayer, an end of the fast, or both when they are at the same time. */
internal data class ListRow(
    val slot: PrayerSlot?,
    val fasting: FastingTime?,
    /** Null when the masjid has no time for the prayer. */
    val time: Date?
)

/**
 * The prayers of [day] at [masjid], or as calculated when it is null, with suhoor and iftar among them by time.
 * These two always keep to the sun, so they only share a prayer's row when the prayer is at its calculated time.
 */
internal fun listRows(day: PrayerDay, masjid: Masjid?, withFasting: Boolean): List<ListRow> {
    val rows = REMINDER_SLOTS.flatMap { slot ->
        val time = if (masjid == null) day.window(slot).start else masjid.timeOf(slot, day)
        val fasting = when (slot) {
            PrayerSlot.FAJR -> FastingTime.SUHOOR
            PrayerSlot.MAGHRIB -> FastingTime.IFTAR
            else -> null
        }.takeIf { withFasting }
        when {
            fasting == null -> listOf(ListRow(slot, null, time))
            fasting.on(day) == time -> listOf(ListRow(slot, fasting, time))
            else -> listOf(ListRow(null, fasting, fasting.on(day)), ListRow(slot, null, time))
        }
    }
    // A prayer without a time keeps its calculated place.
    return rows.sortedBy { it.time ?: day.window(it.slot ?: PrayerSlot.FAJR).start }
}
