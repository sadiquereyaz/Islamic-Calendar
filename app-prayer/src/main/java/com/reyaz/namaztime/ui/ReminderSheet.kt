package com.reyaz.namaztime.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.reyaz.core.reminders.rememberNotificationPermission
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.R as PrayerR
import com.reyaz.feature.prayertimes.label
import com.reyaz.namaztime.R
import com.reyaz.namaztime.azaan.ReminderSound
import com.reyaz.namaztime.fasting.FastingReminder
import com.reyaz.namaztime.fasting.FastingTime
import com.reyaz.namaztime.masjid.EVERY_DAY
import com.reyaz.namaztime.masjid.Masjid
import com.reyaz.namaztime.masjid.MasjidState
import com.reyaz.namaztime.masjid.TabReminder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** The sheet of one reminder. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSheet(onDismiss: () -> Unit, options: @Composable () -> Unit) = ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MaterialTheme.colorScheme.surfaceVariant,
    contentColor = MaterialTheme.colorScheme.onSurface
) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) { options() }
}

/**
 * A prayer's reminder on one tab. Days that another tab has are left out at first, and asked about when they are chosen.
 * The sound belongs to the prayer, so it is the same on every tab.
 */
@Composable
fun PrayerReminderOptions(
    slot: PrayerSlot,
    /** The masjid whose tab is open, or null for the calculated times. */
    masjid: Masjid?,
    state: MasjidState,
    onChange: (TabReminder?) -> Unit,
    sound: ReminderSound,
    onSoundChange: (ReminderSound) -> Unit
) {
    val reminder = state.reminder(slot, masjid?.id)
    val taken = state.takenDays(slot, masjid?.id)
    val usual = TabReminder(emptySet(), minutesBefore = if (masjid == null) 0 else 15)
    // The days asked about, which another tab has.
    var asked by remember { mutableStateOf(emptySet<Int>()) }
    val question: @Composable () -> Unit = {
        if (asked.isNotEmpty()) TakenQuestion(
            prayer = slot.label(),
            days = asked,
            tabs = asked.mapNotNull { day -> if (day in taken) taken[day] to day else null }.map { it.first }.distinct()
                .map { id -> state.masjids.firstOrNull { it.id == id }?.name ?: stringResource(R.string.tab_automatic) },
            onYes = {
                val own = reminder ?: usual
                onChange(own.copy(days = own.days + asked))
                asked = emptySet()
            },
            onNo = { asked = emptySet() }
        )
    }
    ReminderFrame(
        name = slot.label(),
        isOn = reminder != null,
        onChange = { on ->
            val free = EVERY_DAY - taken.keys
            when {
                !on -> onChange(null)
                free.isEmpty() -> asked = EVERY_DAY
                else -> onChange(usual.copy(days = free))
            }
        }
    ) {
        val own = reminder ?: usual
        if (masjid != null) ReminderTime(own.minutesBefore) { onChange(own.copy(minutesBefore = it)) }
        Title(stringResource(R.string.reminder_days))
        Days(own.days) { days ->
            val claimed = (days - own.days).intersect(taken.keys)
            asked = claimed
            if (claimed.isEmpty()) onChange(own.copy(days = days))
        }
        question()
        Title(stringResource(R.string.azaan_sound))
        SoundList(sound, onSoundChange)
    }
    if (reminder == null) question()
}

/** Asks whether to take [days] of [prayer] from the other [tabs]. */
@Composable
private fun TakenQuestion(prayer: String, days: Set<Int>, tabs: List<String>, onYes: () -> Unit, onNo: () -> Unit) {
    val names = rememberWeek().filter { it.day in days }.joinToString(", ") { it.name }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Text(stringResource(R.string.reminder_taken, prayer, names, tabs.joinToString(", ")), style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onNo) { Text(stringResource(R.string.answer_no)) }
            TextButton(onClick = onYes) { Text(stringResource(R.string.answer_yes)) }
        }
    }
}

/** The reminder of a fast's beginning or end. */
@Composable
fun FastingReminderOptions(time: FastingTime, reminder: FastingReminder, onChange: (FastingReminder) -> Unit) =
    ReminderFrame(time.label(), reminder.isOn, { onChange(reminder.copy(isOn = it)) }) {
        if (time == FastingTime.SUHOOR) {
            Title(stringResource(R.string.reminder_time))
            Text(
                text = stringResource(R.string.suhoor_before, reminder.minutesBefore.toString()),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .selectableGroup()
            ) {
                SUHOOR_MINUTES.forEach { minutes ->
                    Pill(minutes.toString(), isSelected = minutes == reminder.minutesBefore) { onChange(reminder.copy(minutesBefore = minutes)) }
                }
            }
        }
        Title(stringResource(R.string.reminder_days))
        Days(reminder.days) { onChange(reminder.copy(days = it)) }
        Title(stringResource(R.string.azaan_sound))
        SoundList(reminder.sound) { onChange(reminder.copy(sound = it)) }
    }

private val SUHOOR_MINUTES = listOf(15, 20, 30, 45, 60)

@Composable
internal fun FastingTime.label(): String = stringResource(if (this == FastingTime.SUHOOR) PrayerR.string.suhoor else PrayerR.string.iftar)

/** The switch of a reminder, and [content] below it while the reminder is on. */
@Composable
private fun ReminderFrame(name: String, isOn: Boolean, onChange: (Boolean) -> Unit, content: @Composable () -> Unit) = Column {
    val context = LocalContext.current
    val denied = stringResource(PrayerR.string.notifications_denied)
    val askNotifications = rememberNotificationPermission { granted ->
        if (granted) onChange(true) else Toast.makeText(context, denied, Toast.LENGTH_LONG).show()
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(isOn, role = Role.Switch) { on -> if (on) askNotifications() else onChange(false) }
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp)
    ) {
        Text(
            text = stringResource(PrayerR.string.prayer_reminder, name),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = isOn, onCheckedChange = null)
    }
    AnimatedVisibility(visible = isOn) { Column { content() } }
}

@Composable
private fun Title(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(horizontal = 24.dp).padding(top = 16.dp, bottom = 4.dp).semantics { heading() }
)

private val JAMAAT_MINUTES = listOf(0, 5, 10, 15, 20, 30, 45)

/** At the masjid's jamaat, or some minutes before it. */
@Composable
private fun ReminderTime(selected: Int, onChange: (Int) -> Unit) {
    val atJamaat = stringResource(R.string.reminder_at_jamaat)
    Title(stringResource(R.string.reminder_time))
    Text(
        text = if (selected == 0) atJamaat else stringResource(R.string.reminder_before, selected.toString()),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(horizontal = 24.dp)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .selectableGroup()
    ) {
        JAMAAT_MINUTES.forEach { minutes ->
            Pill(if (minutes == 0) atJamaat else minutes.toString(), isSelected = minutes == selected) { onChange(minutes) }
        }
    }
}

private class Weekday(val day: Int, val letter: String, val name: String)

/** The week from its first day in the user's country. */
@Composable
private fun rememberWeek(): List<Weekday> {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    return remember(locale) {
        val calendar = Calendar.getInstance(locale)
        val letter = SimpleDateFormat("ccccc", locale)
        val name = SimpleDateFormat("cccc", locale)
        calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
        List(7) {
            Weekday(calendar.get(Calendar.DAY_OF_WEEK), letter.format(calendar.time), name.format(calendar.time))
                .also { calendar.add(Calendar.DAY_OF_MONTH, 1) }
        }
    }
}

/** The days to remind on. One day always stays: the switch is there to have none. */
@Composable
private fun Days(selected: Set<Int>, onChange: (Set<Int>) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
        rememberWeek().forEach { weekday ->
            val day = weekday.day
            val isOn = day in selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .toggleable(isOn, role = Role.Checkbox) { on ->
                        val days = if (on) selected + day else selected - day
                        if (days.isNotEmpty()) onChange(days)
                    }
                    .semantics { contentDescription = weekday.name }
                    .heightIn(min = 48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .background(if (isOn) Sun else Color.Transparent, CircleShape)
                        .border(1.dp, if (isOn) Color.Transparent else Color.White.copy(alpha = 0.35f), CircleShape)
                ) {
                    Text(
                        text = weekday.letter,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clearAndSetSemantics { }
                    )
                }
            }
        }
    }
}
