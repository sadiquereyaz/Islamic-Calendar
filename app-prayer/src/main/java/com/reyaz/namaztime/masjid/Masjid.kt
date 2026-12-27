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

data class Masjid(
    val id: String,
    val name: String,
    /** The minute of the day each congregation stands, for those the masjid has. */
    val times: Map<Jamaat, Int>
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

/** A prayer's reminder on one tab: on which days, and how long before the time of that tab. */
data class TabReminder(val days: Set<Int>, val minutesBefore: Int = 0)

data class MasjidState(
    val masjids: List<Masjid> = emptyList(),
    /** The one whose tab is open. Null is the calculated times. */
    val selectedId: String? = null,
    /**
     * The reminders of each prayer by masjid, or by null for the calculated times. A day of the week is in only one
     * of a prayer's reminders, so that no prayer reminds twice a day.
     */
    val reminders: Map<PrayerSlot, Map<String?, TabReminder>> = emptyMap()
) {
    val selected: Masjid? get() = masjids.firstOrNull { it.id == selectedId }

    fun reminder(slot: PrayerSlot, tab: String?): TabReminder? = reminders[slot]?.get(tab)

    /** The days other tabs than [tab] already remind of the prayer on, with the tab of each. */
    fun takenDays(slot: PrayerSlot, tab: String?): Map<Int, String?> = reminders[slot].orEmpty()
        .filterKeys { it != tab }
        .flatMap { (other, reminder) -> reminder.days.map { it to other } }
        .toMap()

    /** Sets the reminder of [tab], or deletes it when it is null. The other tabs give up the days it takes. */
    fun withReminder(slot: PrayerSlot, tab: String?, reminder: TabReminder?): MasjidState {
        val others = reminders[slot].orEmpty()
            .filterKeys { it != tab }
            .mapValues { (_, other) -> other.copy(days = other.days - reminder?.days.orEmpty()) }
        val all = if (reminder == null) others else others + (tab to reminder)
        return copy(reminders = reminders + (slot to all.filterValues { it.days.isNotEmpty() }))
    }

    /** Takes the masjid out with all its reminders. */
    fun without(masjidId: String): MasjidState = copy(
        masjids = masjids.filter { it.id != masjidId },
        selectedId = selectedId.takeIf { it != masjidId },
        reminders = reminders.mapValues { (_, tabs) -> tabs - masjidId }
    )

    /** Whether the prayer reminds on [day] by the times of [tab]. */
    fun remindsOn(slot: PrayerSlot, tab: String?, day: PrayerDay): Boolean =
        weekday(day.solarNoon) in reminder(slot, tab)?.days.orEmpty()

    /** When to remind of the prayer on [day], whichever tab it is for, or null for no reminder that day. */
    fun reminderTime(slot: PrayerSlot, day: PrayerDay): Date? {
        val (tab, reminder) = reminders[slot].orEmpty().entries.firstOrNull { weekday(day.solarNoon) in it.value.days } ?: return null
        val azaan = day.window(slot).start
        if (tab == null) return azaan
        // Without a time at the masjid, the azaan is the best there is.
        val stands = masjids.firstOrNull { it.id == tab }?.timeOf(slot, day) ?: return azaan
        return Date(stands.time - reminder.minutesBefore * 60_000L)
    }

    /** The masjid and its reminder that rang at [time], or null when it was for the calculated times. */
    fun rangAt(slot: PrayerSlot, time: Date): Pair<Masjid, TabReminder>? = masjids.firstNotNullOfOrNull { masjid ->
        val reminder = reminder(slot, masjid.id) ?: return@firstNotNullOfOrNull null
        val calendar = Calendar.getInstance().apply { timeInMillis = time.time + reminder.minutesBefore * 60_000L }
        val minute = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val jamaat = masjid.jamaat(slot, calendar.time)
        // An Isha after midnight belongs to the evening before.
        if (slot == PrayerSlot.ISHA && minute < MINUTES_A_DAY / 2) calendar.add(Calendar.DAY_OF_MONTH, -1)
        if (masjid.times[jamaat] == minute && calendar.get(Calendar.DAY_OF_WEEK) in reminder.days) masjid to reminder else null
    }
}

private fun weekday(date: Date): Int = Calendar.getInstance().apply { time = date }.get(Calendar.DAY_OF_WEEK)
