package com.reyaz.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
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

/** A settings row of plain text, for apps without cards. It takes its look from the theme. */
@Composable
fun PlainSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    icon: Painter? = null,
    trailing: @Composable () -> Unit = {},
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp, vertical = 10.dp)
    ) {
        if (icon != null) Icon(
            painter = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 20.dp).size(24.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (value != null) Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        trailing()
    }
}

/** The saved place. The row and its button allow, turn on or update the location, whichever is needed. */
@Composable
fun PlainLocationRow(state: LocationUiState, permission: LocationPermissionRequest, onUpdate: () -> Unit, icon: Painter? = null) {
    val status = state.status
    val place = state.location
    val update = {
        when {
            !status.hasPermission -> permission.request()
            !status.isEnabled -> permission.openLocationSettings()
            else -> onUpdate()
        }
    }
    PlainSettingRow(
        title = stringResource(LocationR.string.location),
        value = when {
            !status.hasPermission -> stringResource(LocationR.string.location_permission_required)
            status.isLocating -> stringResource(LocationR.string.finding_location)
            place != null -> stringResource(LocationR.string.location_approximate, formatCoordinates(place.latitude, place.longitude))
            else -> stringResource(LocationR.string.location_not_found)
        },
        icon = icon,
        trailing = {
            // The same size either way, so nothing moves while it updates.
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
                if (status.isLocating) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    IconButton(onClick = update) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringResource(LocationR.string.update_location),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        onClick = update
    )
}

@Composable
fun PlainLanguageRow(icon: Painter? = null) {
    var showLanguages by rememberSaveable { mutableStateOf(false) }
    PlainSettingRow(
        title = stringResource(R.string.language),
        value = AppLanguage.current()?.nativeName ?: stringResource(R.string.language_system_default),
        icon = icon,
        onClick = { showLanguages = true }
    )
    if (showLanguages) LanguageDialog(onDismiss = { showLanguages = false })
}

@Composable
fun PlainRateRow(icon: Painter? = null) {
    val context = LocalContext.current
    PlainSettingRow(stringResource(R.string.rate_app), icon = icon) { context.rateApp() }
}

/** Opens an email to the developer about [appName]. */
@Composable
fun PlainFeedbackRow(appName: String) {
    val context = LocalContext.current
    PlainSettingRow(stringResource(R.string.feedback)) { context.emailDeveloper(Developer.EMAIL, appName) }
}

/** A small link for the end of a screen. Google Play wants the policy to be reachable inside the app. */
@Composable
fun PrivacyPolicyLink(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { context.openLink(Developer.PRIVACY_POLICY_URL) }
            .heightIn(min = 48.dp)
    ) {
        Text(
            text = stringResource(R.string.privacy_policy),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
