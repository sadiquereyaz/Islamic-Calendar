package com.reyaz.feature.prayertimes

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.os.bundleOf
import com.reyaz.core.location.LocationRepository
import com.reyaz.core.reminders.ReminderAlarms
import com.reyaz.core.reminders.ReminderNotifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

/** The prayers a reminder can be set for. Sunrise and Zawal are not prayers. */
val REMINDER_SLOTS = listOf(PrayerSlot.FAJR, PrayerSlot.DHUHR, PrayerSlot.ASR, PrayerSlot.MAGHRIB, PrayerSlot.ISHA)

private const val EXTRA_SLOT = "prayer_slot"
private const val EXTRA_TIME = "prayer_time"
private const val CHANNEL_ID = "prayer_reminders"

/** Request codes 7100 to 7106, one alarm for each prayer. */
private fun requestCode(slot: PrayerSlot) = 7100 + slot.ordinal

/** The first time after [now] on the days [daysAhead], some of which may have none. */
internal suspend fun firstReminderAfter(now: Long, daysAhead: IntRange, timeOf: suspend (daysAhead: Int) -> Date?): Date? {
    for (offset in daysAhead) timeOf(offset)?.takeIf { it.time > now }?.let { return it }
    return null
}

/** Keeps one alarm set for the next start of each prayer that has its reminder on. */
class PrayerReminderScheduler(
    private val context: Context,
    private val prayers: PrayerRepository,
    private val location: LocationRepository
) {
    /** Sets the alarms again whenever the place, the settings or the chosen reminders change. */
    fun keepScheduled(scope: CoroutineScope) {
        scope.launch {
            val changes = PrayerTimesFeature.schedule?.changes ?: flowOf(null)
            combine(prayers.settings, location.savedLocation, changes) { settings, place, _ -> settings to place }
                .collect { (settings, place) -> schedule(settings, place?.latitude, place?.longitude) }
        }
    }

    suspend fun reschedule() {
        val place = location.savedLocation.first()
        schedule(prayers.settings.first(), place?.latitude, place?.longitude)
    }

    private suspend fun schedule(settings: PrayerSettingsState, latitude: Double?, longitude: Double?) {
        val now = System.currentTimeMillis()
        REMINDER_SLOTS.forEach { slot ->
            // An app's own times may fall after midnight, so yesterday's can still be ahead.
            val own = PrayerTimesFeature.schedule
            val isOn = own != null || slot in settings.reminders
            if (!isOn || latitude == null || longitude == null) {
                ReminderAlarms.cancel(context, requestCode(slot), PrayerReminderReceiver::class.java)
                return@forEach
            }
            val next = if (own == null) {
                firstReminderAfter(now, 0..1) { dayAt(it, settings, latitude, longitude).window(slot).start }
            } else {
                firstReminderAfter(now, -1..7) { own.timeOf(slot, dayAt(it, settings, latitude, longitude)) }
            }
            if (next == null) {
                ReminderAlarms.cancel(context, requestCode(slot), PrayerReminderReceiver::class.java)
                return@forEach
            }
            ReminderAlarms.schedule(
                context,
                requestCode(slot),
                next.time,
                PrayerReminderReceiver::class.java,
                bundleOf(EXTRA_SLOT to slot.name, EXTRA_TIME to next.time)
            )
        }
    }

    private fun dayAt(daysAhead: Int, settings: PrayerSettingsState, latitude: Double, longitude: Double): PrayerDay {
        val day = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, daysAhead) }
        return PrayerTimesCalculator.day(
            year = day.get(Calendar.YEAR),
            month = day.get(Calendar.MONTH) + 1,
            day = day.get(Calendar.DAY_OF_MONTH),
            latitude = latitude,
            longitude = longitude,
            method = settings.resolvedMethod,
            madhab = settings.resolvedMadhab
        )
    }
}

/** A prayer that has just begun, with the words of its reminder. */
class PrayerReminder(val slot: PrayerSlot, val notificationId: Int, val title: String, val text: String)

/** Lets an app ring reminders in its own way, set as [PrayerTimesFeature.ringer]. */
fun interface ReminderRinger {
    /** Returns false to have the reminder shown the usual way. */
    suspend fun ring(context: Context, reminder: PrayerReminder): Boolean
}

/**
 * Lets an app remind at other times than the start of a prayer, set as [PrayerTimesFeature.schedule]. It then decides
 * alone which prayers remind: [PrayerSettingsState.reminders] is not looked at.
 */
interface ReminderSchedule {
    /** Emits at once, and again whenever the times may be different. */
    val changes: Flow<Any?>

    /** When to remind of the prayer on [day], or null for no reminder that day. */
    suspend fun timeOf(slot: PrayerSlot, day: PrayerDay): Date?

    /** The title and text for a reminder set for [time], or null for the usual ones. */
    suspend fun words(context: Context, slot: PrayerSlot, time: Date): Pair<String, String>?
}

/** Shows the reminder, then sets the alarm for the same prayer tomorrow. */
class PrayerReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val slot = PrayerSlot.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_SLOT) }
        val time = intent.getLongExtra(EXTRA_TIME, System.currentTimeMillis())
        if (slot != null) {
            val name = context.getString(slot.labelRes())
            val reminder = PrayerReminder(
                slot = slot,
                notificationId = requestCode(slot),
                title = context.getString(R.string.reminder_prayer_title, name),
                text = context.getString(
                    R.string.reminder_prayer_text,
                    name,
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(time))
                )
            )
            val ringer = PrayerTimesFeature.ringer
            val own = PrayerTimesFeature.schedule
            if (ringer == null && own == null) {
                show(context, reminder)
            } else {
                rescheduleInBackground(context) {
                    val words = own?.words(context, slot, Date(time))
                    val worded = if (words == null) reminder
                    else PrayerReminder(slot, reminder.notificationId, title = words.first, text = words.second)
                    if (ringer?.ring(context, worded) != true) show(context, worded)
                }
                return
            }
        }
        rescheduleInBackground(context)
    }

    private fun show(context: Context, reminder: PrayerReminder) {
        ReminderNotifications.show(
            context = context,
            channelId = CHANNEL_ID,
            channelName = context.getString(R.string.reminder_channel_prayers),
            notificationId = reminder.notificationId,
            title = reminder.title,
            text = reminder.text,
            smallIcon = R.drawable.ic_prayer_notification
        )
    }
}

/** Alarms are lost when the phone restarts or the clock changes, so they are set again. */
class PrayerRemindersRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = rescheduleInBackground(context)
}

private fun BroadcastReceiver.rescheduleInBackground(context: Context, first: suspend () -> Unit = {}) {
    val pending = goAsync()
    val app = context.applicationContext
    CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
        try {
            first()
            val location = LocationRepository(app)
            PrayerReminderScheduler(app, PrayerRepository(app, location), location).reschedule()
        } finally {
            pending.finish()
        }
    }
}
