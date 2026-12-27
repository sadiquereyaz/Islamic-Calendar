package com.reyaz.namaztime.ui

import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.reyaz.core.ui.openLink
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.REMINDER_SLOTS
import com.reyaz.feature.prayertimes.label
import com.reyaz.feature.settings.PlainSettingRow
import com.reyaz.namaztime.R
import com.reyaz.namaztime.azaan.AzaanPlayer
import com.reyaz.namaztime.azaan.ReminderSound
import com.reyaz.namaztime.azaan.SoundChoices

/** The sound for all prayers, and a second row for giving a prayer its own. */
@Composable
fun SoundRows(choices: SoundChoices, onMainChange: (ReminderSound) -> Unit, onOwnChange: (PrayerSlot, ReminderSound?) -> Unit) {
    var showMain by rememberSaveable { mutableStateOf(false) }
    var showPrayers by rememberSaveable { mutableStateOf(false) }
    var prayer by rememberSaveable { mutableStateOf<PrayerSlot?>(null) }

    PlainSettingRow(
        title = stringResource(R.string.azaan_sound),
        value = stringResource(choices.main.label),
        onClick = { showMain = true }
    )
    val names = choices.own.keys.map { it.label() }
    PlainSettingRow(
        title = stringResource(R.string.sound_each_prayer),
        value = if (names.isEmpty()) stringResource(R.string.sound_all_same) else names.joinToString(" · "),
        onClick = { showPrayers = true }
    )

    if (showMain) SoundDialog(
        title = stringResource(R.string.azaan_sound),
        selected = choices.main,
        canUseMain = false,
        onSelect = { sound -> sound?.let(onMainChange) },
        onDismiss = { showMain = false }
    )
    if (showPrayers) PrayerListDialog(
        title = stringResource(R.string.sound_each_prayer),
        value = { slot -> stringResource(choices.own[slot]?.label ?: R.string.sound_use_main) },
        onPick = { prayer = it },
        onDismiss = { showPrayers = false }
    )
    prayer?.let { slot ->
        SoundDialog(
            title = slot.label(),
            selected = choices.own[slot],
            canUseMain = true,
            onSelect = { onOwnChange(slot, it) },
            onDismiss = { prayer = null }
        )
    }
}

/** The five prayers with what is set for each. */
@Composable
internal fun PrayerListDialog(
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

/** The sounds to choose from, each with a button to hear it. Null stands for the main sound. */
@Composable
private fun SoundDialog(
    title: String,
    selected: ReminderSound?,
    canUseMain: Boolean,
    onSelect: (ReminderSound?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var playing by remember { mutableStateOf<ReminderSound?>(null) }
    val player = remember { AzaanPlayer(context, AudioAttributes.USAGE_MEDIA, fadeMillis = 3_000) { playing = null } }
    val phoneSound = remember<Ringtone?> {
        RingtoneManager.getRingtone(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
    }
    fun stop() {
        player.stop()
        phoneSound?.stop()
        playing = null
    }
    // Nothing goes on playing behind a closed dialog or another app.
    LifecycleResumeEffect(player) { onPauseOrDispose { stop() } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                val options = if (canUseMain) listOf(null) + ReminderSound.entries else ReminderSound.entries
                options.forEach { sound ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = sound == selected, role = Role.RadioButton) { onSelect(sound) }
                            .heightIn(min = 52.dp)
                    ) {
                        RadioButton(selected = sound == selected, onClick = null)
                        val name = stringResource(sound?.label ?: R.string.sound_use_main)
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (sound != null && sound != ReminderSound.SILENT) IconButton(
                            onClick = {
                                val wasPlaying = playing == sound
                                stop()
                                val recording = sound.recording
                                if (wasPlaying) Unit
                                else if (recording == null) phoneSound?.play()
                                else if (player.start(recording)) playing = sound
                            }
                        ) {
                            val isPlaying = playing == sound
                            Icon(
                                painter = painterResource(if (isPlaying) R.drawable.ic_stop else R.drawable.ic_play),
                                contentDescription = if (isPlaying) stringResource(R.string.azaan_stop) else stringResource(R.string.sound_play, name),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) }
        }
    )
}

/** Who recorded the azaans, as far as it is known. */
@Composable
fun AzaanCreditsRow() {
    val context = LocalContext.current
    var show by rememberSaveable { mutableStateOf(false) }
    PlainSettingRow(title = stringResource(R.string.azaan_credits), onClick = { show = true })
    if (show) AlertDialog(
        onDismissRequest = { show = false },
        title = { Text(stringResource(R.string.azaan_credits)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                ReminderSound.entries.forEach { sound ->
                    val credit = sound.credit ?: return@forEach
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = credit.url != null, role = Role.Button) { credit.url?.let(context::openLink) }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(credit.title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        val known = listOfNotNull(credit.author, credit.licence)
                        if (known.isNotEmpty()) Text(known.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { show = false }) { Text(stringResource(android.R.string.ok)) }
        }
    )
}
