package com.reyaz.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.reyaz.core.location.LocationPermissionRequest
import com.reyaz.core.location.LocationUiState
import com.reyaz.core.location.formatCoordinates
import com.reyaz.core.ui.AppLanguage
import com.reyaz.core.ui.Developer
import com.reyaz.core.ui.LanguageDialog
import com.reyaz.core.ui.R
import com.reyaz.core.ui.emailDeveloper
import com.reyaz.core.ui.openLink
import com.reyaz.core.ui.rateApp
import com.reyaz.core.location.R as LocationR

/** A settings row of plain text, for apps without cards or icons. It takes its look from the theme. */
@Composable
fun PlainSettingRow(title: String, modifier: Modifier = Modifier, value: String? = null, onClick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp, vertical = 10.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        if (value != null) Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** The saved place. Tapping allows, turns on or updates the location, whichever is needed. */
@Composable
fun PlainLocationRow(state: LocationUiState, permission: LocationPermissionRequest, onUpdate: () -> Unit) {
    val status = state.status
    val place = state.location
    PlainSettingRow(
        title = stringResource(LocationR.string.location),
        value = when {
            !status.hasPermission -> stringResource(LocationR.string.location_permission_required)
            status.isLocating -> stringResource(LocationR.string.finding_location)
            place != null -> stringResource(LocationR.string.location_approximate, formatCoordinates(place.latitude, place.longitude))
            else -> stringResource(LocationR.string.location_not_found)
        },
        onClick = {
            when {
                !status.hasPermission -> permission.request()
                !status.isEnabled -> permission.openLocationSettings()
                else -> onUpdate()
            }
        }
    )
}

@Composable
fun PlainLanguageRow() {
    var showLanguages by rememberSaveable { mutableStateOf(false) }
    PlainSettingRow(
        title = stringResource(R.string.language),
        value = AppLanguage.current()?.nativeName ?: stringResource(R.string.language_system_default),
        onClick = { showLanguages = true }
    )
    if (showLanguages) LanguageDialog(onDismiss = { showLanguages = false })
}

/** Rating, feedback by email and the privacy policy. */
@Composable
fun PlainAppRows(appName: String) {
    val context = LocalContext.current
    PlainSettingRow(stringResource(R.string.rate_app)) { context.rateApp() }
    PlainSettingRow(stringResource(R.string.feedback)) { context.emailDeveloper(Developer.EMAIL, appName) }
    PlainSettingRow(stringResource(R.string.privacy_policy)) { context.openLink(Developer.PRIVACY_POLICY_URL) }
}
