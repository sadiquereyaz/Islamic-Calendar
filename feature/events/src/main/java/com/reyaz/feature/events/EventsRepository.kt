package com.reyaz.feature.events

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.os.bundleOf
import com.reyaz.core.reminders.ReminderAlarms
import com.reyaz.core.reminders.ReminderNotifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

private const val EXTRA_EVENT_ID = "event_id"
private const val CHANNEL_ID = "event_reminders"

/** Event alarms use request codes from here up, away from other reminders. */
private const val REQUEST_CODE_BASE = 1_000_000

private fun requestCode(id: Long) = REQUEST_CODE_BASE + id.toInt()

/** Saves events and keeps an alarm set for each upcoming one with a reminder. */
class EventsRepository(private val context: Context) {
    private val dao = EventsDatabase.get(context).eventDao

    fun eventsOn(date: EventDate): Flow<List<Event>> = dao.observeDay(date.year, date.month, date.day)

    /** Days that have at least one event. */
    val datesWithEvents: Flow<Set<EventDate>> =
        dao.observeDates().map { rows -> rows.map { EventDate(it.year, it.month, it.day) }.toSet() }

    suspend fun save(event: Event) {
        val id = dao.upsert(event).takeIf { it > 0 } ?: event.id
        schedule(event.copy(id = id))
    }

    suspend fun delete(event: Event) {
        dao.delete(event)
        ReminderAlarms.cancel(context, requestCode(event.id), EventReminderReceiver::class.java)
    }

    /** Sets every upcoming reminder again, as alarms do not survive a restart. */
    suspend fun rescheduleAll() {
        dao.withReminders().forEach { schedule(it) }
    }

    private fun schedule(event: Event) {
        val at = event.timeMillis()
        if (event.remind && at > System.currentTimeMillis()) {
            ReminderAlarms.schedule(
                context,
                requestCode(event.id),
                at,
                EventReminderReceiver::class.java,
                bundleOf(EXTRA_EVENT_ID to event.id)
            )
        } else {
            ReminderAlarms.cancel(context, requestCode(event.id), EventReminderReceiver::class.java)
        }
    }

    internal suspend fun byId(id: Long): Event? = dao.byId(id)
}

class EventReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_EVENT_ID, -1)
        inBackground {
            val event = EventsRepository(context.applicationContext).byId(id) ?: return@inBackground
            if (!event.remind) return@inBackground
            ReminderNotifications.show(
                context = context,
                channelId = CHANNEL_ID,
                channelName = context.getString(R.string.reminder_channel_events),
                notificationId = requestCode(event.id),
                title = event.title,
                text = context.getString(
                    R.string.event_reminder_text,
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(event.timeMillis()))
                ),
                smallIcon = R.drawable.ic_event_notification
            )
        }
    }
}

class EventRemindersRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = inBackground {
        EventsRepository(context.applicationContext).rescheduleAll()
    }
}

private fun BroadcastReceiver.inBackground(work: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            work()
        } finally {
            pending.finish()
        }
    }
}
