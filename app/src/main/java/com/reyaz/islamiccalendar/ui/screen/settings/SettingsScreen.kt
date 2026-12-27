package com.reyaz.islamiccalendar.ui.screen.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reyaz.core.location.LocationPermissionRequest
import com.reyaz.core.location.LocationSettingItem
import com.reyaz.core.location.LocationUiState
import com.reyaz.core.location.leftToRight
import com.reyaz.feature.prayertimes.AsrMadhab
import com.reyaz.feature.prayertimes.PrayerMethod
import com.reyaz.feature.prayertimes.PrayerSettingsItems
import com.reyaz.feature.prayertimes.PrayerSettingsState
import com.reyaz.islamiccalendar.R
import com.reyaz.islamiccalendar.ui.components.HijriAdjustmentStepper
import com.reyaz.core.ui.AppLanguage
import com.reyaz.core.ui.LanguageDialog
import com.reyaz.core.designsystem.FloatingNavBarSpace


@OptIn(ExperimentalMaterial3Api::class)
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
    var showLanguages by rememberSaveable { mutableStateOf(false) }
    val itemColors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer)

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(text = stringResource(com.reyaz.core.ui.R.string.settings), fontWeight = FontWeight.Bold) }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(bottom = FloatingNavBarSpace)
        ) {
            SectionHeader(stringResource(com.reyaz.feature.prayertimes.R.string.settings_section_prayer))
            SettingsCard {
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

            SectionHeader(stringResource(R.string.settings_section_hijri))
            SettingsCard {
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

            SectionHeader(stringResource(com.reyaz.core.ui.R.string.settings_section_general))
            SettingsCard {
                ListItem(
                    headlineContent = { Text(text = stringResource(com.reyaz.core.ui.R.string.language)) },
                    supportingContent = {
                        Text(
                            text = AppLanguage.current()?.nativeName ?: stringResource(com.reyaz.core.ui.R.string.language_system_default),
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    colors = itemColors,
                    modifier = Modifier.clickable { showLanguages = true }
                )
                HorizontalDivider()
                ListItem(
                    leadingContent = { Icon(Icons.Filled.Info, contentDescription = null) },
                    headlineContent = { Text(text = stringResource(com.reyaz.core.ui.R.string.about)) },
                    trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                    colors = itemColors,
                    modifier = Modifier.clickable(onClick = onAboutClick)
                )
            }
        }
    }

    if (showLanguages) LanguageDialog(onDismiss = { showLanguages = false })
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 16.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        content = content
    )
}
