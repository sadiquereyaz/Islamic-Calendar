package com.reyaz.feature.events

import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.reyaz.core.reminders.rememberNotificationPermission
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** The events of [date], or a hint to add one. Tapping an event opens it. */
@Composable
fun EventsSection(
    date: EventDate?,
    events: List<Event>,
    onEventClick: (Event) -> Unit,
    modifier: Modifier = Modifier
) {
    val formatTime = rememberEventTimeFormatter()
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = stringResource(R.string.events),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (date != null) {
                    Text(
                        text = rememberDateLabel(date),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider()
            if (events.isEmpty()) {
                Text(
                    text = stringResource(R.string.events_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(8.dp)) {
                    events.forEach { event -> EventRow(event, formatTime, onClick = { onEventClick(event) }) }
                }
            }
        }
    }
}

@Composable
private fun EventRow(event: Event, formatTime: (Int, Int) -> String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 32.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.primary)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatTime(event.hour, event.minute),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
        if (event.remind) {
            Icon(
                imageVector = Icons.Filled.Notifications,
                contentDescription = stringResource(R.string.event_remind),
                tint = colors.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * A sheet to add an event, or to change or delete [event].
 * [date] is the day a new event starts on.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditorSheet(
    event: Event?,
    date: EventDate,
    onSave: (Event) -> Unit,
    onDelete: (Event) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val now = remember { Calendar.getInstance() }
    var title by rememberSaveable { mutableStateOf(event?.title.orEmpty()) }
    var year by rememberSaveable { mutableStateOf(event?.year ?: date.year) }
    var month by rememberSaveable { mutableStateOf(event?.month ?: date.month) }
    var day by rememberSaveable { mutableStateOf(event?.day ?: date.day) }
    // A new event starts at the next whole hour.
    var hour by rememberSaveable { mutableStateOf(event?.hour ?: ((now.get(Calendar.HOUR_OF_DAY) + 1) % 24)) }
    var minute by rememberSaveable { mutableStateOf(event?.minute ?: 0) }
    var remind by rememberSaveable { mutableStateOf(event?.remind ?: true) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val formatTime = rememberEventTimeFormatter()

    val deniedMessage = stringResource(R.string.notifications_denied)
    fun current() = Event(
        id = event?.id ?: 0,
        title = title.trim(),
        year = year,
        month = month,
        day = day,
        hour = hour,
        minute = minute,
        remind = remind
    )
    val askNotifications = rememberNotificationPermission { granted ->
        if (!granted) Toast.makeText(context, deniedMessage, Toast.LENGTH_LONG).show()
        onSave(current().copy(remind = granted))
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(if (event == null) R.string.add_event else R.string.edit_event),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (event != null) {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_event))
                    }
                }
            }
            Spacer(modifier = Modifier.size(16.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.event_title)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.size(8.dp))
            val itemColors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ListItem(
                headlineContent = { Text(stringResource(R.string.event_date)) },
                supportingContent = { Text(rememberDateLabel(EventDate(year, month, day))) },
                leadingContent = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                colors = itemColors,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { pickDate = true }
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.event_time)) },
                supportingContent = { Text(formatTime(hour, minute)) },
                leadingContent = { Icon(ClockIcon, contentDescription = null) },
                colors = itemColors,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { pickTime = true }
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.event_remind)) },
                supportingContent = { Text(stringResource(R.string.event_remind_detail)) },
                trailingContent = { Switch(checked = remind, onCheckedChange = { remind = it }) },
                colors = itemColors,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { remind = !remind }
            )
            Spacer(modifier = Modifier.size(16.dp))
            Button(
                onClick = { if (remind) askNotifications() else onSave(current()) },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.save_event))
            }
        }
    }

    if (pickDate) {
        val utc = remember {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(year, month - 1, day)
            }.timeInMillis
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = utc)
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val picked = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                        year = picked.get(Calendar.YEAR)
                        month = picked.get(Calendar.MONTH) + 1
                        day = picked.get(Calendar.DAY_OF_MONTH)
                    }
                    pickDate = false
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickDate = false }) { Text(stringResource(android.R.string.cancel)) }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (pickTime) {
        val state = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = DateFormat.is24HourFormat(context)
        )
        AlertDialog(
            onDismissRequest = { pickTime = false },
            confirmButton = {
                TextButton(onClick = {
                    hour = state.hour
                    minute = state.minute
                    pickTime = false
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickTime = false }) { Text(stringResource(android.R.string.cancel)) }
            },
            text = { TimePicker(state = state) }
        )
    }

    if (confirmDelete && event != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_event_confirm)) },
            text = { Text(event.title) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete(event)
                }) { Text(stringResource(R.string.delete_event)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(android.R.string.cancel)) }
            }
        )
    }
}

/** Formats an hour and minute as the user's clock does, with Latin digits. */
@Composable
fun rememberEventTimeFormatter(): (Int, Int) -> String {
    val context = LocalContext.current
    val locale = latinDigits(ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault())
    val is24Hour = DateFormat.is24HourFormat(context)
    return remember(locale, is24Hour) {
        val format = SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hm"), locale)
        val calendar = Calendar.getInstance();
        { hour: Int, minute: Int ->
            calendar.set(Calendar.HOUR_OF_DAY, hour)
            calendar.set(Calendar.MINUTE, minute)
            format.format(calendar.time)
        }
    }
}

@Composable
private fun rememberDateLabel(date: EventDate): String {
    val locale = latinDigits(ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault())
    return remember(date, locale) {
        val format = SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "EEEdMMMy"), locale)
        format.format(Calendar.getInstance().apply { clear(); set(date.year, date.month - 1, date.day, 12, 0) }.time)
    }
}

private fun latinDigits(locale: Locale): Locale = runCatching {
    Locale.Builder().setLocale(locale).setUnicodeLocaleKeyword("nu", "latn").build()
}.getOrDefault(locale)

/** A clock face, drawn here as the core icon set has none. */
private val ClockIcon: ImageVector by lazy {
    ImageVector.Builder("Clock", 24.dp, 24.dp, 24f, 24f).apply {
        path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
            moveTo(3f, 12f)
            arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 21f, y1 = 12f)
            arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 3f, y1 = 12f)
            moveTo(12f, 7f)
            lineTo(12f, 12f)
            lineTo(15.5f, 14f)
        }
    }.build()
}
