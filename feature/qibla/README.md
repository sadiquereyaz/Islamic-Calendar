# feature:qibla

Everything about finding the Qibla except the camera, so an app without a camera view needs no permission for one.

- `QiblaDirection.from(latitude, longitude)` gives the bearing of the Kaaba from true north. `QiblaPlace` adds the distance and the magnetic declination.
- `rememberQiblaReading(latitude, longitude)` follows the Qibla as the phone turns, and vibrates when it is faced. It is null until the first reading, and `Unavailable` without a working compass.
- `QiblaRing` and `PrayerMat` draw a reading in the colours of the app (`QiblaColors`). `instruction()`, `bearingLabel()` and `distanceLabel()` put it into words. `drawPrayerMat` and `drawKaaba` are for drawings of the app's own.
- `QiblaScreen(location, permission, onRetryLocation)` is the calendar app's whole screen. `contentPadding` leaves room for bars drawn over it.
- `QiblaFeature.modules` are the Koin modules an app needs.
- Depends on `:core:location` and `:core:sensors`.
