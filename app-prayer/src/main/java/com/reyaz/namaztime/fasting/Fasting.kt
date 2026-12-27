package com.reyaz.namaztime.fasting

import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.namaztime.azaan.ReminderSound
import com.reyaz.namaztime.masjid.EVERY_DAY
import java.util.Calendar
import java.util.Date

/** The two ends of a fast. The names are saved, so they must not change. */
enum class FastingTime { SUHOOR, IFTAR }

/** Suhoor ends as Fajr begins, and iftar is at sunset, as Maghrib begins. */
fun FastingTime.on(day: PrayerDay): Date = when (this) {
    FastingTime.SUHOOR -> day.window(PrayerSlot.FAJR).start
    FastingTime.IFTAR -> day.window(PrayerSlot.MAGHRIB).start
}

data class FastingReminder(
    val isOn: Boolean = false,
    val days: Set<Int> = EVERY_DAY,
    /** Only for suhoor. Iftar reminds at its time. */
    val minutesBefore: Int = 30,
    val sound: ReminderSound = ReminderSound.AAQIB_AZEEZ
)

data class FastingState(
    /** Whether the times are in the list. Their reminders only ring while they are. */
    val isShown: Boolean = true,
    val reminders: Map<FastingTime, FastingReminder> = emptyMap()
) {
    fun of(time: FastingTime): FastingReminder = reminders[time] ?: FastingReminder()

    /** When to remind on [day], or null for no reminder that day. */
    fun reminderTime(time: FastingTime, day: PrayerDay): Date? {
        val reminder = of(time)
        val weekday = Calendar.getInstance().apply { this.time = day.solarNoon }.get(Calendar.DAY_OF_WEEK)
        if (!isShown || !reminder.isOn || weekday !in reminder.days) return null
        val minutes = if (time == FastingTime.SUHOOR) reminder.minutesBefore else 0
        return Date(time.on(day).time - minutes * 60_000L)
    }
}
