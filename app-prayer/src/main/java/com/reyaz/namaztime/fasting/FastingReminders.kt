package com.reyaz.namaztime.fasting

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.os.bundleOf
import com.reyaz.core.location.LocationRepository
import com.reyaz.core.location.SavedLocation
import com.reyaz.core.reminders.ReminderAlarms
import com.reyaz.core.reminders.ReminderNotifications
import com.reyaz.feature.prayertimes.PrayerDate
import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerRepository
import com.reyaz.feature.prayertimes.PrayerSettingsState
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.PrayerTimesCalculator
import com.reyaz.feature.prayertimes.day
import com.reyaz.feature.prayertimes.labelRes
import com.reyaz.namaztime.R
import com.reyaz.namaztime.azaan.PrayerRinger
import com.reyaz.namaztime.azaan.ReminderSound
import com.reyaz.namaztime.azaan.SoundRepository
import com.reyaz.namaztime.masjid.MasjidRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import java.text.DateFormat
import java.util.Date
import com.reyaz.feature.prayertimes.R as PrayerR

private const val EXTRA_FASTING = "fasting_time"
private const val EXTRA_AT = "at"
private const val CHANNEL_ID = "fasting_reminders"

/** Request codes and notification ids 7200 and 7201, away from the prayers' 7100s. */
private fun requestCode(time: FastingTime) = 7200 + time.ordinal

/** Far enough to find the next Ramadan from any day. A Hijri year is at most 355 days. */
private const val DAYS_TO_SEARCH = 385

/** Keeps one alarm set for the next suhoor and one for the next iftar, on the days their times show. */
class FastingReminderScheduler(
    private val context: Context,
    private val fasting: FastingRepository,
    private val prayers: PrayerRepository,
    private val location: LocationRepository
) {
    fun keepScheduled(scope: CoroutineScope) {
        scope.launch {
            combine(fasting.state, prayers.settings, location.savedLocation, ::Triple)
                .collect { (state, settings, place) -> schedule(state, settings, place) }
        }
    }

    suspend fun reschedule() = schedule(fasting.state.first(), prayers.settings.first(), location.savedLocation.first())

    private fun schedule(state: FastingState, settings: PrayerSettingsState, place: SavedLocation?) {
        val now = System.currentTimeMillis()
        for (time in FastingTime.entries) {
            val next = if (place == null || !state.of(time).isOn) null else nextReminder(state, time, PrayerDate.today(), now, ::isRamadan) {
                PrayerTimesCalculator.day(it, place.latitude, place.longitude, settings)
            }
            if (next == null) {
                ReminderAlarms.cancel(context, requestCode(time), FastingReminderReceiver::class.java)
            } else {
                ReminderAlarms.schedule(
                    context,
                    requestCode(time),
                    next.time,
                    FastingReminderReceiver::class.java,
                    bundleOf(EXTRA_FASTING to time.name, EXTRA_AT to next.time)
                )
            }
        }
    }
}

/** The first reminder after [now], from yesterday on, as a far northern suhoor can end after midnight. */
internal fun nextReminder(
    state: FastingState,
    time: FastingTime,
    today: PrayerDate,
    now: Long,
    isRamadan: (PrayerDate) -> Boolean,
    dayOf: (PrayerDate) -> PrayerDay
): Date? = (-1..DAYS_TO_SEARCH).asSequence()
    .map { today.plusDays(it) }
    .filter { state.everyDay || isRamadan(it) }
    .mapNotNull { state.reminderTime(time, dayOf(it)) }
    .firstOrNull { it.time > now }

/** Rings the reminder, then sets the next one. */
class FastingReminderReceiver : BroadcastReceiver(), KoinComponent {
    override fun onReceive(context: Context, intent: Intent) {
        val time = FastingTime.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_FASTING) }
        val at = Date(intent.getLongExtra(EXTRA_AT, System.currentTimeMillis()))
        inBackground {
            if (time != null) ring(context, time, at)
            get<FastingReminderScheduler>().reschedule()
        }
    }

    private suspend fun ring(context: Context, time: FastingTime, at: Date) {
        val reminder = get<FastingRepository>().state.first().of(time)
        val stands = if (time == FastingTime.SUHOOR) Date(at.time + reminder.minutesBefore * 60_000L) else at
        val clock = DateFormat.getTimeInstance(DateFormat.SHORT).format(stands)
        val title = if (time == FastingTime.SUHOOR) context.getString(R.string.suhoor_reminder_title, reminder.minutesBefore.toString())
        else context.getString(PrayerR.string.reminder_prayer_title, context.getString(PrayerR.string.iftar))
        val prayer = context.getString((if (time == FastingTime.SUHOOR) PrayerSlot.FAJR else PrayerSlot.MAGHRIB).labelRes())
        val text = "$prayer · $clock"
        // Maghrib's azaan rings at the same moment, and one azaan is enough.
        val sound = if (time == FastingTime.IFTAR && reminder.sound.isAzaan && maghribAzaanRingsAt(at)) ReminderSound.SILENT else reminder.sound
        if (get<PrayerRinger>().ring(context, requestCode(time), title, text, sound)) return
        ReminderNotifications.show(
            context = context,
            channelId = CHANNEL_ID,
            channelName = context.getString(R.string.fasting_times),
            notificationId = requestCode(time),
            title = title,
            text = text,
            smallIcon = PrayerR.drawable.ic_prayer_notification
        )
    }

    private suspend fun maghribAzaanRingsAt(at: Date): Boolean {
        val settings = get<PrayerRepository>().settings.first()
        val place = get<LocationRepository>().savedLocation.first() ?: return false
        val today = PrayerTimesCalculator.day(PrayerDate.today(), place.latitude, place.longitude, settings)
        val masjids = get<MasjidRepository>().state.first()
        return PrayerSlot.MAGHRIB in settings.reminders &&
            masjids.remindsOn(PrayerSlot.MAGHRIB, today) &&
            masjids.reminderTime(PrayerSlot.MAGHRIB, today) == at &&
            get<SoundRepository>().choices.first().of(PrayerSlot.MAGHRIB).isAzaan
    }
}

/** Alarms are lost when the phone restarts or the clock changes, so they are set again. */
class FastingRestoreReceiver : BroadcastReceiver(), KoinComponent {
    override fun onReceive(context: Context, intent: Intent) = inBackground { get<FastingReminderScheduler>().reschedule() }
}

private fun BroadcastReceiver.inBackground(work: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
        try {
            work()
        } finally {
            pending.finish()
        }
    }
}
