package com.reyaz.feature.prayertimes

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.ConfigurationCompat
import com.reyaz.core.location.SavedLocation
import kotlinx.coroutines.delay
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val CLOCK_TICK_MILLIS = 20_000L

/** Where the day stands now. */
class PrayerMoment(
    val now: Date,
    /** Null between sunrise and Zawal, when no window is running. */
    val current: PrayerWindow?,
    val next: PrayerWindow?,
    /** The start and end of [current], or of the gap when there is none. */
    val span: Pair<Date?, Date?>
)

/** Follows the clock through the prayers at [place]. */
@Composable
fun rememberPrayerMoment(settings: PrayerSettingsState, place: SavedLocation): PrayerMoment {
    val now by produceState(initialValue = Date()) {
        while (true) {
            delay(CLOCK_TICK_MILLIS)
            value = Date()
        }
    }
    // Yesterday's Isha runs into today, and the next prayer may be tomorrow's Fajr.
    val today = PrayerDate.today()
    val nearby = remember(today, settings, place) {
        (-1..1).map { PrayerTimesCalculator.day(today.plusDays(it), place.latitude, place.longitude, settings) }
    }
    val all = nearby.flatMap { it.windows }
    val current = all.firstOrNull { now in it }
    return PrayerMoment(
        now = now,
        current = current,
        next = all.firstOrNull { it.slot in REMINDER_SLOTS && it.start.after(now) },
        // Between sunrise and Zawal no window is running: the bar shows that gap instead.
        span = current?.let { it.start to it.end }
            ?: (all.lastOrNull { !it.end.after(now) }?.end to all.firstOrNull { it.start.after(now) }?.start)
    )
}

/** "2 hr, 5 min" or "40 min", in the app's language. */
@Composable
fun formatDuration(millis: Long): String {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(millis.coerceAtLeast(0)) + 1
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    val format = remember(locale) { MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.SHORT) }
    val measures = buildList {
        if (hours > 0) add(Measure(hours, MeasureUnit.HOUR))
        if (minutes > 0 || hours == 0L) add(Measure(minutes, MeasureUnit.MINUTE))
    }
    return format.formatMeasures(*measures.toTypedArray())
}
