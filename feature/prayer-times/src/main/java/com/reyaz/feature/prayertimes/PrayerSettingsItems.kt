package com.reyaz.feature.prayertimes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Settings rows for the Asr madhab and the calculation method, with a divider between them. */
@Composable
fun PrayerSettingsItems(
    settings: PrayerSettingsState,
    onMadhabChange: (AsrMadhab) -> Unit,
    onMethodChange: (PrayerMethod) -> Unit,
    colors: ListItemColors = ListItemDefaults.colors()
) = PrayerSettingRows(settings, onMadhabChange, onMethodChange) { item, title, summary, onClick ->
    if (item == PrayerSettingItem.METHOD) HorizontalDivider()
    SettingRow(title = title, summary = summary, colors = colors, onClick = onClick)
}

enum class PrayerSettingItem { MADHAB, METHOD }

/** The same settings, with every [row] drawn by the app. */
@Composable
fun PrayerSettingRows(
    settings: PrayerSettingsState,
    onMadhabChange: (AsrMadhab) -> Unit,
    onMethodChange: (PrayerMethod) -> Unit,
    row: @Composable (item: PrayerSettingItem, title: String, summary: String, onClick: () -> Unit) -> Unit
) {
    var showMadhab by rememberSaveable { mutableStateOf(false) }
    var showMethod by rememberSaveable { mutableStateOf(false) }

    row(PrayerSettingItem.MADHAB, stringResource(R.string.asr_madhab), settings.madhab.label(settings.resolvedMadhab)) { showMadhab = true }
    row(PrayerSettingItem.METHOD, stringResource(R.string.calculation_method), settings.method.label(settings.resolvedMethod)) { showMethod = true }

    if (showMadhab) ChoiceDialog(
        title = stringResource(R.string.asr_madhab),
        options = AsrMadhab.entries,
        selected = settings.madhab,
        label = { it.label(settings.resolvedMadhab) },
        detail = {
            when (it) {
                AsrMadhab.AUTO -> null
                AsrMadhab.HANAFI -> stringResource(R.string.madhab_hanafi_detail)
                AsrMadhab.SHAFI -> stringResource(R.string.madhab_shafi_detail)
            }
        },
        onSelect = onMadhabChange,
        onDismiss = { showMadhab = false }
    )
    if (showMethod) ChoiceDialog(
        title = stringResource(R.string.calculation_method),
        options = PrayerMethod.entries,
        selected = settings.method,
        label = { it.label(settings.resolvedMethod) },
        detail = { null },
        onSelect = onMethodChange,
        onDismiss = { showMethod = false }
    )
}

@Composable
private fun SettingRow(title: String, summary: String, colors: ListItemColors, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(text = title) },
        supportingContent = { Text(text = summary, color = MaterialTheme.colorScheme.primary) },
        colors = colors,
        modifier = Modifier.clickable(onClick = onClick)
    )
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
            TextButton(onClick = onDismiss) { Text(text = stringResource(android.R.string.cancel)) }
        }
    )
}
