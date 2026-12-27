package com.reyaz.namaztime.masjid

import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.REMINDER_SLOTS
import java.util.Calendar
import java.util.Date

/** The congregations a masjid has times for. On Fridays, Jumu'ah takes the place of Dhuhr. */
enum class Jamaat(val slot: PrayerSlot) {
    FAJR(PrayerSlot.FAJR),
    DHUHR(PrayerSlot.DHUHR),
    JUMUAH(PrayerSlot.DHUHR),
    ASR(PrayerSlot.ASR),
    MAGHRIB(PrayerSlot.MAGHRIB),
    ISHA(PrayerSlot.ISHA)
}

/** The minute of the day of [time], moved up to the next full five, so it never comes before [time]. */
fun roundedMinute(time: Date): Int {
    val calendar = Calendar.getInstance().apply { this.time = time }
    val minute = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    return (minute + 4) / 5 * 5 % MINUTES_A_DAY
}

/** Times to start a new masjid from: the calculated ones of [day]. */
fun suggestedTimes(day: PrayerDay): Map<Jamaat, Int> = Jamaat.entries.associateWith { roundedMinute(day.window(it.slot).start) }

internal const val MINUTES_A_DAY = 24 * 60
private const val DAY_MILLIS = 24L * 60 * 60 * 1000
private const val STALE_AFTER_MILLIS = 30 * DAY_MILLIS

/** How long the user's word that the times are right holds, even with one before its azaan. */
private const val TRUSTED_FOR_MILLIS = 7 * DAY_MILLIS

data class Masjid(
    val id: String,
    val name: String,
    /** The minute of the day each congregation stands, for those the masjid has. */
    val times: Map<Jamaat, Int>,
    /** When the user last changed the times or said they are still right. */
    val updatedAt: Long
) {
    /** Which congregation the prayer has on [day]. */
    fun jamaat(slot: PrayerSlot, day: Date): Jamaat {
        val isFriday = Calendar.getInstance().apply { time = day }.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
        if (slot == PrayerSlot.DHUHR && isFriday && Jamaat.JUMUAH in times) return Jamaat.JUMUAH
        return Jamaat.entries.first { it.slot == slot }
    }

    /** When the congregation stands on [day], or null when the user has not said. */
    fun timeOf(slot: PrayerSlot, day: PrayerDay): Date? {
        val minute = times[jamaat(slot, day.solarNoon)] ?: return null
        return Calendar.getInstance().apply {
            time = day.solarNoon
            // In high summer Isha can stand after midnight, which is the next day by the clock.
            if (slot == PrayerSlot.ISHA && minute < MINUTES_A_DAY / 2) add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, minute / 60)
            set(Calendar.MINUTE, minute % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
    }

    /** Whether the times are old, or one has come to stand before its azaan as the days have moved. */
    fun mayHaveChanged(now: Date, day: PrayerDay): Boolean = times.isNotEmpty() &&
        (now.time - updatedAt > STALE_AFTER_MILLIS || now.time - updatedAt > TRUSTED_FOR_MILLIS &&
            REMINDER_SLOTS.any { slot -> timeOf(slot, day)?.before(day.window(slot).start) == true })
}

/** The prayer to get ready for. */
data class NextJamaat(
    val slot: PrayerSlot,
    val jamaat: Jamaat,
    /** When the congregation stands, or the azaan when that is not known. */
    val time: Date,
    val azaan: Date
)

/** The first prayer of [days] still to come. The days are in order, and begin with yesterday. */
fun Masjid.next(days: List<PrayerDay>, now: Date): NextJamaat? = days
    .flatMap { day ->
        REMINDER_SLOTS.map { slot ->
            val azaan = day.window(slot).start
            NextJamaat(slot, jamaat(slot, day.solarNoon), timeOf(slot, day) ?: azaan, azaan)
        }
    }
    .filter { it.time.after(now) }
    .minByOrNull { it.time }

/** The days of the week, as [Calendar] counts them. */
val EVERY_DAY: Set<Int> = (Calendar.SUNDAY..Calendar.SATURDAY).toSet()

/** A reminder some minutes before the congregation of one masjid. */
data class JamaatReminder(val masjidId: String, val minutesBefore: Int)

data class MasjidState(
    val masjids: List<Masjid> = emptyList(),
    /** The one whose tab is open. Null is the calculated times. */
    val selectedId: String? = null,
    /** The prayers that remind before a congregation. The others remind at the azaan. */
    val reminders: Map<PrayerSlot, JamaatReminder> = emptyMap(),
    /** The days of the week to remind on, for the prayers that do not remind on all of them. */
    val days: Map<PrayerSlot, Set<Int>> = emptyMap()
) {
    val selected: Masjid? get() = masjids.firstOrNull { it.id == selectedId }

    fun daysOf(slot: PrayerSlot): Set<Int> = days[slot] ?: EVERY_DAY

    fun remindsOn(slot: PrayerSlot, day: PrayerDay): Boolean =
        Calendar.getInstance().apply { time = day.solarNoon }.get(Calendar.DAY_OF_WEEK) in daysOf(slot)

    /** When to remind of a prayer: at its azaan, unless a congregation was chosen that has a time. */
    fun reminderTime(slot: PrayerSlot, day: PrayerDay): Date {
        val reminder = reminders[slot]
        val stands = masjids.firstOrNull { it.id == reminder?.masjidId }?.timeOf(slot, day)
        if (reminder == null || stands == null) return day.window(slot).start
        return Date(stands.time - reminder.minutesBefore * 60_000L)
    }
}
