package com.reyaz.feature.prayertimes

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.reyaz.core.location.LocationPermissionRequest
import com.reyaz.core.location.LocationStateMessage
import com.reyaz.core.location.LocationUiState
import com.reyaz.core.location.SavedLocation
import com.reyaz.core.location.leftToRight
import com.reyaz.core.reminders.rememberNotificationPermission
import kotlinx.coroutines.delay
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val CLOCK_TICK_MILLIS = 20_000L
private val CARD_SHAPE = RoundedCornerShape(24.dp)

/**
 * The prayer times of a day the user can move through, with the current and next prayer,
 * suhoor and iftar, and a reminder switch for each prayer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerScreen(
    settings: PrayerSettingsState?,
    location: LocationUiState,
    permission: LocationPermissionRequest,
    onRetryLocation: () -> Unit,
    onReminderChange: (PrayerSlot, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    hijriAdjustment: Int = 0,
    onOpenSettings: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues()
) {
    var date by rememberSaveable(stateSaver = PrayerDateSaver) { mutableStateOf(PrayerDate.today()) }
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier) {
    Column {
        CenterAlignedTopAppBar(
            title = { Text(text = stringResource(R.string.prayer_times), fontWeight = FontWeight.Bold) },
            actions = {
                if (onOpenSettings != null) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.prayer_time_settings))
                    }
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            DateSwitcher(date = date, hijriAdjustment = hijriAdjustment, onDateChange = { date = it })
            val place = location.location
            when {
                settings == null -> Unit
                place == null -> Surface(shape = CARD_SHAPE, color = MaterialTheme.colorScheme.surfaceContainer) {
                    LocationStateMessage(location, permission, onRetryLocation)
                }

                else -> PrayerContent(date, settings, place, onReminderChange)
            }
        }
    }
    }
}

@Composable
private fun PrayerContent(
    date: PrayerDate,
    settings: PrayerSettingsState,
    place: SavedLocation,
    onReminderChange: (PrayerSlot, Boolean) -> Unit
) {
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
    val shown = remember(date, settings, place) {
        PrayerTimesCalculator.day(date, place.latitude, place.longitude, settings)
    }
    val current = nearby.flatMap { it.windows }.firstOrNull { now in it }
    val next = nearby.flatMap { it.windows }
        .firstOrNull { it.slot in REMINDER_SLOTS && it.start.after(now) }

    val formatTime = rememberTimeFormatter()
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        NowCard(current, now, Modifier.weight(1f).fillMaxHeight())
        NextCard(next, now, formatTime, Modifier.weight(1f).fillMaxHeight())
    }
    FastingCard(
        suhoor = formatTime(shown.window(PrayerSlot.FAJR).start),
        iftar = formatTime(shown.window(PrayerSlot.MAGHRIB).start)
    )
    TimesCard(
        day = shown,
        settings = settings,
        now = now,
        formatTime = formatTime,
        onReminderChange = onReminderChange
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateSwitcher(date: PrayerDate, hijriAdjustment: Int, onDateChange: (PrayerDate) -> Unit) {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val hijri = remember(date, hijriAdjustment, locale) { hijriDateLabel(date, hijriAdjustment, locale) }
    val gregorian = remember(date, locale) {
        val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEdMMMMy")
        java.text.SimpleDateFormat(pattern, locale).format(date.toDate())
    }
    var picking by remember { mutableStateOf(false) }
    if (picking) {
        val utc = remember(date) {
            java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(date.year, date.month - 1, date.day)
            }.timeInMillis
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = utc)
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val picked = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                        onDateChange(
                            PrayerDate(
                                picked.get(java.util.Calendar.YEAR),
                                picked.get(java.util.Calendar.MONTH) + 1,
                                picked.get(java.util.Calendar.DAY_OF_MONTH)
                            )
                        )
                    }
                    picking = false
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(android.R.string.cancel)) }
            }
        ) {
            DatePicker(state = state)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = { onDateChange(date.plusDays(-1)) }) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.previous_day),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        AnimatedContent(
            targetState = hijri to gregorian,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "date",
            modifier = Modifier.weight(1f)
        ) { (hijriText, gregorianText) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClickLabel = stringResource(R.string.choose_date)) { picking = true }
                    .padding(vertical = 4.dp)
            ) {
                Text(text = hijriText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = gregorianText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        IconButton(onClick = { onDateChange(date.plusDays(1)) }) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.next_day),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
    if (!date.isToday()) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { onDateChange(PrayerDate.today()) }) {
                Text(text = stringResource(R.string.back_to_today))
            }
        }
    }
}

@Composable
private fun NowCard(current: PrayerWindow?, now: Date, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    HighlightCard(
        label = stringResource(R.string.now_time_is),
        title = current?.slot?.label() ?: stringResource(R.string.nafl_time),
        value = if (current?.isForbidden == true) stringResource(R.string.no_salah_now) else stringResource(R.string.prayer_live),
        detail = when {
            current == null -> stringResource(R.string.nafl_time_detail)
            else -> stringResource(R.string.prayer_ends_in, formatDuration(current.end.time - now.time))
        },
        container = colors.primary,
        content = colors.onPrimary,
        accent = colors.onPrimary,
        modifier = modifier
    )
}

@Composable
private fun NextCard(next: PrayerWindow?, now: Date, formatTime: (Date) -> String, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    HighlightCard(
        label = stringResource(R.string.next_prayer_is),
        title = next?.slot?.label().orEmpty(),
        value = next?.let { leftToRight(formatTime(it.start)) }.orEmpty(),
        detail = next?.let { stringResource(R.string.prayer_starts_in, formatDuration(it.start.time - now.time)) }.orEmpty(),
        container = colors.primaryContainer,
        content = colors.onPrimaryContainer,
        accent = colors.primary,
        modifier = modifier
    )
}

@Composable
private fun HighlightCard(
    label: String,
    title: String,
    value: String,
    detail: String,
    container: Color,
    content: Color,
    accent: Color,
    modifier: Modifier
) {
    Surface(shape = CARD_SHAPE, color = container, contentColor = content, modifier = modifier) {
        Box {
            Icon(
                imageVector = PrayerIcons.Mosque,
                contentDescription = null,
                tint = content.copy(alpha = 0.12f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 8.dp, bottom = 8.dp)
                    .size(88.dp)
            )
            Column(modifier = Modifier.padding(18.dp)) {
                Text(text = label, style = MaterialTheme.typography.bodyMedium, color = content.copy(alpha = 0.8f))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(32.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(text = detail, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun FastingCard(suhoor: String, iftar: String) {
    Surface(shape = CARD_SHAPE, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(vertical = 16.dp)
        ) {
            FastingTime(PrayerIcons.Moon, stringResource(R.string.suhoor), suhoor, Modifier.weight(1f))
            VerticalDivider(modifier = Modifier.padding(vertical = 4.dp))
            FastingTime(PrayerIcons.Meal, stringResource(R.string.iftar), iftar, Modifier.weight(1f))
        }
    }
}

@Composable
private fun FastingTime(icon: ImageVector, label: String, time: String, modifier: Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = leftToRight(time), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TimesCard(
    day: PrayerDay,
    settings: PrayerSettingsState,
    now: Date,
    formatTime: (Date) -> String,
    onReminderChange: (PrayerSlot, Boolean) -> Unit
) {
    val context = LocalContext.current
    var pendingSlot by remember { mutableStateOf<PrayerSlot?>(null) }
    val deniedMessage = stringResource(R.string.notifications_denied)
    val askNotifications = rememberNotificationPermission { granted ->
        val slot = pendingSlot ?: return@rememberNotificationPermission
        pendingSlot = null
        if (granted) onReminderChange(slot, true) else Toast.makeText(context, deniedMessage, Toast.LENGTH_LONG).show()
    }
    Surface(shape = CARD_SHAPE, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column {
            Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)) {
                Text(text = stringResource(R.string.prayer_times), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${settings.resolvedMethod.label()} · ${settings.resolvedMadhab.label()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                day.windows.forEach { window ->
                    TimeRow(
                        window = window,
                        isCurrent = now in window,
                        reminderOn = window.slot in settings.reminders,
                        formatTime = formatTime,
                        onReminderChange = { on ->
                            if (on) {
                                pendingSlot = window.slot
                                askNotifications()
                            } else {
                                onReminderChange(window.slot, false)
                            }
                        }
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
            Row(
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .padding(vertical = 14.dp)
            ) {
                SunTime(stringResource(R.string.prayer_sunrise), PrayerIcons.Horizon, formatTime(day.sunrise), Modifier.weight(1f))
                VerticalDivider()
                SunTime(stringResource(R.string.mid_day), PrayerIcons.Sun, formatTime(day.solarNoon), Modifier.weight(1f))
                VerticalDivider()
                SunTime(stringResource(R.string.sunset), PrayerIcons.Horizon, formatTime(day.sunset), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TimeRow(
    window: PrayerWindow,
    isCurrent: Boolean,
    reminderOn: Boolean,
    formatTime: (Date) -> String,
    onReminderChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val contentColor = when {
        isCurrent -> colors.onPrimaryContainer
        window.isForbidden -> colors.onSurfaceVariant
        else -> colors.onSurface
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isCurrent) colors.primaryContainer else Color.Transparent)
            .padding(start = 12.dp, end = 4.dp)
    ) {
        Icon(
            imageVector = window.slot.icon(),
            contentDescription = null,
            tint = if (isCurrent) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = window.slot.label(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isCurrent) FontWeight.Bold else if (window.isForbidden) FontWeight.Normal else FontWeight.Medium,
                color = if (isCurrent) colors.primary else contentColor
            )
            if (window.isForbidden) {
                Text(text = stringResource(R.string.prayer_forbidden), style = MaterialTheme.typography.labelSmall, color = colors.error)
            }
        }
        Text(
            text = leftToRight("${formatTime(window.start)} – ${formatTime(window.end)}"),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = if (isCurrent) colors.primary else contentColor
        )
        if (window.slot in REMINDER_SLOTS) {
            val name = window.slot.label()
            IconToggleButton(checked = reminderOn, onCheckedChange = onReminderChange) {
                Icon(
                    imageVector = if (reminderOn) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                    contentDescription = stringResource(R.string.prayer_reminder, name),
                    tint = if (reminderOn) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(48.dp))
        }
    }
}

@Composable
private fun SunTime(label: String, icon: ImageVector, time: String, modifier: Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = leftToRight(time),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun PrayerSlot.icon(): ImageVector = when (this) {
    PrayerSlot.FAJR, PrayerSlot.ISHA -> PrayerIcons.Moon
    PrayerSlot.SUNRISE, PrayerSlot.MAGHRIB -> PrayerIcons.Horizon
    PrayerSlot.ZAWAL, PrayerSlot.DHUHR -> PrayerIcons.Sun
    PrayerSlot.ASR -> PrayerIcons.SunFilled
}

/** "2 hr, 5 min" or "40 min", in the app's language. */
@Composable
private fun formatDuration(millis: Long): String {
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

private val PrayerDateSaver = androidx.compose.runtime.saveable.Saver<PrayerDate, IntArray>(
    save = { intArrayOf(it.year, it.month, it.day) },
    restore = { PrayerDate(it[0], it[1], it[2]) }
)
