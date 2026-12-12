# core:reminders

Small helpers for reminders that ring at an exact minute.

- `ReminderAlarms.schedule(context, requestCode, atMillis, receiver, extras)` and `cancel(...)` set an exact alarm that also fires when the phone is idle.
- `ReminderNotifications.show(...)` posts a high-priority notification that opens the app.
- `rememberNotificationPermission { granted -> }` asks for the notification permission on Android 13 and newer.

Declares the notification, exact-alarm and boot permissions.
