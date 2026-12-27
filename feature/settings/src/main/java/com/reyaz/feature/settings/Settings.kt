package com.reyaz.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reyaz.core.ui.AppLanguage
import com.reyaz.core.ui.LanguageDialog
import com.reyaz.core.ui.R

/** Colours for settings rows inside a [SettingsSection]. */
@Composable
fun settingsItemColors(): ListItemColors =
    ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer)

/** A titled page that scrolls its [content], usually a list of [SettingsSection]s. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScaffold(
    title: String,
    modifier: Modifier = Modifier,
    /** Extra room around the content, such as for a bar drawn over the screen. */
    contentPadding: PaddingValues = PaddingValues(),
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(text = title, fontWeight = FontWeight.Bold) }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(contentPadding),
            content = content
        )
    }
}

/** A heading over a card of settings rows. */
@Composable
fun SettingsSection(header: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        text = header,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 16.dp)
    )
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        content = content
    )
}

/** Shows the app's language and opens the picker. */
@Composable
fun LanguageSettingItem(colors: ListItemColors = settingsItemColors()) {
    var showLanguages by rememberSaveable { mutableStateOf(false) }
    ListItem(
        headlineContent = { Text(text = stringResource(R.string.language)) },
        supportingContent = {
            Text(
                text = AppLanguage.current()?.nativeName ?: stringResource(R.string.language_system_default),
                color = MaterialTheme.colorScheme.primary
            )
        },
        colors = colors,
        modifier = Modifier.clickable { showLanguages = true }
    )
    if (showLanguages) LanguageDialog(onDismiss = { showLanguages = false })
}

@Composable
fun AboutSettingItem(onClick: () -> Unit, colors: ListItemColors = settingsItemColors()) {
    ListItem(
        leadingContent = { Icon(Icons.Filled.Info, contentDescription = null) },
        headlineContent = { Text(text = stringResource(R.string.about)) },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        colors = colors,
        modifier = Modifier.clickable(onClick = onClick)
    )
}
