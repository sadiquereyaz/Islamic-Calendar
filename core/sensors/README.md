# core:sensors

The phone's sensors as cold Kotlin flows. They listen only while collected, and a phone without the sensor gets `SensorReading.Unavailable`, never zeros. Needs no dependency injection and nothing from the apps.

- `context.orientationFlow()` gives `Orientation`: azimuth from magnetic north, pitch, roll and tilt in degrees, smoothed the short way past north. It works both flat and upright. Call it on the screen's context.
- `context.magneticFieldFlow()` gives `MagneticField`: strength in microtesla and `SensorAccuracy`.
- `context.pressureFlow()` gives `Pressure` in hPa, with `altitudeMeters(seaLevelHectopascals)`.
- `rememberCompassReading()` is the plain heading of a phone held flat, for Compose. `hasCompass()` says whether there is one.
- `normalizeDegrees` and `shortestTurn` do the angle arithmetic.

Strings for compass points and calibration are translated into the same 13 languages as the apps.
