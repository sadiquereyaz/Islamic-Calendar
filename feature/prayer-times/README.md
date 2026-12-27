# feature:prayer-times

Offline namaz times, calculated on the device from the sun's position. No library and no internet.

- `PrayerTimesCalculator.windows(year, month, day, latitude, longitude, method, madhab)` is plain Kotlin: Fajr, Sunrise, Zawal, Dhuhr, Asr, Maghrib and Isha, each with a start and an end.
- `PrayerMethod` (Karachi, MWL, Umm al-Qura, ISNA and more) and `AsrMadhab` (Hanafi, Shafi'i) both have `AUTO`, resolved by country.
- `PrayerScreen` is the whole screen: a day to move through or pick, the current and next prayer, suhoor and iftar, each prayer's start and end with a reminder bell, and sunrise, mid day and sunset. `PrayerSettingsItems` are the madhab and method settings rows with their dialogs.
- `rememberPrayerMoment(settings, place)` follows the clock: the current and next prayer, for apps with a screen of their own.
- `PrayerReminderScheduler.keepScheduled(scope)` keeps one alarm for each prayer whose reminder is on, and the notification says when it begins.
- `PrayerTimesFeature.ringer` lets an app ring reminders in its own way, as Namaz Time does with the azaan.
- Depends on `:core:location` and `:core:reminders`. Koin apps add `PrayerTimesFeature.modules` and call `PrayerTimesFeature.start(koin, scope)`.
