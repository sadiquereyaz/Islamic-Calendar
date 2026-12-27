package com.reyaz.islamiccalendar.ui.screen.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.reyaz.core.designsystem.FloatingNavBarSpace
import com.reyaz.core.location.LocationPermissionRequest
import com.reyaz.core.location.LocationSettingItem
import com.reyaz.core.location.LocationUiState
import com.reyaz.feature.prayertimes.AsrMadhab
import com.reyaz.feature.prayertimes.PrayerMethod
import com.reyaz.feature.prayertimes.PrayerSettingsItems
import com.reyaz.feature.prayertimes.PrayerSettingsState
import com.reyaz.feature.settings.AboutSettingItem
import com.reyaz.feature.settings.LanguageSettingItem
import com.reyaz.feature.settings.SettingsScaffold
import com.reyaz.feature.settings.SettingsSection
import com.reyaz.feature.settings.settingsItemColors
import com.reyaz.islamiccalendar.R
import com.reyaz.islamiccalendar.ui.components.HijriAdjustmentStepper

@Composable
fun SettingsScreen(
    prayerSettings: PrayerSettingsState?,
    location: LocationUiState,
    permission: LocationPermissionRequest,
    onMethodChange: (PrayerMethod) -> Unit,
    onMadhabChange: (AsrMadhab) -> Unit,
    onUpdateLocation: () -> Unit,
    hijriAdjustment: Int,
    onHijriAdjustmentChange: (Int) -> Unit,
    onAboutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val itemColors = settingsItemColors()
    SettingsScaffold(
        title = stringResource(com.reyaz.core.ui.R.string.settings),
        modifier = modifier,
        contentPadding = PaddingValues(bottom = FloatingNavBarSpace)
    ) {
        SettingsSection(stringResource(com.reyaz.feature.prayertimes.R.string.settings_section_prayer)) {
            if (prayerSettings != null) {
                PrayerSettingsItems(
                    settings = prayerSettings,
                    onMadhabChange = onMadhabChange,
                    onMethodChange = onMethodChange,
                    colors = itemColors
                )
                HorizontalDivider()
            }
            LocationSettingItem(location, permission, onUpdateLocation, colors = itemColors)
        }

        SettingsSection(stringResource(R.string.settings_section_hijri)) {
            ListItem(
                leadingContent = { Icon(painterResource(R.drawable.ic_adjust_date), contentDescription = null) },
                headlineContent = { Text(text = stringResource(R.string.hijri_adjustment_title)) },
                supportingContent = { Text(text = stringResource(R.string.hijri_adjustment_explanation)) },
                colors = itemColors
            )
            HijriAdjustmentStepper(
                value = hijriAdjustment,
                onChange = onHijriAdjustmentChange,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            )
        }

        SettingsSection(stringResource(com.reyaz.core.ui.R.string.settings_section_general)) {
            LanguageSettingItem(itemColors)
            HorizontalDivider()
            AboutSettingItem(onClick = onAboutClick, colors = itemColors)
        }
    }
}
