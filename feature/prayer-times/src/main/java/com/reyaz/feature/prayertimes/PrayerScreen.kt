package com.reyaz.feature.prayertimes

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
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
    Box {
    Column {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                // Before the scroll, so the content is cut off below the status bar instead of
                // sliding under it.
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                // The floating bar sits above the system navigation bar, so leave room for both.
                .navigationBarsPadding()
                .padding(top = 8.dp)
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

                else -> PrayerContent(date, settings, place, onReminderChange, onOpenSettings)
            }
            // Room for the today button over the last card.
            if (!date.isToday()) Spacer(modifier = Modifier.height(72.dp))
        }
    }
    AnimatedVisibility(
        visible = !date.isToday(),
        enter = scaleIn() + fadeIn(),
        exit = scaleOut() + fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .navigationBarsPadding()
            .padding(contentPadding)
            .padding(16.dp)
    ) {
        ExtendedFloatingActionButton(
            onClick = { date = PrayerDate.today() },
            icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
            text = { Text(text = stringResource(R.string.back_to_today)) }
        )
    }
    }
    }
}

@Composable
private fun PrayerContent(
    date: PrayerDate,
    settings: PrayerSettingsState,
    place: SavedLocation,
    onReminderChange: (PrayerSlot, Boolean) -> Unit,
    onOpenSettings: (() -> Unit)?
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
    val all = nearby.flatMap { it.windows }
    val current = all.firstOrNull { now in it }
    val next = all.firstOrNull { it.slot in REMINDER_SLOTS && it.start.after(now) }
    // Between sunrise and Zawal no window is running: the bar shows that gap instead.
    val span = current?.let { it.start to it.end }
        ?: (all.lastOrNull { !it.end.after(now) }?.end to all.firstOrNull { it.start.after(now) }?.start)

    val formatTime = rememberTimeFormatter()
    NowCard(current = current, span = span, next = next, now = now, formatTime = formatTime)
    FastingCard(
        suhoor = formatTime(shown.window(PrayerSlot.FAJR).start),
        iftar = formatTime(shown.window(PrayerSlot.MAGHRIB).start)
    )
    TimesCard(
        day = shown,
        settings = settings,
        now = now,
        formatTime = formatTime,
        onReminderChange = onReminderChange,
        onOpenSettings = onOpenSettings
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
}

/**
 * The prayer time running now, with a bar of how much of it has passed,
 * and the next prayer underneath.
 */
@Composable
private fun NowCard(
    current: PrayerWindow?,
    span: Pair<Date?, Date?>,
    next: PrayerWindow?,
    now: Date,
    formatTime: (Date) -> String
) {
    val colors = MaterialTheme.colorScheme
    val (start, end) = span
    val progress = if (start != null && end != null && end.after(start)) {
        ((now.time - start.time).toFloat() / (end.time - start.time)).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(targetValue = progress, animationSpec = tween(900), label = "progress")
    val forbidden = current?.isForbidden == true
    val background = Brush.linearGradient(
        listOf(colors.primaryContainer, colors.secondaryContainer, colors.tertiaryContainer)
    )
    Surface(shape = CARD_SHAPE, color = Color.Transparent, contentColor = colors.onPrimaryContainer, modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.background(background)) {
            Icon(
                imageVector = PrayerIcons.Mosque,
                contentDescription = null,
                tint = colors.onPrimaryContainer.copy(alpha = 0.08f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 12.dp)
                    .size(112.dp)
            )
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.now_time_is),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onPrimaryContainer.copy(alpha = 0.75f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = current?.slot?.label() ?: stringResource(R.string.nafl_time),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    StatusChip(
                        text = when {
                            current == null -> stringResource(R.string.nafl_time_detail)
                            forbidden -> stringResource(R.string.no_salah_now)
                            else -> stringResource(R.string.prayer_live)
                        },
                        warning = forbidden
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                GradientProgressBar(progress = animatedProgress, warning = forbidden)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = start?.let { leftToRight(formatTime(it)) }.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onPrimaryContainer.copy(alpha = 0.75f)
                    )
                    Text(
                        text = end?.let { stringResource(R.string.prayer_ends_in, formatDuration(it.time - now.time)) }.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = end?.let { leftToRight(formatTime(it)) }.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onPrimaryContainer.copy(alpha = 0.75f)
                    )
                }
                if (next != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    NextPrayerRow(next, now, formatTime)
                }
            }
        }
    }
}

@Composable
private fun StatusChip(text: String, warning: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (warning) colors.errorContainer else colors.surface.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (warning) colors.error else colors.primary)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (warning) colors.onErrorContainer else colors.onSurface,
            maxLines = 1
        )
    }
}

/** A rounded bar whose filled part runs through a gradient, with a glowing dot at its tip. */
@Composable
private fun GradientProgressBar(progress: Float, warning: Boolean) {
    val colors = MaterialTheme.colorScheme
    val fill = if (warning) listOf(colors.tertiary, colors.error) else listOf(colors.tertiary, colors.primary)
    val track = colors.onPrimaryContainer.copy(alpha = 0.12f)
    val glow = fill.last()
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val barHeight = 8.dp.toPx()
        val top = (size.height - barHeight) / 2
        val radius = CornerRadius(barHeight / 2)
        drawRoundRect(color = track, topLeft = Offset(0f, top), size = Size(size.width, barHeight), cornerRadius = radius)
        val filled = size.width * progress
        if (filled > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(fill, startX = 0f, endX = size.width),
                topLeft = Offset(0f, top),
                size = Size(filled.coerceAtLeast(barHeight), barHeight),
                cornerRadius = radius
            )
            val tip = Offset(filled.coerceIn(size.height / 2, size.width - size.height / 2), size.height / 2)
            drawCircle(color = glow.copy(alpha = 0.3f), radius = size.height / 2, center = tip)
            drawCircle(color = Color.White, radius = barHeight / 2 - 1.dp.toPx(), center = tip)
        }
    }
}

@Composable
private fun NextPrayerRow(next: PrayerWindow, now: Date, formatTime: (Date) -> String) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(colors.primary, colors.tertiary)))
        ) {
            Icon(next.slot.icon(), contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.next_prayer_is),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
            Text(
                text = next.slot.label(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = leftToRight(formatTime(next.start)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )
            Text(
                text = stringResource(R.string.prayer_starts_in, formatDuration(next.start.time - now.time)),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

/** Suhoor and iftar of [date], or a request for the location when it is not known yet. */
@Composable
fun FastingTimes(
    date: PrayerDate,
    settings: PrayerSettingsState?,
    location: LocationUiState,
    permission: LocationPermissionRequest,
    onRetryLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (settings == null) return
    val place = location.location
    Box(modifier = modifier) {
        if (place == null) {
            Surface(shape = CARD_SHAPE, color = MaterialTheme.colorScheme.surfaceContainer) {
                LocationStateMessage(location, permission, onRetryLocation)
            }
        } else {
            val day = remember(date, settings, place) {
                PrayerTimesCalculator.day(date, place.latitude, place.longitude, settings)
            }
            val formatTime = rememberTimeFormatter()
            FastingCard(
                suhoor = formatTime(day.window(PrayerSlot.FAJR).start),
                iftar = formatTime(day.window(PrayerSlot.MAGHRIB).start)
            )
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
            FastingTime(PrayerIcons.Bowl, stringResource(R.string.suhoor), suhoor, Modifier.weight(1f))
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
    onReminderChange: (PrayerSlot, Boolean) -> Unit,
    onOpenSettings: (() -> Unit)?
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.prayer_times), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${settings.resolvedMethod.label()} · ${settings.resolvedMadhab.label()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              if (onOpenSettings != null) {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.prayer_time_settings),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
              }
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
    PrayerSlot.FAJR -> PrayerIcons.Dawn
    PrayerSlot.ISHA -> PrayerIcons.Moon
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
