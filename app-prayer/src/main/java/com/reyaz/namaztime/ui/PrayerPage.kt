package com.reyaz.namaztime.ui

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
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
import com.reyaz.namaztime.masjid.Jamaat
import com.reyaz.namaztime.masjid.JamaatTime
import com.reyaz.namaztime.masjid.Masjid
import com.reyaz.namaztime.masjid.MasjidState
import com.reyaz.namaztime.masjid.NextJamaat
import com.reyaz.namaztime.masjid.next
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import com.reyaz.feature.prayertimes.R as PrayerR

@Composable
fun PrayerPage(
    settings: PrayerSettingsState?,
    location: LocationUiState,
    permission: LocationPermissionRequest,
    onRetryLocation: () -> Unit,
    sounds: SoundChoices,
    onReminderChange: (PrayerSlot, Boolean) -> Unit,
    /** Null until they have been read. */
    masjids: MasjidState?,
    onSelectMasjid: (String?) -> Unit,
    onSaveMasjid: (Masjid) -> Unit,
    onDeleteMasjid: (String) -> Unit,
    placeName: String?
) {
    val place = location.location
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        when {
            settings == null || masjids == null -> Unit
            place == null -> LocationStateMessage(location, permission, onRetryLocation)
            else -> Times(settings, place, sounds, onReminderChange, masjids, onSelectMasjid, onSaveMasjid, onDeleteMasjid, placeName)
        }
    }
}

@Composable
private fun Times(
    settings: PrayerSettingsState,
    place: SavedLocation,
    sounds: SoundChoices,
    onReminderChange: (PrayerSlot, Boolean) -> Unit,
    masjids: MasjidState,
    onSelectMasjid: (String?) -> Unit,
    onSaveMasjid: (Masjid) -> Unit,
    onDeleteMasjid: (String) -> Unit,
    placeName: String?
) {
    // Kept as a distance from today, so an app left open overnight moves on with the day.
    var browsedDays by rememberSaveable { mutableIntStateOf(0) }
    val masjid = masjids.selected
    // A masjid's times are the same every day until it changes them, so its tab is always about today.
    val daysAhead = if (masjid == null) browsedDays else 0
    val moment = rememberPrayerMoment(settings, place)
    val formatTime = rememberTimeFormatter()
    val date = PrayerDate.today().plusDays(daysAhead)
    val day = remember(date, settings, place) {
        PrayerTimesCalculator.day(date, place.latitude, place.longitude, settings)
    }
    val today = PrayerDate.today()
    val nextJamaat = remember(masjid, today, settings, place, moment.now) {
        val days = (-1..1).map { PrayerTimesCalculator.day(today.plusDays(it), place.latitude, place.longitude, settings) }
        masjid?.next(days, moment.now)
    }
    val mayHaveChanged = remember(masjid, today, settings, place, moment.now) {
        val todaysTimes = PrayerTimesCalculator.day(today, place.latitude, place.longitude, settings)
        masjid?.mayHaveChanged(moment.now, todaysTimes) == true
    }
    // The masjid being added or edited, and the one time being changed from the list.
    var edited by remember { mutableStateOf<Masjid?>(null) }
    var quickEdit by remember { mutableStateOf<Jamaat?>(null) }
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 12.dp)
    ) {
        MasjidTabs(
            state = masjids,
            placeName = placeName,
            onSelect = onSelectMasjid,
            onEdit = { edited = it },
            onAdd = { edited = Masjid(UUID.randomUUID().toString(), "", mapOf(Jamaat.MAGHRIB to JamaatTime.AfterAzaan(5)), 0L) }
        )
        if (mayHaveChanged) {
            MasjidChangedHint(onUpdate = { edited = masjid }, onStillRight = { masjid?.let(onSaveMasjid) })
        }
        Next(moment, nextJamaat)
        SunPath(
            day = day,
            now = moment.now.takeIf { daysAhead == 0 },
            formatTime = formatTime,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(vertical = 12.dp)
        )
        if (masjid == null) {
            DateLine(date, isToday = daysAhead == 0, onMove = { browsedDays += it }, onToday = { browsedDays = 0 })
        }
        PrayerList(
            day = day,
            settings = settings,
            sounds = sounds,
            moment = moment.takeIf { daysAhead == 0 },
            formatTime = formatTime,
            onReminderChange = onReminderChange,
            masjid = masjid,
            onEditJamaat = { quickEdit = it }
        )
    }
    edited?.let { draft ->
        MasjidSheet(
            masjid = draft,
            isNew = masjids.masjids.none { it.id == draft.id },
            day = day,
            onSave = {
                onSaveMasjid(it)
                edited = null
            },
            onDelete = {
                onDeleteMasjid(draft.id)
                edited = null
            },
            onDismiss = { edited = null }
        )
    }
    val jamaat = quickEdit
    if (masjid != null && jamaat != null) JamaatTimeDialog(
        jamaat = jamaat,
        current = masjid.times[jamaat],
        azaan = day.window(jamaat.slot).start,
        onChange = { time -> onSaveMasjid(masjid.copy(times = if (time == null) masjid.times - jamaat else masjid.times + (jamaat to time))) },
        onDismiss = { quickEdit = null }
    )
}

/** What is going on now, and how long until the next prayer, or until [jamaat] on a masjid's tab. */
@Composable
private fun Next(moment: PrayerMoment, jamaat: NextJamaat?) {
    val name = jamaat?.jamaat?.label() ?: moment.next?.slot?.label() ?: return
    val start = jamaat?.time ?: moment.next?.start ?: return
    Column(modifier = Modifier.padding(horizontal = 28.dp).padding(top = 12.dp)) {
        moment.current?.let { current ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 20.dp)
            ) {
                LiveDot()
                Text(
                    text = "${current.slot.label()} · ${stringResource(PrayerR.string.prayer_ends_in, formatDuration(current.end.time - moment.now.time))}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = stringResource(R.string.next_prayer),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = name, style = MaterialTheme.typography.displayMedium)
        Text(
            text = stringResource(PrayerR.string.prayer_starts_in, formatDuration(start.time - moment.now.time)),
            style = MaterialTheme.typography.titleLarge,
            color = Sun
        )
    }
}

/** A dot that sends out a ring again and again: this prayer's time is on now. */
@Composable
private fun LiveDot() {
    val pulse by rememberInfiniteTransition(label = "live").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_600, easing = LinearOutSlowInEasing)),
        label = "pulse"
    )
    Canvas(Modifier.size(16.dp)) {
        val dot = 3.5f.dp.toPx()
        drawCircle(Sun.copy(alpha = 0.6f * (1f - pulse)), dot + (size.minDimension / 2f - dot) * pulse)
        // Dimmest halfway, so it blinks once with each ring.
        drawCircle(Sun.copy(alpha = 0.45f + 0.55f * abs(1f - 2f * pulse)), dot)
    }
}

/**
 * The sun's way through the day: a dot for each prayer, the sun where it is [now], and daylight above the horizon.
 * Under the horizon, where the curve never comes by day, a small sun goes up and another down with their times.
 */
@Composable
private fun SunPath(day: PrayerDay, now: Date?, formatTime: (Date) -> String, modifier: Modifier = Modifier) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = Color.White)
    val sunrise = leftToRight(formatTime(day.sunrise))
    val sunset = leftToRight(formatTime(day.sunset))
    val description = "${stringResource(PrayerR.string.prayer_sunrise)} $sunrise, ${stringResource(PrayerR.string.sunset)} $sunset"
    Canvas(modifier.semantics { contentDescription = description }) {
        val glow = 26.dp.toPx()
        fun at(fraction: Float): Offset {
            val along = if (isRtl) 1f - fraction else fraction
            val height = (sunHeight(fraction) + 1f) / 2f
            return Offset(size.width * along, size.height - 10.dp.toPx() - (size.height - 24.dp.toPx()) * height)
        }

        val horizon = at(dayFraction(day.sunrise, day.solarNoon)).y
        val path = Path()
        for (step in 0..96) at(step / 96f).let { if (step == 0) path.moveTo(it.x, it.y) else path.lineTo(it.x, it.y) }
        // Daylight: what the curve encloses above the horizon.
        clipRect(bottom = horizon) {
            val daylight = Path().apply {
                addPath(path)
                lineTo(at(1f).x, horizon)
                lineTo(at(0f).x, horizon)
                close()
            }
            drawPath(daylight, Brush.verticalGradient(listOf(Sun.copy(alpha = 0.32f), Color.Transparent), startY = at(0.5f).y, endY = horizon))
        }
        drawPath(path, Color.White.copy(alpha = 0.45f), style = Stroke(1.5f.dp.toPx()))
        drawLine(Color.White.copy(alpha = 0.25f), Offset(0f, horizon), Offset(size.width, horizon), 1.dp.toPx())
        for ((time, text) in listOf(day.sunrise to sunrise, day.sunset to sunset)) {
            val x = at(dayFraction(time, day.solarNoon)).x
            val label = measurer.measure(text, labelStyle)
            // Both stand inside the day, clear of the curve.
            val middle = if (x < center.x) x + 6.dp.toPx() + label.size.width / 2f else x - 6.dp.toPx() - label.size.width / 2f
            drawSunAtHorizon(Offset(middle, horizon + 20.dp.toPx()), isRising = time == day.sunrise)
            drawText(label, topLeft = Offset(middle - label.size.width / 2f, horizon + 24.dp.toPx()))
        }
        // Maghrib is the sunset.
        (REMINDER_SLOTS - PrayerSlot.MAGHRIB).forEach { slot ->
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

/** Half a sun standing on [base], with an arrow above it that says which way it goes. */
private fun DrawScope.drawSunAtHorizon(base: Offset, isRising: Boolean) {
    val radius = 4.5f.dp.toPx()
    val line = 1.25f.dp.toPx()
    drawArc(
        color = Sun,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(base.x - radius, base.y - radius),
        size = Size(radius * 2, radius * 2)
    )
    drawLine(Sun, Offset(base.x - radius * 1.9f, base.y), Offset(base.x + radius * 1.9f, base.y), line, StrokeCap.Round)
    val top = base.y - radius - 8.dp.toPx()
    val bottom = base.y - radius - 2.5f.dp.toPx()
    val tip = Offset(base.x, if (isRising) top else bottom)
    val wing = 2.5f.dp.toPx() * if (isRising) 1f else -1f
    drawLine(Sun, Offset(base.x, top), Offset(base.x, bottom), line, StrokeCap.Round)
    drawLine(Sun, tip, tip + Offset(-2.5f.dp.toPx(), wing), line, StrokeCap.Round)
    drawLine(Sun, tip, tip + Offset(2.5f.dp.toPx(), wing), line, StrokeCap.Round)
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
internal fun Arrow(forward: Boolean, label: String, onClick: () -> Unit) {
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
    onReminderChange: (PrayerSlot, Boolean) -> Unit,
    /** Null on the tab of the calculated times. */
    masjid: Masjid?,
    onEditJamaat: (Jamaat) -> Unit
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
        REMINDER_SLOTS.forEach { slot ->
            val jamaat = masjid?.jamaat(slot, day.solarNoon)
            PrayerRow(
                name = jamaat?.label() ?: slot.label(),
                time = formatTime(day.window(slot).start),
                jamaat = jamaat?.let { JamaatCell(masjid.timeOf(slot, day)?.let(formatTime)) { onEditJamaat(it) } },
                isNow = moment?.current?.slot == slot,
                hasReminder = slot in settings.reminders,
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

/** A prayer's time at the masjid, null when it is not set yet. Tapping it changes it. */
private class JamaatCell(val time: String?, val onClick: () -> Unit)

/** A line of text. The sign at its end shows how the prayer is announced, and the whole line switches it on and off. */
@Composable
private fun PrayerRow(
    name: String,
    time: String,
    /** On a masjid's tab, shown large with [time] small beneath it. */
    jamaat: JamaatCell?,
    isNow: Boolean,
    hasReminder: Boolean,
    /** How the reminder sounds when it is on. */
    sound: ReminderSound,
    onReminderChange: (Boolean) -> Unit
) {
    val color by animateColorAsState(if (isNow) Sun else Color.White, label = "row")
    val style = MaterialTheme.typography.titleMedium
    val weight = if (isNow) FontWeight.Medium else null
    val reminder = stringResource(PrayerR.string.prayer_reminder, name)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = hasReminder, role = Role.Switch, onValueChange = onReminderChange)
            .heightIn(min = 48.dp)
            .padding(horizontal = 28.dp)
    ) {
        Text(text = name, style = style, fontWeight = weight, color = color, modifier = Modifier.weight(1f))
        if (jamaat == null) {
            Text(text = leftToRight(time), style = style, fontWeight = weight, color = color)
        } else {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.jamaat_set), onClick = jamaat.onClick)
                    .heightIn(min = 52.dp)
                    .padding(start = 24.dp)
            ) {
                if (jamaat.time == null) Text(stringResource(R.string.jamaat_set), style = MaterialTheme.typography.labelLarge, color = Sun)
                else Text(text = leftToRight(jamaat.time), style = MaterialTheme.typography.headlineSmall, fontWeight = weight, color = color)
                Text(
                    text = stringResource(R.string.azaan_at, leftToRight(time)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.width(38.dp)) {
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
