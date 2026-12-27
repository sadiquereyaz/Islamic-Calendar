package com.reyaz.namaztime.ui

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.reyaz.core.location.LocationPermissionRequest
import com.reyaz.core.location.LocationStateMessage
import com.reyaz.core.location.LocationUiState
import com.reyaz.core.location.SavedLocation
import com.reyaz.core.location.leftToRight
import com.reyaz.core.reminders.rememberNotificationPermission
import com.reyaz.feature.prayertimes.PrayerDate
import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerMoment
import com.reyaz.feature.prayertimes.PrayerSettingsState
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.PrayerTimesCalculator
import com.reyaz.feature.prayertimes.REMINDER_SLOTS
import com.reyaz.feature.prayertimes.day
import com.reyaz.feature.prayertimes.formatDuration
import com.reyaz.feature.prayertimes.label
import com.reyaz.feature.prayertimes.rememberPrayerMoment
import com.reyaz.feature.prayertimes.rememberTimeFormatter
import com.reyaz.namaztime.R
import com.reyaz.namaztime.azaan.ReminderSound
import com.reyaz.namaztime.azaan.SoundChoices
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.reyaz.feature.prayertimes.R as PrayerR

/** What the list shows: the five prayers, with sunrise as the end of Fajr. */
private val LISTED = REMINDER_SLOTS.take(1) + PrayerSlot.SUNRISE + REMINDER_SLOTS.drop(1)

@Composable
fun PrayerPage(
    settings: PrayerSettingsState?,
    location: LocationUiState,
    permission: LocationPermissionRequest,
    onRetryLocation: () -> Unit,
    sounds: SoundChoices,
    onReminderChange: (PrayerSlot, Boolean) -> Unit
) {
    val place = location.location
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        when {
            settings == null -> Unit
            place == null -> LocationStateMessage(location, permission, onRetryLocation)
            else -> Times(settings, place, sounds, onReminderChange)
        }
    }
}

@Composable
private fun Times(
    settings: PrayerSettingsState,
    place: SavedLocation,
    sounds: SoundChoices,
    onReminderChange: (PrayerSlot, Boolean) -> Unit
) {
    // Kept as a distance from today, so an app left open overnight moves on with the day.
    var daysAhead by rememberSaveable { mutableIntStateOf(0) }
    val moment = rememberPrayerMoment(settings, place)
    val formatTime = rememberTimeFormatter()
    val date = PrayerDate.today().plusDays(daysAhead)
    val day = remember(date, settings, place) {
        PrayerTimesCalculator.day(date, place.latitude, place.longitude, settings)
    }
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp)
    ) {
        Next(moment, formatTime)
        SunPath(
            day = day,
            now = moment.now.takeIf { daysAhead == 0 },
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .padding(vertical = 12.dp)
        )
        DateLine(date, isToday = daysAhead == 0, onMove = { daysAhead += it }, onToday = { daysAhead = 0 })
        PrayerList(day, settings, sounds, moment.takeIf { daysAhead == 0 }, formatTime, onReminderChange)
    }
}

/** The next prayer, as large as the screen allows. */
@Composable
private fun Next(moment: PrayerMoment, formatTime: (Date) -> String) {
    val next = moment.next ?: return
    Column(modifier = Modifier.padding(horizontal = 28.dp).padding(top = 12.dp)) {
        moment.current?.let { current ->
            Text(
                text = "${current.slot.label()} · ${stringResource(PrayerR.string.prayer_ends_in, formatDuration(current.end.time - moment.now.time))}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }
        Text(
            text = stringResource(R.string.next_prayer),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = next.slot.label(), style = MaterialTheme.typography.displaySmall)
        // Shrinks "am" and "pm" beside the digits, so a long time fits on one line.
        val time = formatTime(next.start)
        val style = MaterialTheme.typography.displayLarge
        Text(
            text = leftToRight(time),
            style = if (time.length > 5) style.copy(fontSize = style.fontSize * 0.78f) else style,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = stringResource(PrayerR.string.prayer_starts_in, formatDuration(next.start.time - moment.now.time)),
            style = MaterialTheme.typography.titleMedium,
            color = Sun
        )
    }
}

/** The sun's way through the day: the horizon, a dot for each prayer, and the sun where it is [now]. */
@Composable
private fun SunPath(day: PrayerDay, now: Date?, modifier: Modifier = Modifier) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier) {
        val glow = 26.dp.toPx()
        fun at(fraction: Float): Offset {
            val along = if (isRtl) 1f - fraction else fraction
            val height = (sunHeight(fraction) + 1f) / 2f
            return Offset(size.width * along, size.height - 10.dp.toPx() - (size.height - 24.dp.toPx()) * height)
        }

        val horizon = at(dayFraction(day.sunrise, day.solarNoon)).y
        val path = Path()
        for (step in 0..96) at(step / 96f).let { if (step == 0) path.moveTo(it.x, it.y) else path.lineTo(it.x, it.y) }
        drawPath(path, Color.White.copy(alpha = 0.45f), style = Stroke(1.5f.dp.toPx()))
        drawLine(Color.White.copy(alpha = 0.25f), Offset(0f, horizon), Offset(size.width, horizon), 1.dp.toPx())
        REMINDER_SLOTS.forEach { slot ->
            drawCircle(Color.White, 3.dp.toPx(), at(dayFraction(day.window(slot).start, day.solarNoon)))
        }
        if (now != null) {
            val sun = at(dayFraction(now, day.solarNoon))
            if (sun.y <= horizon) {
                drawCircle(Brush.radialGradient(listOf(Sun.copy(alpha = 0.55f), Color.Transparent), sun, glow), glow, sun)
                drawCircle(Sun, 8.dp.toPx(), sun)
            } else {
                // Below the horizon only its outline is left.
                drawCircle(Sun, 7.dp.toPx(), sun, style = Stroke(1.5f.dp.toPx()))
            }
        }
    }
}

/** The day between two arrows. Tapping it comes back to today. */
@Composable
private fun DateLine(date: PrayerDate, isToday: Boolean, onMove: (Int) -> Unit, onToday: () -> Unit) {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val label = remember(date, locale) {
        SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEdMMMM"), locale).format(date.toDate())
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Arrow(forward = false, label = stringResource(PrayerR.string.previous_day)) { onMove(-1) }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .weight(1f)
                .clickable(enabled = !isToday, onClickLabel = stringResource(PrayerR.string.back_to_today), onClick = onToday)
                .heightIn(min = 48.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (!isToday) Text(
                text = stringResource(PrayerR.string.back_to_today),
                style = MaterialTheme.typography.bodyMedium,
                color = Sun,
                textAlign = TextAlign.Center
            )
        }
        Arrow(forward = true, label = stringResource(PrayerR.string.next_day)) { onMove(1) }
    }
}

@Composable
private fun Arrow(forward: Boolean, label: String, onClick: () -> Unit) {
    val pointsRight = forward == (LocalLayoutDirection.current == LayoutDirection.Ltr)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
    ) {
        Canvas(Modifier.size(width = 7.dp, height = 14.dp)) {
            val tip = Offset(if (pointsRight) size.width else 0f, center.y)
            val back = if (pointsRight) 0f else size.width
            drawLine(Color.White, Offset(back, 0f), tip, 1.5f.dp.toPx(), StrokeCap.Round)
            drawLine(Color.White, Offset(back, size.height), tip, 1.5f.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
private fun PrayerList(
    day: PrayerDay,
    settings: PrayerSettingsState,
    sounds: SoundChoices,
    /** Null when another day is shown. */
    moment: PrayerMoment?,
    formatTime: (Date) -> String,
    onReminderChange: (PrayerSlot, Boolean) -> Unit
) {
    val context = LocalContext.current
    val denied = stringResource(PrayerR.string.notifications_denied)
    var pending by remember { mutableStateOf<PrayerSlot?>(null) }
    val askNotifications = rememberNotificationPermission { granted ->
        val slot = pending ?: return@rememberNotificationPermission
        pending = null
        if (granted) onReminderChange(slot, true) else Toast.makeText(context, denied, Toast.LENGTH_LONG).show()
    }
    Column(modifier = Modifier.padding(top = 8.dp)) {
        LISTED.forEach { slot ->
            PrayerRow(
                name = slot.label(),
                time = formatTime(day.window(slot).start),
                isNow = moment?.current?.slot == slot,
                hasReminder = (slot in settings.reminders).takeIf { slot in REMINDER_SLOTS },
                sound = sounds.of(slot),
                onReminderChange = { on ->
                    if (on) {
                        pending = slot
                        askNotifications()
                    } else {
                        onReminderChange(slot, false)
                    }
                }
            )
        }
    }
}

/** A line of text. The sign at its end shows how the prayer is announced, and the whole line switches it on and off. */
@Composable
private fun PrayerRow(
    name: String,
    time: String,
    isNow: Boolean,
    /** Null for what is not a prayer. */
    hasReminder: Boolean?,
    /** How the reminder sounds when it is on. */
    sound: ReminderSound,
    onReminderChange: (Boolean) -> Unit
) {
    val color by animateColorAsState(
        when {
            isNow -> Sun
            hasReminder == null -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> Color.White
        },
        label = "row"
    )
    val style = if (hasReminder == null) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium
    val weight = if (isNow) FontWeight.Medium else null
    val reminder = stringResource(PrayerR.string.prayer_reminder, name)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (hasReminder == null) Modifier.heightIn(min = 32.dp)
                else Modifier
                    .toggleable(value = hasReminder, role = Role.Switch, onValueChange = onReminderChange)
                    .heightIn(min = 48.dp)
            )
            .padding(horizontal = 28.dp)
    ) {
        Text(text = name, style = style, fontWeight = weight, color = color, modifier = Modifier.weight(1f))
        Text(text = leftToRight(time), style = style, fontWeight = weight, color = color)
        Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.width(38.dp)) {
            if (hasReminder != null) {
                val soundName = stringResource(sound.label)
                Icon(
                    painter = painterResource(
                        when {
                            !hasReminder -> R.drawable.ic_bell_off
                            sound.isAzaan -> R.drawable.ic_azaan
                            sound == ReminderSound.SILENT -> R.drawable.ic_bell_vibrate
                            else -> R.drawable.ic_bell
                        }
                    ),
                    contentDescription = if (hasReminder) "$reminder, $soundName" else reminder,
                    tint = if (hasReminder) Sun else Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
