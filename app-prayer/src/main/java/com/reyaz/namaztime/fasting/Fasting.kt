package com.reyaz.namaztime.fasting

import android.icu.util.ULocale
import com.reyaz.feature.prayertimes.PrayerDate
import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.namaztime.azaan.ReminderSound
import com.reyaz.namaztime.masjid.EVERY_DAY
import java.util.Calendar
import java.util.Date
import android.icu.util.Calendar as IcuCalendar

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
    val sound: ReminderSound = ReminderSound.PHONE
)

data class FastingState(
    /** Whether the times show on every day, not only in Ramadan. */
    val everyDay: Boolean = false,
    val reminders: Map<FastingTime, FastingReminder> = emptyMap()
) {
    fun of(time: FastingTime): FastingReminder = reminders[time] ?: FastingReminder()

    /** When to remind on [day], which must be one the times show on. Null for no reminder that day. */
    fun reminderTime(time: FastingTime, day: PrayerDay): Date? {
        val reminder = of(time)
        val weekday = Calendar.getInstance().apply { this.time = day.solarNoon }.get(Calendar.DAY_OF_WEEK)
        if (!reminder.isOn || weekday !in reminder.days) return null
        val minutes = if (time == FastingTime.SUHOOR) reminder.minutesBefore else 0
        return Date(time.on(day).time - minutes * 60_000L)
    }
}

/** Whether [date] is in Ramadan by the Umm al-Qura calendar. Where the moon is sighted, it may differ by a day. */
fun isRamadan(date: PrayerDate): Boolean {
    val calendar = IcuCalendar.getInstance(ULocale("en@calendar=islamic-umalqura"))
    calendar.time = date.toDate()
    return calendar.get(IcuCalendar.MONTH) == RAMADAN
}

/** The ninth month, counted from zero. */
private const val RAMADAN = 8
