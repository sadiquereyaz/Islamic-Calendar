package com.reyaz.islamiccalendar.ui.screen.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reyaz.islamiccalendar.R
import com.reyaz.islamiccalendar.ui.navigation.FloatingNavBarSpace
import com.reyaz.islamiccalendar.data.prayer.AsrMadhab
import com.reyaz.islamiccalendar.data.prayer.PrayerMethod
import com.reyaz.islamiccalendar.ui.components.signedDays
import com.reyaz.islamiccalendar.ui.language.AppLanguage
import com.reyaz.islamiccalendar.ui.language.LanguageDialog
import com.reyaz.islamiccalendar.ui.screen.prayer.LocationPermissionRequest
import com.reyaz.islamiccalendar.ui.screen.prayer.PrayerUiState
import com.reyaz.islamiccalendar.ui.screen.prayer.label
import com.reyaz.islamiccalendar.ui.screen.prayer.leftToRight
import java.util.Locale
import kotlin.math.abs

private val ADJUSTMENT_OPTIONS = listOf(-2, -1, 0, 1, 2)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prayerState: PrayerUiState,
    permission: LocationPermissionRequest,
    onMethodChange: (PrayerMethod) -> Unit,
    onMadhabChange: (AsrMadhab) -> Unit,
    onUpdateLocation: () -> Unit,
    hijriAdjustment: Int,
    onHijriAdjustmentChange: (Int) -> Unit,
    onAboutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    val config = prayerState.config

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(text = stringResource(R.string.settings), fontWeight = FontWeight.Bold) }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(bottom = FloatingNavBarSpace)
        ) {
            SectionHeader(stringResource(R.string.settings_section_prayer))
            SettingsCard {
                if (config != null) {
                    SettingRow(
                        title = stringResource(R.string.asr_madhab),
                        summary = config.madhab.label(config.resolvedMadhab),
                        onClick = { dialog = SettingsDialog.MADHAB }
                    )
                    HorizontalDivider()
                    SettingRow(
                        title = stringResource(R.string.calculation_method),
                        summary = config.method.label(config.resolvedMethod),
                        onClick = { dialog = SettingsDialog.METHOD }
                    )
                    HorizontalDivider()
                }
                LocationRow(prayerState, permission, onUpdateLocation)
            }

            SectionHeader(stringResource(R.string.settings_section_hijri))
            SettingsCard {
                ListItem(
                    leadingContent = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                    headlineContent = { Text(text = stringResource(R.string.hijri_adjustment_title)) },
                    supportingContent = { Text(text = stringResource(R.string.hijri_adjustment_explanation)) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    ADJUSTMENT_OPTIONS.forEachIndexed { index, days ->
                        SegmentedButton(
                            selected = days == hijriAdjustment,
                            onClick = { onHijriAdjustmentChange(days) },
                            shape = SegmentedButtonDefaults.itemShape(index, ADJUSTMENT_OPTIONS.size),
                            icon = {},
                            label = { Text(text = leftToRight(if (days == 0) "0" else signedDays(days))) }
                        )
                    }
                }
            }

            SectionHeader(stringResource(R.string.settings_section_general))
            SettingsCard {
                SettingRow(
                    title = stringResource(R.string.language),
                    summary = AppLanguage.current()?.nativeName ?: stringResource(R.string.language_system_default),
                    onClick = { dialog = SettingsDialog.LANGUAGE }
                )
                HorizontalDivider()
                ListItem(
                    leadingContent = { Icon(Icons.Filled.Info, contentDescription = null) },
                    headlineContent = { Text(text = stringResource(R.string.about)) },
                    trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.clickable(onClick = onAboutClick)
                )
            }
        }
    }

    when (dialog) {
        SettingsDialog.MADHAB -> if (config != null) ChoiceDialog(
            title = stringResource(R.string.asr_madhab),
            options = AsrMadhab.entries,
            selected = config.madhab,
            label = { it.label(config.resolvedMadhab) },
            detail = {
                when (it) {
                    AsrMadhab.AUTO -> null
                    AsrMadhab.HANAFI -> stringResource(R.string.madhab_hanafi_detail)
                    AsrMadhab.SHAFI -> stringResource(R.string.madhab_shafi_detail)
                }
            },
            onSelect = onMadhabChange,
            onDismiss = { dialog = null }
        )

        SettingsDialog.METHOD -> if (config != null) ChoiceDialog(
            title = stringResource(R.string.calculation_method),
            options = PrayerMethod.entries,
            selected = config.method,
            label = { it.label(config.resolvedMethod) },
            detail = { null },
            onSelect = onMethodChange,
            onDismiss = { dialog = null }
        )

        SettingsDialog.LANGUAGE -> LanguageDialog(onDismiss = { dialog = null })
        null -> Unit
    }
}

private enum class SettingsDialog { MADHAB, METHOD, LANGUAGE }

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 16.dp, bottom = 0.dp)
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

@Composable
private fun SettingRow(title: String, summary: String, onClick: () -> Unit, icon: ImageVector? = null) {
    ListItem(
        leadingContent = icon?.let { { Icon(it, contentDescription = null) } },
        headlineContent = { Text(text = title) },
        supportingContent = { Text(text = summary, color = MaterialTheme.colorScheme.primary) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun LocationRow(
    state: PrayerUiState,
    permission: LocationPermissionRequest,
    onUpdateLocation: () -> Unit
) {
    val saved = state.config?.location
    val status = state.location
    ListItem(
        leadingContent = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
        headlineContent = { Text(text = stringResource(R.string.location)) },
        supportingContent = {
            Text(
                text = when {
                    !status.hasPermission -> stringResource(R.string.location_permission_required)
                    saved != null -> stringResource(R.string.location_approximate, formatCoordinates(saved.latitude, saved.longitude))
                    status.isLocating -> stringResource(R.string.finding_location)
                    else -> stringResource(R.string.location_not_found)
                }
            )
        },
        trailingContent = {
            when {
                !status.hasPermission -> FilledTonalButton(onClick = permission::request) {
                    Text(text = stringResource(if (permission.mustUseSettings) R.string.open_settings else R.string.allow))
                }

                status.isLocating -> CircularProgressIndicator(modifier = Modifier.padding(8.dp).size(24.dp), strokeWidth = 2.dp)

                else -> IconButton(onClick = if (status.isEnabled) onUpdateLocation else permission::openLocationSettings) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.update_location))
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    )
}

/** For example "28.61° N, 77.21° E". */
private fun formatCoordinates(latitude: Double, longitude: Double): String {
    fun part(value: Double, positive: Char, negative: Char) =
        String.format(Locale.ROOT, "%.2f° %c", abs(value), if (value >= 0) positive else negative)
    return leftToRight("${part(latitude, 'N', 'S')}, ${part(longitude, 'E', 'W')}")
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    detail: @Composable (T) -> String?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column(
                modifier = Modifier
                    .selectableGroup()
                    .verticalScroll(rememberScrollState())
            ) {
                options.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = option == selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    onSelect(option)
                                }
                            )
                            .padding(vertical = 8.dp)
                    ) {
                        RadioButton(selected = option == selected, onClick = null)
                        Column {
                            Text(text = label(option), style = MaterialTheme.typography.bodyLarge)
                            detail(option)?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.cancel)) }
        }
    )
}
