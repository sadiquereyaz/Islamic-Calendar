# feature:qibla

A Qibla finder with a plain compass mode.

- `QiblaDirection.from(latitude, longitude)` gives the bearing of the Kaaba from true north.
- `rememberCompassReading()` reads the phone's heading (rotation vector, or accelerometer and magnetometer), smoothed and corrected for screen rotation.
- `QiblaScreen(location, permission, onRetryLocation)` is the whole screen. `contentPadding` leaves room for bars drawn over it.
- Depends on `:core:location`. Koin apps add `locationModule`.
