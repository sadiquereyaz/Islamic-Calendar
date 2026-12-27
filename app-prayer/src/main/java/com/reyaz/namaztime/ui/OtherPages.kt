package com.reyaz.namaztime.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reyaz.core.location.LocationPermissionRequest
import com.reyaz.core.location.LocationStateMessage
import com.reyaz.core.location.LocationUiState
import com.reyaz.core.sensors.R as SensorsR
import com.reyaz.core.sensors.SensorReading
import com.reyaz.core.sensors.hasCompass
import com.reyaz.core.ui.MoreApps
import com.reyaz.core.ui.R as UiR
import com.reyaz.feature.prayertimes.AsrMadhab
import com.reyaz.feature.prayertimes.PrayerIcons
import com.reyaz.feature.prayertimes.PrayerMethod
import com.reyaz.feature.prayertimes.PrayerSettingItem
import com.reyaz.feature.prayertimes.PrayerSettingRows
import com.reyaz.feature.prayertimes.PrayerSettingsState
import com.reyaz.feature.prayertimes.PrayerSlot
import com.reyaz.feature.prayertimes.R as PrayerR
import com.reyaz.feature.qibla.PrayerMat
import com.reyaz.feature.qibla.QiblaReading
import com.reyaz.feature.qibla.R as QiblaR
import com.reyaz.feature.qibla.bearingLabel
import com.reyaz.feature.qibla.distanceLabel
import com.reyaz.feature.qibla.instruction
import com.reyaz.feature.qibla.rememberQiblaReading
import com.reyaz.feature.settings.PlainLanguageRow
import com.reyaz.feature.settings.PlainLocationRow
import com.reyaz.feature.settings.PlainRateRow
import com.reyaz.feature.settings.PlainSettingRow
import com.reyaz.feature.settings.PrivacyPolicyLink
import com.reyaz.namaztime.R
import com.reyaz.namaztime.azaan.ReminderSound
import com.reyaz.namaztime.azaan.SoundChoices
import com.reyaz.namaztime.masjid.JamaatReminder
import com.reyaz.namaztime.masjid.MasjidState

@Composable
fun QiblaPage(location: LocationUiState, permission: LocationPermissionRequest, onRetryLocation: () -> Unit) {
    val context = LocalContext.current
    val hasCompass = remember(context) { context.hasCompass() }
    val place = location.location
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        when {
            !hasCompass -> Message(stringResource(SensorsR.string.no_compass))
            place == null -> LocationStateMessage(location, permission, onRetryLocation)
            else -> {
                val reading by rememberQiblaReading(place.latitude, place.longitude)
                when (val shown = reading) {
                    null -> Message(stringResource(SensorsR.string.compass_starting))
                    SensorReading.Unavailable -> Message(stringResource(SensorsR.string.no_compass))
                    is SensorReading.Value -> Finder(shown.value)
                }
            }
        }
    }
}

@Composable
private fun Message(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(32.dp)
    )
}

/** Which way to turn, and a prayer mat that turns towards the Kaaba. */
@Composable
private fun Finder(reading: QiblaReading) {
    val calibrate = reading.orientation.needsCalibration
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 24.dp)
    ) {
        Column {
            Text(
                text = "${reading.place.bearingLabel()} · ${reading.place.distanceLabel()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            Text(
                text = reading.instruction(),
                style = MaterialTheme.typography.displaySmall,
                color = if (reading.isAligned) Sun else Color.White,
                // Room for two lines, so the mat does not move when the words change.
                modifier = Modifier.heightIn(min = 84.dp)
            )
        }
        PrayerMat(
            reading = reading,
            colors = SkyQiblaColors,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        )
        Text(
            text = stringResource(if (calibrate) SensorsR.string.compass_calibrate else QiblaR.string.mat_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = if (calibrate) Sun else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp)
                .heightIn(min = 44.dp)
        )
    }
}

@Composable
fun SettingsPage(
    settings: PrayerSettingsState?,
    location: LocationUiState,
    permission: LocationPermissionRequest,
    onUpdateLocation: () -> Unit,
    onMethodChange: (PrayerMethod) -> Unit,
    onMadhabChange: (AsrMadhab) -> Unit,
    showFastingEveryDay: Boolean,
    onShowFastingEveryDayChange: (Boolean) -> Unit,
    sounds: SoundChoices,
    onMainSoundChange: (ReminderSound) -> Unit,
    onOwnSoundChange: (PrayerSlot, ReminderSound?) -> Unit,
    onPlayWhenQuietChange: (Boolean) -> Unit,
    masjids: MasjidState?,
    onReminderTimeChange: (PrayerSlot, JamaatReminder?) -> Unit
) {
    var showSounds by rememberSaveable { mutableStateOf(false) }
    // Kept here, so the settings are where they were left when the sounds are closed.
    val scroll = rememberScrollState()
    if (showSounds) {
        SoundsPage(sounds, onMainSoundChange, onOwnSoundChange, onPlayWhenQuietChange, onBack = { showSounds = false })
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(vertical = 24.dp)
    ) {
        Text(
            text = stringResource(UiR.string.settings),
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp)
        )
        SectionTitle(stringResource(PrayerR.string.settings_section_prayer))
        if (settings != null) PrayerSettingRows(settings, onMadhabChange, onMethodChange) { item, title, summary, onClick ->
            val icon = when (item) {
                PrayerSettingItem.MADHAB -> R.drawable.ic_shadow
                PrayerSettingItem.METHOD -> R.drawable.ic_sun_angle
            }
            PlainSettingRow(title = title, value = summary, icon = painterResource(icon), onClick = onClick)
        }
        SwitchRow(
            title = stringResource(R.string.fasting_every_day),
            summary = stringResource(R.string.fasting_every_day_detail),
            isOn = showFastingEveryDay,
            onChange = onShowFastingEveryDayChange,
            icon = rememberVectorPainter(PrayerIcons.Bowl)
        )
        PlainLocationRow(location, permission, onUpdateLocation, icon = painterResource(R.drawable.ic_pin))
        Separator()
        SectionTitle(stringResource(R.string.azaan_channel))
        SoundsRow(sounds, onClick = { showSounds = true })
        if (masjids != null) ReminderTimeRow(masjids, onReminderTimeChange)
        Separator()
        SectionTitle(stringResource(UiR.string.settings_section_general))
        PlainLanguageRow(icon = painterResource(R.drawable.ic_globe))
        PlainRateRow(icon = painterResource(R.drawable.ic_star))
        Separator()
        MoreApps(modifier = Modifier.padding(horizontal = 24.dp).padding(top = 8.dp))
        PrivacyPolicyLink(modifier = Modifier.padding(top = 24.dp))
    }
}

@Composable
private fun SectionTitle(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    color = Sun,
    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp).semantics { heading() }
)

@Composable
internal fun Separator() = HorizontalDivider(
    color = MaterialTheme.colorScheme.outlineVariant,
    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
)

/** A setting that is on or off, laid out like the other rows. */
@Composable
internal fun SwitchRow(title: String, summary: String, isOn: Boolean, onChange: (Boolean) -> Unit, icon: Painter? = null) = Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
        .fillMaxWidth()
        .toggleable(isOn, role = Role.Switch, onValueChange = onChange)
        .heightIn(min = 56.dp)
        .padding(horizontal = 24.dp, vertical = 10.dp)
) {
    if (icon != null) Icon(
        painter = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(end = 20.dp).size(24.dp)
    )
    Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Switch(checked = isOn, onCheckedChange = null)
}
