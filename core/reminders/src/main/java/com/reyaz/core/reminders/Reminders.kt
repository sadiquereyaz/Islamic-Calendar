package com.reyaz.core.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Rings a [BroadcastReceiver] at an exact time when allowed, even when the phone is idle. */
object ReminderAlarms {
    fun schedule(
        context: Context,
        requestCode: Int,
        atMillis: Long,
        receiver: Class<out BroadcastReceiver>,
        extras: Bundle = Bundle()
    ) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = pendingIntent(context, requestCode, receiver, extras)
        if (canScheduleExactAlarms(context)) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, intent)
        } else {
            // A few minutes late at worst, when the system has not allowed exact alarms.
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, intent)
        }
    }

    fun cancel(context: Context, requestCode: Int, receiver: Class<out BroadcastReceiver>) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        alarms.cancel(pendingIntent(context, requestCode, receiver, Bundle()))
    }

    private fun pendingIntent(
        context: Context,
        requestCode: Int,
        receiver: Class<out BroadcastReceiver>,
        extras: Bundle
    ): PendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, receiver).putExtras(extras),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

/** Posts reminder notifications that open the app when tapped. */
object ReminderNotifications {
    fun canPost(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    fun show(
        context: Context,
        channelId: String,
        channelName: String,
        notificationId: Int,
        title: String,
        text: String,
        @DrawableRes smallIcon: Int
    ) {
        if (!canPost(context)) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, notificationId, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(smallIcon)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        manager.notify(notificationId, notification)
    }
}

/** Whether reminders can ring at the exact minute (Android 12+ lets the user turn this off). */
fun canScheduleExactAlarms(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

private const val PREFS = "reminder_permissions"
private const val ASKED_EXACT_ALARMS = "asked_exact_alarms"

/**
 * Asks for the notification permission where Android needs it (13 and newer), then,
 * the first time only, opens the system page that allows exact alarms (12 and newer).
 * Reminders still work without exact alarms, just possibly a few minutes late.
 * The returned function calls [onResult] with whether reminders can be shown.
 */
@Composable
fun rememberNotificationPermission(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val callback = rememberUpdatedState(onResult)
    val exactAlarmsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        callback.value(true)
    }
    val finishGranted = {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !canScheduleExactAlarms(context) &&
            !prefs.getBoolean(ASKED_EXACT_ALARMS, false)
        ) {
            prefs.edit().putBoolean(ASKED_EXACT_ALARMS, true).apply()
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
            runCatching { exactAlarmsLauncher.launch(intent) }.onFailure { callback.value(true) }
        } else {
            callback.value(true)
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && ReminderNotifications.canPost(context)) finishGranted() else callback.value(false)
    }
    return {
        if (ReminderNotifications.canPost(context)) {
            finishGranted()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            callback.value(false)
        }
    }
}
