package com.reyaz.namaztime.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import com.reyaz.feature.prayertimes.REMINDER_SLOTS
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.label
import com.reyaz.feature.settings.PlainSettingRow
import com.reyaz.namaztime.R
import com.reyaz.namaztime.masjid.JamaatReminder
import com.reyaz.namaztime.masjid.MasjidState

internal val MINUTES = listOf(5, 10, 15, 20, 30, 45)

/** Whether each prayer reminds at its azaan or before a masjid's congregation. Only shown with a masjid. */
@Composable
fun ReminderTimeRow(state: MasjidState, onChange: (PrayerSlot, JamaatReminder?) -> Unit) {
    if (state.masjids.isEmpty()) return
    var showPrayers by rememberSaveable { mutableStateOf(false) }
    var prayer by rememberSaveable { mutableStateOf<PrayerSlot?>(null) }
    val names = state.reminders.keys.map { it.label() }
    PlainSettingRow(
        title = stringResource(R.string.reminder_time),
        value = if (names.isEmpty()) stringResource(R.string.reminder_at_azaan) else names.joinToString(" · "),
        icon = painterResource(R.drawable.ic_clock),
        onClick = { showPrayers = true }
    )
    if (showPrayers) PrayerListDialog(
        title = stringResource(R.string.reminder_time),
        value = { slot ->
            val reminder = state.reminders[slot]
            val masjid = state.masjids.firstOrNull { it.id == reminder?.masjidId }
            if (reminder == null || masjid == null) stringResource(R.string.reminder_at_azaan)
            else "${masjid.name} · ${stringResource(R.string.reminder_before, reminder.minutesBefore.toString())}"
        },
        onPick = { prayer = it },
        onDismiss = { showPrayers = false }
    )
    prayer?.let { slot ->
        val current = state.reminders[slot]
        AlertDialog(
            onDismissRequest = { prayer = null },
            title = { Text(slot.label()) },
            text = {
                Column(modifier = Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                    Choice(stringResource(R.string.reminder_at_azaan), current == null) { onChange(slot, null) }
                    state.masjids.forEach { masjid ->
                        Choice(masjid.name, current?.masjidId == masjid.id) {
                            onChange(slot, JamaatReminder(masjid.id, current?.minutesBefore ?: 15))
                        }
                    }
                    if (current != null) {
                        Text(
                            stringResource(R.string.reminder_before, current.minutesBefore.toString()),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            modifier = Modifier.selectableGroup().horizontalScroll(rememberScrollState())
                        ) {
                            MINUTES.forEach { minutes ->
                                val isSelected = minutes == current.minutesBefore
                                Text(
                                    text = minutes.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) Sun else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .selectable(selected = isSelected, role = Role.RadioButton) {
                                            onChange(slot, current.copy(minutesBefore = minutes))
                                        }
                                        .heightIn(min = 48.dp)
                                        .wrapContentHeight()
                                        .padding(horizontal = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { prayer = null }) { Text(stringResource(android.R.string.ok)) }
            }
        )
    }
}

/** The five prayers with what is set for each. */
@Composable
private fun PrayerListDialog(
    title: String,
    value: @Composable (PrayerSlot) -> String,
    onPick: (PrayerSlot) -> Unit,
    onDismiss: () -> Unit
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            REMINDER_SLOTS.forEach { slot ->
                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onPick(slot) }
                        .heightIn(min = 56.dp)
                ) {
                    Text(slot.label(), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(value(slot), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    },
    confirmButton = {
        TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) }
    }
)
