package com.reyaz.namaztime.ui

import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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

/** Opens the page of sounds. */
@Composable
fun SoundsRow(choices: SoundChoices, onClick: () -> Unit) {
    val main = stringResource(choices.main.label)
    val own = choices.own.map { (slot, sound) -> "${slot.label()}: ${stringResource(sound.label)}" }
    PlainSettingRow(
        title = stringResource(R.string.azaan_sound),
        value = (listOf(main) + own).joinToString(" · "),
        icon = painterResource(R.drawable.ic_speaker),
        onClick = onClick
    )
}

@Composable
private fun PlayWhenQuietRow(isOn: Boolean, onChange: (Boolean) -> Unit) = Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    modifier = Modifier
        .fillMaxWidth()
        .toggleable(isOn, role = Role.Switch, onValueChange = onChange)
        .heightIn(min = 56.dp)
        .padding(horizontal = 24.dp, vertical = 10.dp)
) {
    Column(modifier = Modifier.weight(1f)) {
        Text(stringResource(R.string.azaan_when_quiet), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = stringResource(R.string.azaan_alarm_volume),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Switch(checked = isOn, onCheckedChange = null)
}

/** The sounds, each with a button to hear it, for all prayers or for one. */
@Composable
fun SoundsPage(
    choices: SoundChoices,
    onMainChange: (ReminderSound) -> Unit,
    onOwnChange: (PrayerSlot, ReminderSound?) -> Unit,
    onPlayWhenQuietChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    // Null is all prayers.
    var prayer by rememberSaveable { mutableStateOf<PrayerSlot?>(null) }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp, end = 24.dp)) {
            Arrow(forward = false, label = stringResource(R.string.back), onClick = onBack)
            Text(stringResource(R.string.azaan_sound), style = MaterialTheme.typography.displaySmall)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .selectableGroup()
        ) {
            Pill(stringResource(R.string.sound_all_prayers), isSelected = prayer == null) { prayer = null }
            REMINDER_SLOTS.forEach { slot -> Pill(slot.label(), isSelected = prayer == slot) { prayer = slot } }
        }
        val slot = prayer
        if (slot == null) SoundList(ReminderSound.entries, choices.main) { sound -> sound?.let(onMainChange) }
        else SoundList(OWN_SOUNDS, choices.own[slot]) { onOwnChange(slot, it) }
        Separator()
        PlayWhenQuietRow(choices.playWhenQuiet, onPlayWhenQuietChange)
        Separator()
        AzaanCredits()
    }
}

/** What one prayer can have. Null stands for the sound of all prayers. */
internal val OWN_SOUNDS: List<ReminderSound?> = listOf(null) + ReminderSound.entries

/** Sounds to choose from, each with a button to hear it. */
@Composable
internal fun SoundList(options: List<ReminderSound?>, selected: ReminderSound?, onSelect: (ReminderSound?) -> Unit) {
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
    // Nothing goes on playing behind another page or app.
    LifecycleResumeEffect(player) { onPauseOrDispose { stop() } }

    Column(modifier = Modifier.selectableGroup()) {
        options.forEach { sound ->
            SoundRow(
                sound = sound,
                isSelected = sound == selected,
                isPlaying = sound != null && sound == playing,
                onSelect = { onSelect(sound) },
                onPlay = {
                    val wasPlaying = playing == sound
                    stop()
                    val recording = sound?.recording
                    if (wasPlaying) Unit
                    else if (recording == null) phoneSound?.play()
                    else if (player.start(recording)) playing = sound
                }
            )
        }
    }
}

@Composable
private fun SoundRow(sound: ReminderSound?, isSelected: Boolean, isPlaying: Boolean, onSelect: () -> Unit, onPlay: () -> Unit) {
    val name = stringResource(sound?.label ?: R.string.sound_use_main)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 60.dp)
            .padding(start = 12.dp, end = 24.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
            // Vibration cannot be heard, so its sign is only a sign. The bell plays the phone's sound.
            if (sound == ReminderSound.SILENT) Icon(
                painter = painterResource(R.drawable.ic_vibrate),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            else if (sound != null) IconButton(onClick = onPlay) {
                Icon(
                    painter = painterResource(
                        when {
                            sound == ReminderSound.PHONE -> R.drawable.ic_bell
                            isPlaying -> R.drawable.ic_stop
                            else -> R.drawable.ic_play
                        }
                    ),
                    contentDescription = if (isPlaying) stringResource(R.string.azaan_stop) else stringResource(R.string.sound_play, name),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = if (isSelected) Sun else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (isSelected) Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = Sun, modifier = Modifier.size(24.dp))
    }
}

/** Who recorded the azaans, as far as it is known. */
@Composable
private fun AzaanCredits() {
    val context = LocalContext.current
    Column {
        Text(
            text = stringResource(R.string.azaan_credits),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
        )
        ReminderSound.entries.forEach { sound ->
            val credit = sound.credit ?: return@forEach
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = credit.url != null, role = Role.Button) { credit.url?.let(context::openLink) }
                    .heightIn(min = if (credit.url != null) 48.dp else 0.dp)
                    .padding(horizontal = 24.dp, vertical = 4.dp)
            ) {
                Text(
                    text = listOfNotNull(credit.title, credit.author, credit.licence).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
