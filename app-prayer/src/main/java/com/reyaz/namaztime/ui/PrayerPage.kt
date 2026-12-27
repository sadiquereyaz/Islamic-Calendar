package com.reyaz.namaztime.ui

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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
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
import com.reyaz.feature.prayertimes.PrayerDate
import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerIcons
import com.reyaz.feature.prayertimes.PrayerMoment
import com.reyaz.feature.prayertimes.PrayerSettingsState
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.PrayerTimesCalculator
import com.reyaz.feature.prayertimes.PrayerWindow
import com.reyaz.feature.prayertimes.R as PrayerR
import com.reyaz.feature.prayertimes.REMINDER_SLOTS
import com.reyaz.feature.prayertimes.day
import com.reyaz.feature.prayertimes.formatDuration
import com.reyaz.feature.prayertimes.icon
import com.reyaz.feature.prayertimes.label
import com.reyaz.feature.prayertimes.rememberPrayerMoment
import com.reyaz.feature.prayertimes.rememberTimeFormatter
import com.reyaz.namaztime.R
import com.reyaz.namaztime.azaan.ReminderSound
import com.reyaz.namaztime.azaan.SoundChoices
import com.reyaz.namaztime.fasting.FastingReminder
import com.reyaz.namaztime.fasting.FastingState
import com.reyaz.namaztime.fasting.FastingTime
import com.reyaz.namaztime.masjid.Jamaat
import com.reyaz.namaztime.masjid.Masjid
import com.reyaz.namaztime.masjid.MasjidState
import com.reyaz.namaztime.masjid.NextJamaat
import com.reyaz.namaztime.masjid.TabReminder
import com.reyaz.namaztime.masjid.next
import com.reyaz.namaztime.masjid.roundedMinute
import com.reyaz.namaztime.masjid.suggestedTimes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

@Composable
fun PrayerPage(
    settings: PrayerSettingsState?,
    location: LocationUiState,
    permission: LocationPermissionRequest,
    onRetryLocation: () -> Unit,
    sounds: SoundChoices,
    onSoundChange: (PrayerSlot, ReminderSound) -> Unit,
    onReminderChange: (PrayerSlot, tab: String?, TabReminder?) -> Unit,
    fasting: FastingState,
    onFastingChange: (FastingTime, FastingReminder) -> Unit,
    /** Null until they have been read. */
    masjids: MasjidState?,
    onSelectMasjid: (String?) -> Unit,
    onSaveMasjid: (Masjid) -> Unit,
    onDeleteMasjid: (String) -> Unit
) {
    val place = location.location
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        when {
            settings == null || masjids == null -> Unit
            place == null -> LocationStateMessage(location, permission, onRetryLocation)
            else -> Times(
                settings, place, sounds, onSoundChange, onReminderChange,
                fasting, onFastingChange, masjids, onSelectMasjid, onSaveMasjid, onDeleteMasjid
            )
        }
    }
}

@Composable
private fun Times(
    settings: PrayerSettingsState,
    place: SavedLocation,
    sounds: SoundChoices,
    onSoundChange: (PrayerSlot, ReminderSound) -> Unit,
    onReminderChange: (PrayerSlot, tab: String?, TabReminder?) -> Unit,
    fasting: FastingState,
    onFastingChange: (FastingTime, FastingReminder) -> Unit,
    masjids: MasjidState,
    onSelectMasjid: (String?) -> Unit,
    onSaveMasjid: (Masjid) -> Unit,
    onDeleteMasjid: (String) -> Unit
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
    // The masjid being added or edited, and the one time being changed from the list.
    var edited by remember { mutableStateOf<Masjid?>(null) }
    var quickEdit by remember { mutableStateOf<Jamaat?>(null) }
    var fastingOf by rememberSaveable { mutableStateOf<FastingTime?>(null) }
    val rows = remember(day, masjid, fasting.isShown) { listRows(day, masjid, fasting.isShown) }
    var reminderOf by rememberSaveable { mutableStateOf<PrayerSlot?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 8.dp)
    ) {
        MasjidTabs(
            state = masjids,
            onSelect = onSelectMasjid,
            onEdit = { edited = it },
            onAdd = { edited = Masjid(UUID.randomUUID().toString(), "", suggestedTimes(day)) }
        )
        Next(moment, nextJamaat)
        SunPath(
            day = day,
            now = moment.now.takeIf { daysAhead == 0 },
            formatTime = formatTime,
            modifier = Modifier
                .fillMaxWidth()
                // Lower when suhoor and iftar have rows of their own, so that Isha still fits on the screen.
                .height(if (fasting.isShown) 132.dp else 176.dp)
                .padding(vertical = 8.dp)
        )
        // A masjid's tab has no other days, but keeps the room, so that nothing moves when tabs change.
        Box(if (masjid == null) Modifier else Modifier.leftBlank()) {
            DateLine(date, isToday = daysAhead == 0, onMove = { browsedDays += it }, onToday = { browsedDays = 0 })
        }
        PrayerList(
            day = day,
            sounds = sounds,
            moment = moment.takeIf { daysAhead == 0 },
            formatTime = formatTime,
            rows = rows,
            hasReminder = { masjids.remindsOn(it, masjid?.id, day) },
            fasting = fasting,
            onReminder = {
                when (it) {
                    is ListRow.Prayer -> reminderOf = it.slot
                    is ListRow.Fast -> fastingOf = it.end
                }
            },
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
        start = masjid.times[jamaat] ?: roundedMinute(day.window(jamaat.slot).start),
        onChange = { time -> onSaveMasjid(masjid.copy(times = masjid.times + (jamaat to time))) },
        onDismiss = { quickEdit = null }
    )
    reminderOf?.let { slot ->
        ReminderSheet(onDismiss = { reminderOf = null }) {
            PrayerReminderOptions(
                slot = slot,
                masjid = masjid,
                state = masjids,
                onChange = { onReminderChange(slot, masjid?.id, it) },
                sound = sounds.of(slot),
                onSoundChange = { onSoundChange(slot, it) }
            )
        }
    }
    fastingOf?.let { end ->
        ReminderSheet(onDismiss = { fastingOf = null }) {
            FastingReminderOptions(end, fasting.of(end), onChange = { onFastingChange(end, it) })
        }
    }
}

/** Takes its room without being there: it cannot be seen, touched or read out. */
private fun Modifier.leftBlank() = layout { measurable, constraints ->
    val size = measurable.measure(constraints)
    layout(size.width, size.height) { }
}

/** What is going on now, and how long until the next prayer, or until [jamaat] on a masjid's tab. */
@Composable
private fun Next(moment: PrayerMoment, jamaat: NextJamaat?) {
    val name = jamaat?.jamaat?.label() ?: moment.next?.slot?.label() ?: return
    val start = jamaat?.time ?: moment.next?.start ?: return
    Column(modifier = Modifier.padding(horizontal = 28.dp)) {
        moment.current?.let { NowLine(it, moment.now) }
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

/**
 * How long before sunset praying is disliked, apart from the day's own Asr. There is no exact figure:
 * this is the convention used for the time after sunrise too.
 */
private const val BEFORE_SUNSET_MILLIS = 15 * 60_000L

/** Whether [window] is Asr in its last minutes, when it may still be prayed but should not be put off. */
internal fun isAsrNearlyOver(window: PrayerWindow, now: Date): Boolean =
    window.slot == PrayerSlot.ASR && window.end.time - now.time <= BEFORE_SUNSET_MILLIS

/** The prayer whose time it is, or a word of caution when it is no time for salah. */
@Composable
private fun NowLine(current: PrayerWindow, now: Date) {
    val left = formatDuration(current.end.time - now.time)
    val nearlyOver = isAsrNearlyOver(current, now)
    val isCaution = current.isForbidden || nearlyOver
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
    ) {
        if (!isCaution) LiveDot()
        val name = if (current.isForbidden) stringResource(R.string.no_salah_right_now) else current.slot.label()
        Text(
            text = if (nearlyOver) stringResource(R.string.asr_if_missed, left)
            else "$name · ${stringResource(PrayerR.string.prayer_ends_in, left)}",
            style = MaterialTheme.typography.bodyMedium,
            color = if (isCaution) Caution else MaterialTheme.colorScheme.onSurfaceVariant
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
 * From where the sun crosses the horizon, dashed lines lead down to sunrise and sunset, written clear of the curve.
 */
@Composable
private fun SunPath(day: PrayerDay, now: Date?, formatTime: (Date) -> String, modifier: Modifier = Modifier) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White, textAlign = TextAlign.Center)
    val sunrise = "${stringResource(PrayerR.string.prayer_sunrise)}\n${leftToRight(formatTime(day.sunrise))}"
    val sunset = "${stringResource(PrayerR.string.sunset)}\n${leftToRight(formatTime(day.sunset))}"
    val description = "$sunrise\n$sunset"
    Canvas(modifier.semantics { contentDescription = description }) {
        val glow = 26.dp.toPx()
        val labels = listOf(day.sunrise to sunrise, day.sunset to sunset).map { (time, text) -> time to measurer.measure(text, labelStyle) }
        val labelTop = size.height - labels.maxOf { (_, label) -> label.size.height }
        val curveBottom = labelTop - 10.dp.toPx()
        fun at(fraction: Float): Offset {
            val along = if (isRtl) 1f - fraction else fraction
            val height = (sunHeight(fraction) + 1f) / 2f
            return Offset(size.width * along, curveBottom - (curveBottom - 14.dp.toPx()) * height)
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
        for ((time, label) in labels) {
            val x = at(dayFraction(time, day.solarNoon)).x
            drawLine(
                color = Sun.copy(alpha = 0.8f),
                start = Offset(x, horizon),
                end = Offset(x, labelTop - 2.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
            )
            drawCircle(Color.White, 3.dp.toPx(), Offset(x, horizon))
            val edge = 8.dp.toPx()
            val left = (x - label.size.width / 2f).coerceIn(edge, maxOf(edge, size.width - label.size.width - edge))
            drawText(label, topLeft = Offset(left, labelTop))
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
    sounds: SoundChoices,
    /** Null when another day is shown. */
    moment: PrayerMoment?,
    formatTime: (Date) -> String,
    rows: List<ListRow>,
    /** Whether the prayer reminds on [day] by the times of this tab. */
    hasReminder: (PrayerSlot) -> Boolean,
    fasting: FastingState,
    onReminder: (ListRow) -> Unit,
    /** Null on the tab of the calculated times. */
    masjid: Masjid?,
    onEditJamaat: (Jamaat) -> Unit
) {
    Column {
        rows.forEach { row ->
            when (row) {
                is ListRow.Prayer -> {
                    val jamaat = masjid?.jamaat(row.slot, day.solarNoon)
                    PrayerRow(
                        icon = row.slot.icon(),
                        name = jamaat?.label() ?: row.slot.label(),
                        time = row.time?.let(formatTime),
                        onEditTime = jamaat?.let { { onEditJamaat(it) } },
                        isNow = moment?.current?.slot == row.slot,
                        hasReminder = hasReminder(row.slot),
                        sound = sounds.of(row.slot),
                        onReminder = { onReminder(row) }
                    )
                }

                is ListRow.Fast -> PrayerRow(
                    icon = if (row.end == FastingTime.SUHOOR) PrayerIcons.Bowl else PrayerIcons.Meal,
                    name = row.end.rowLabel(),
                    time = formatTime(row.time),
                    onEditTime = null,
                    isNow = false,
                    hasReminder = fasting.reminderTime(row.end, day) != null,
                    sound = fasting.of(row.end).sound,
                    onReminder = { onReminder(row) }
                )
            }
        }
    }
}

/** A line of text. The sign at its end shows how the prayer is announced, and the whole line switches it on and off. */
@Composable
private fun PrayerRow(
    icon: ImageVector,
    name: String,
    /** Null when the masjid has none. */
    time: String?,
    /** On a masjid's tab, tapping the time changes it. */
    onEditTime: (() -> Unit)?,
    isNow: Boolean,
    hasReminder: Boolean,
    /** How the reminder sounds when it is on. */
    sound: ReminderSound,
    onReminder: () -> Unit
) {
    val color by animateColorAsState(if (isNow) Sun else Color.White, label = "row")
    val style = MaterialTheme.typography.titleMedium
    val weight = if (isNow) FontWeight.Medium else null
    val reminder = stringResource(PrayerR.string.prayer_reminder, name)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { toggleableState = ToggleableState(hasReminder) }
            .clickable(role = Role.Button, onClickLabel = reminder, onClick = onReminder)
            .heightIn(min = 48.dp)
            .padding(horizontal = 28.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color.copy(alpha = if (isNow) 1f else 0.75f), modifier = Modifier.padding(end = 16.dp).size(22.dp))
        Text(text = name, style = style, fontWeight = weight, color = color, modifier = Modifier.weight(1f))
        Box(
            contentAlignment = Alignment.CenterEnd,
            modifier = if (onEditTime == null) Modifier else Modifier
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.jamaat_set), onClick = onEditTime)
                .heightIn(min = 48.dp)
                .padding(start = 24.dp)
        ) {
            if (time != null) Text(text = leftToRight(time), style = style, fontWeight = weight, color = color)
            else Text(stringResource(R.string.jamaat_set), style = MaterialTheme.typography.labelLarge, color = Sun)
        }
        Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.width(38.dp)) {
            ReminderBell(hasReminder, sound, reminder)
        }
    }
}

/** Suhoor stands in the list at the time it ends. */
@Composable
private fun FastingTime.rowLabel(): String = if (this == FastingTime.SUHOOR) stringResource(R.string.suhoor_end) else label()

/** Whether a reminder is on, and how it sounds. */
@Composable
internal fun ReminderBell(isOn: Boolean, sound: ReminderSound, label: String) {
    val soundName = sound.label()
    Icon(
        painter = painterResource(
            when {
                !isOn -> R.drawable.ic_bell_off
                sound.isAzaan -> R.drawable.ic_azaan
                sound == ReminderSound.SILENT -> R.drawable.ic_bell_vibrate
                else -> R.drawable.ic_bell
            }
        ),
        contentDescription = if (isOn) "$label, $soundName" else label,
        tint = if (isOn) Sun else Color.White.copy(alpha = 0.55f),
        modifier = Modifier.size(22.dp)
    )
}
