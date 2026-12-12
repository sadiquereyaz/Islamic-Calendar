# feature:prayer-times

Offline namaz times, calculated on the device from the sun's position. No library and no internet.

- `PrayerTimesCalculator.windows(year, month, day, latitude, longitude, method, madhab)` is plain Kotlin: Fajr, Sunrise, Zawal, Dhuhr, Asr, Maghrib and Isha, each with a start and an end.
- `PrayerMethod` (Karachi, MWL, Umm al-Qura, ISNA and more) and `AsrMadhab` (Hanafi, Shafi'i) both have `AUTO`, resolved by country.
- `PrayerTimesSection` is a card for a chosen date. `PrayerSettingsItems` are the madhab and method settings rows with their dialogs.
- Depends on `:core:location`. Koin apps add `locationModule` and `prayerTimesModule`.
