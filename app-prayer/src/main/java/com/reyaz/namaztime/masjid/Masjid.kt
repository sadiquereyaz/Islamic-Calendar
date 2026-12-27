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

/** When a congregation stands: by the clock, or some minutes after the azaan, which moves with the sun. */
sealed interface JamaatTime {
    data class Fixed(val minuteOfDay: Int) : JamaatTime
    data class AfterAzaan(val minutes: Int) : JamaatTime

    /** How it is saved, such as "F795" or "A5". */
    fun encode(): String = when (this) {
        is Fixed -> "F$minuteOfDay"
        is AfterAzaan -> "A$minutes"
    }

    companion object {
        fun decode(text: String?): JamaatTime? {
            val number = text?.drop(1)?.toIntOrNull() ?: return null
            return when {
                text.startsWith("F") && number in 0 until 24 * 60 -> Fixed(number)
                text.startsWith("A") && number in 0..MAX_AFTER_AZAAN -> AfterAzaan(number)
                else -> null
            }
        }
    }
}

const val MAX_AFTER_AZAAN = 180
private const val STALE_AFTER_MILLIS = 30L * 24 * 60 * 60 * 1000

data class Masjid(
    val id: String,
    val name: String,
    /** The ones the user has filled in. */
    val times: Map<Jamaat, JamaatTime>,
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
    fun timeOf(slot: PrayerSlot, day: PrayerDay): Date? = when (val time = times[jamaat(slot, day.solarNoon)]) {
        null -> null
        is JamaatTime.AfterAzaan -> Date(day.window(slot).start.time + time.minutes * 60_000L)
        is JamaatTime.Fixed -> Calendar.getInstance().apply {
            this.time = day.solarNoon
            // In high summer Isha can stand after midnight, which is the next day by the clock.
            if (slot == PrayerSlot.ISHA && time.minuteOfDay < 12 * 60) add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, time.minuteOfDay / 60)
            set(Calendar.MINUTE, time.minuteOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
    }

    /** Whether the times are old, or one has come to stand before its azaan as the days have moved. */
    fun mayHaveChanged(now: Date, day: PrayerDay): Boolean = times.isNotEmpty() &&
        (now.time - updatedAt > STALE_AFTER_MILLIS ||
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

/** A reminder some minutes before the congregation of one masjid. */
data class JamaatReminder(val masjidId: String, val minutesBefore: Int)

data class MasjidState(
    val masjids: List<Masjid> = emptyList(),
    /** The one whose tab is open. Null is the calculated times. */
    val selectedId: String? = null,
    /** The prayers that remind before a congregation. The others remind at the azaan. */
    val reminders: Map<PrayerSlot, JamaatReminder> = emptyMap()
) {
    val selected: Masjid? get() = masjids.firstOrNull { it.id == selectedId }

    /** When to remind of a prayer: at its azaan, unless a congregation was chosen that has a time. */
    fun reminderTime(slot: PrayerSlot, day: PrayerDay): Date {
        val reminder = reminders[slot]
        val stands = masjids.firstOrNull { it.id == reminder?.masjidId }?.timeOf(slot, day)
        if (reminder == null || stands == null) return day.window(slot).start
        return Date(stands.time - reminder.minutesBefore * 60_000L)
    }
}
