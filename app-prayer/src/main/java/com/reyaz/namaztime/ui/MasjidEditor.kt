package com.reyaz.namaztime.ui

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.label
import com.reyaz.feature.prayertimes.rememberTimeFormatter
import com.reyaz.namaztime.R
import com.reyaz.namaztime.masjid.Jamaat
import com.reyaz.namaztime.masjid.JamaatTime
import com.reyaz.namaztime.masjid.MAX_AFTER_AZAAN
import com.reyaz.namaztime.masjid.Masjid
import java.util.Calendar
import java.util.Date

@Composable
fun Jamaat.label(): String = if (this == Jamaat.JUMUAH) stringResource(R.string.jumuah) else slot.label()

/** "1:15 pm", or "5 min after the azaan". */
@Composable
private fun JamaatTime.label(): String = when (this) {
    is JamaatTime.Fixed -> rememberTimeFormatter()(clock(minuteOfDay))
    is JamaatTime.AfterAzaan -> stringResource(R.string.jamaat_after_minutes, minutes.toString())
}

private fun clock(minuteOfDay: Int): Date = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
    set(Calendar.MINUTE, minuteOfDay % 60)
}.time

/** The masjid's name and all its times. Nothing is kept until it is saved. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasjidSheet(
    masjid: Masjid,
    isNew: Boolean,
    /** For the azaans the times start from. */
    day: PrayerDay,
    onSave: (Masjid) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(masjid.name) }
    var times by remember { mutableStateOf(masjid.times) }
    var editing by remember { mutableStateOf<Jamaat?>(null) }
    val fallbackName = stringResource(R.string.masjid_mine)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .imePadding()
                .navigationBarsPadding()
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text(stringResource(R.string.masjid_name)) },
                placeholder = { Text(fallbackName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )
            Jamaat.entries.forEach { jamaat ->
                val time = times[jamaat]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { editing = jamaat }
                        .heightIn(min = 52.dp)
                ) {
                    Text(jamaat.label(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(
                        text = time?.label() ?: stringResource(R.string.jamaat_set),
                        style = if (time == null) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                        color = if (time == null) Sun else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                if (!isNew) TextButton(onClick = onDelete) {
                    Text(stringResource(R.string.masjid_delete), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("", modifier = Modifier.weight(1f))
                TextButton(onClick = { onSave(masjid.copy(name = name.trim().ifEmpty { fallbackName }, times = times)) }) {
                    Text(stringResource(R.string.masjid_save))
                }
            }
        }
    }
    editing?.let { jamaat ->
        JamaatTimeDialog(
            jamaat = jamaat,
            current = times[jamaat],
            azaan = day.window(jamaat.slot).start,
            onChange = { times = if (it == null) times - jamaat else times + (jamaat to it) },
            onDismiss = { editing = null }
        )
    }
}

/** One congregation's time: by the clock, or some minutes after the azaan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JamaatTimeDialog(
    jamaat: Jamaat,
    current: JamaatTime?,
    azaan: Date,
    onChange: (JamaatTime?) -> Unit,
    onDismiss: () -> Unit
) {
    // Maghrib moves with the sunset every day, so masjids keep it by the azaan.
    var isAfterAzaan by rememberSaveable {
        mutableStateOf(current is JamaatTime.AfterAzaan || (current == null && jamaat == Jamaat.MAGHRIB))
    }
    var minutes by rememberSaveable { mutableIntStateOf((current as? JamaatTime.AfterAzaan)?.minutes ?: 5) }
    val start = remember { (current as? JamaatTime.Fixed)?.minuteOfDay ?: suggestedMinute(azaan) }
    val clock = rememberTimePickerState(start / 60, start % 60, DateFormat.is24HourFormat(LocalContext.current))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.jamaat_title, jamaat.label())) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Column(modifier = Modifier.selectableGroup().padding(bottom = 16.dp)) {
                    Choice(stringResource(R.string.jamaat_fixed), !isAfterAzaan) { isAfterAzaan = false }
                    Choice(stringResource(R.string.jamaat_after), isAfterAzaan) { isAfterAzaan = true }
                }
                if (isAfterAzaan) Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = { minutes = (minutes - 1).coerceAtLeast(0) }) {
                        Icon(painterResource(R.drawable.ic_minus), contentDescription = "−1", tint = Sun, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = stringResource(R.string.jamaat_after_minutes, minutes.toString()),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { minutes = (minutes + 1).coerceAtMost(MAX_AFTER_AZAAN) }) {
                        Icon(painterResource(R.drawable.ic_add), contentDescription = "+1", tint = Sun, modifier = Modifier.size(20.dp))
                    }
                } else TimeInput(clock)
                if (current != null) TextButton(
                    onClick = {
                        onChange(null)
                        onDismiss()
                    }
                ) { Text(stringResource(R.string.jamaat_remove), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onChange(if (isAfterAzaan) JamaatTime.AfterAzaan(minutes) else JamaatTime.Fixed(clock.hour * 60 + clock.minute))
                    onDismiss()
                }
            ) { Text(stringResource(android.R.string.ok)) }
        }
    )
}

/** A quarter of an hour after the azaan, on a round five minutes. */
private fun suggestedMinute(azaan: Date): Int {
    val time = Calendar.getInstance().apply { time = azaan }
    val minute = time.get(Calendar.HOUR_OF_DAY) * 60 + time.get(Calendar.MINUTE) + 15
    return (minute + 4) / 5 * 5 % (24 * 60)
}

@Composable
internal fun Choice(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 48.dp)
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
