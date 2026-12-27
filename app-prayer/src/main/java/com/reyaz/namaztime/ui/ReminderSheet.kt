package com.reyaz.namaztime.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.reyaz.core.reminders.rememberNotificationPermission
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.R as PrayerR
import com.reyaz.feature.prayertimes.label
import com.reyaz.namaztime.R
import com.reyaz.namaztime.azaan.ReminderSound
import com.reyaz.namaztime.azaan.SoundChoices
import com.reyaz.namaztime.fasting.FastingReminder
import com.reyaz.namaztime.fasting.FastingTime
import com.reyaz.namaztime.masjid.JamaatReminder
import com.reyaz.namaztime.masjid.Masjid
import com.reyaz.namaztime.masjid.MasjidState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * The reminders of one row, each with [options]. A row for a prayer and an end of the fast has two, which are
 * separate: one can wake for suhoor half an hour before the azaan of Fajr.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSheet(names: List<String>, onDismiss: () -> Unit, options: @Composable (index: Int) -> Unit) = ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MaterialTheme.colorScheme.surfaceVariant,
    contentColor = MaterialTheme.colorScheme.onSurface
) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    Column(modifier = Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
        if (names.size > 1) Row(modifier = Modifier.padding(horizontal = 20.dp).selectableGroup()) {
            names.forEachIndexed { i, name -> Pill(name, isSelected = i == index) { index = i } }
        }
        // Keyed, so that a sound being played stops when the other reminder is opened.
        key(index) { options(index) }
    }
}

/** Everything about one prayer's reminder. It is the same on every tab: a prayer has one reminder, not one for each masjid. */
@Composable
fun PrayerReminderOptions(
    slot: PrayerSlot,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    state: MasjidState,
    /** The masjid whose tab is open. */
    masjid: Masjid?,
    onTimeChange: (JamaatReminder?) -> Unit,
    onDaysChange: (Set<Int>) -> Unit,
    sounds: SoundChoices,
    onSoundChange: (ReminderSound?) -> Unit
) = ReminderFrame(slot.label(), isOn, onChange) {
    val reminder = state.reminders[slot]
    if (masjid != null || reminder != null) ReminderTime(reminder, state, masjid, onTimeChange)
    Title(stringResource(R.string.reminder_days))
    Days(state.daysOf(slot), onDaysChange)
    Title(stringResource(R.string.azaan_sound))
    SoundList(OWN_SOUNDS, sounds.own[slot], onSoundChange)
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
        SoundList(ReminderSound.entries, reminder.sound) { sound -> if (sound != null) onChange(reminder.copy(sound = sound)) }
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

/** At the azaan, or some minutes before the open masjid's jamaat. */
@Composable
private fun ReminderTime(reminder: JamaatReminder?, state: MasjidState, masjid: Masjid?, onChange: (JamaatReminder?) -> Unit) {
    val atAzaan = stringResource(R.string.reminder_at_azaan)
    val before = reminder?.let { stringResource(R.string.reminder_before, it.minutesBefore.toString()) }
    Title(stringResource(R.string.reminder_time))
    Text(before ?: atAzaan, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 24.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .selectableGroup()
    ) {
        Pill(atAzaan, isSelected = reminder == null) { onChange(null) }
        // Set on another masjid's tab: shown here too, so that it is clear what choosing a time replaces.
        if (reminder != null && reminder.masjidId != masjid?.id) {
            val other = state.masjids.firstOrNull { it.id == reminder.masjidId }?.name.orEmpty()
            Pill("$other · ${reminder.minutesBefore}", isSelected = true) { }
        }
        if (masjid != null) MINUTES.forEach { minutes ->
            val own = JamaatReminder(masjid.id, minutes)
            Pill(minutes.toString(), isSelected = reminder == own) { onChange(own) }
        }
    }
}

/** The week from its first day in the user's country. One day always stays: the switch is there to have none. */
@Composable
private fun Days(selected: Set<Int>, onChange: (Set<Int>) -> Unit) {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val week = remember(locale) {
        val calendar = Calendar.getInstance(locale)
        val letter = SimpleDateFormat("ccccc", locale)
        val name = SimpleDateFormat("cccc", locale)
        calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
        List(7) {
            Triple(calendar.get(Calendar.DAY_OF_WEEK), letter.format(calendar.time), name.format(calendar.time))
                .also { calendar.add(Calendar.DAY_OF_MONTH, 1) }
        }
    }
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
        week.forEach { (day, letter, name) ->
            val isOn = day in selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .toggleable(isOn, role = Role.Checkbox) { on ->
                        val days = if (on) selected + day else selected - day
                        if (days.isNotEmpty()) onChange(days)
                    }
                    .semantics { contentDescription = name }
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
                        text = letter,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clearAndSetSemantics { }
                    )
                }
            }
        }
    }
}
