package com.reyaz.namaztime.azaan

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.reyaz.core.reminders.ReminderNotifications
import com.reyaz.feature.prayertimes.PrayerReminder
import com.reyaz.feature.prayertimes.ReminderRinger
import com.reyaz.namaztime.MainActivity
import com.reyaz.namaztime.R
import kotlinx.coroutines.flow.first
import com.reyaz.feature.prayertimes.R as PrayerR

private const val FADE_MILLIS = 12_000L

/** Rings each prayer with the sound chosen for it, and other reminders with a given sound. */
class PrayerRinger(private val sounds: SoundRepository) : ReminderRinger {
    override suspend fun ring(context: Context, reminder: PrayerReminder): Boolean =
        ring(context, reminder.notificationId, reminder.title, reminder.text, sounds.choices.first().of(reminder.slot))

    /** Returns false when the reminder is to be shown the usual way. */
    suspend fun ring(context: Context, id: Int, title: String, text: String, sound: ReminderSound): Boolean {
        val playWhenQuiet = sounds.choices.first().playWhenQuiet
        // The usual reminder has the phone's own sound.
        if (sound == ReminderSound.PHONE || !ReminderNotifications.canPost(context)) return false
        if (sound == ReminderSound.SILENT || isHeldBack(context, playWhenQuiet)) {
            ReminderNotice.show(context, id, title, text)
            return true
        }
        // Android 12 and newer only allow this after an exact alarm. Without one, the usual reminder rings.
        return runCatching {
            ContextCompat.startForegroundService(context, AzaanService.intent(context, id, title, text, sound, asAlarm = playWhenQuiet))
        }.isSuccess
    }

    private fun isHeldBack(context: Context, playWhenQuiet: Boolean): Boolean {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val filter = context.getSystemService(NotificationManager::class.java)?.currentInterruptionFilter
        return isHeldBack(audio.ringerMode, filter ?: NotificationManager.INTERRUPTION_FILTER_UNKNOWN, playWhenQuiet)
    }
}

/** The reminder's notification without a sound of its own. It only vibrates. */
private object ReminderNotice {
    // A channel's sound cannot be changed once it exists, so this is not the usual reminders' channel.
    private const val CHANNEL_ID = "prayer_reminders_vibrate"

    fun show(context: Context, id: Int, title: String, text: String) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.notify(id, build(context, id, title, text, isPlaying = false))
    }

    fun build(context: Context, id: Int, title: String, text: String, isPlaying: Boolean): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, context.getString(R.string.azaan_channel), NotificationManager.IMPORTANCE_HIGH)
            channel.setSound(null, null)
            channel.enableVibration(true)
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
        val open = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java)
                .setAction(MainActivity.ACTION_STOP_AZAAN)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(PrayerR.drawable.ic_prayer_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE)
            // It is posted again when the azaan ends, which must not vibrate a second time.
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(open)
        if (isPlaying) {
            val stop = AzaanService.stopIntent(context)
            builder
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setDeleteIntent(stop)
                .addAction(0, context.getString(R.string.azaan_stop), stop)
        }
        return builder.build()
    }
}

/** Plays the azaan while its notification shows. It lives no longer than the recording. */
class AzaanService : Service() {
    private var player: AzaanPlayer? = null
    private var keys: AzaanKeys? = null
    private var notificationId = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val sound = ReminderSound.fromName(intent?.getStringExtra(EXTRA_SOUND))
        if (intent == null || intent.action == ACTION_STOP || sound?.isAzaan != true) {
            finish(keepNotice = false)
            return START_NOT_STICKY
        }
        // Two prayers never begin together, but a changed clock could ring a second one.
        player?.stop()
        if (notificationId != 0) ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)

        val id = intent.getIntExtra(EXTRA_ID, 1)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
        notificationId = id
        ServiceCompat.startForeground(
            this,
            id,
            ReminderNotice.build(this, id, title, text, isPlaying = true),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        )
        val usage =
            if (intent.getBooleanExtra(EXTRA_AS_ALARM, false)) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION
        // The reminder stays to be read, without its Stop button.
        val end = {
            finish(keepNotice = true)
            ReminderNotice.show(this, id, title, text)
        }
        val azaan = AzaanPlayer(this, usage, FADE_MILLIS, onEnd = end)
        player = azaan
        keys?.stop()
        // Posting the reminder again would light the screen that the power key has just turned off.
        keys = AzaanKeys(this, onPressed = { finish(keepNotice = false) })
        // A file of the user's can have been damaged since it was added.
        if (azaan.start(sound) || (sound.own != null && azaan.start(ReminderSound.AAQIB_AZEEZ))) keys?.start() else end()
        return START_NOT_STICKY
    }

    private fun finish(keepNotice: Boolean) {
        player?.stop()
        player = null
        keys?.stop()
        keys = null
        ServiceCompat.stopForeground(
            this,
            if (keepNotice) ServiceCompat.STOP_FOREGROUND_DETACH else ServiceCompat.STOP_FOREGROUND_REMOVE
        )
        stopSelf()
    }

    override fun onDestroy() {
        player?.stop()
        keys?.stop()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_STOP = "com.reyaz.namaztime.STOP_AZAAN"
        private const val EXTRA_SOUND = "sound"
        private const val EXTRA_AS_ALARM = "as_alarm"
        private const val EXTRA_ID = "id"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_TEXT = "text"

        fun intent(context: Context, id: Int, title: String, text: String, sound: ReminderSound, asAlarm: Boolean): Intent =
            Intent(context, AzaanService::class.java)
                .putExtra(EXTRA_SOUND, sound.name)
                .putExtra(EXTRA_AS_ALARM, asAlarm)
                .putExtra(EXTRA_ID, id)
                .putExtra(EXTRA_TITLE, title)
                .putExtra(EXTRA_TEXT, text)

        fun stopIntent(context: Context): PendingIntent = PendingIntent.getService(
            context,
            0,
            Intent(context, AzaanService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        fun stop(context: Context) {
            context.stopService(Intent(context, AzaanService::class.java))
        }
    }
}
