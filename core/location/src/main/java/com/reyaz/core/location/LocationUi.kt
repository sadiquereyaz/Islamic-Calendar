package com.reyaz.core.location

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.abs

/** Says why there is no location yet and offers the way to get one. */
@Composable
fun LocationStateMessage(
    state: LocationUiState,
    permission: LocationPermissionRequest,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = state.status
    when {
        !status.hasPermission -> Message(
            title = stringResource(R.string.location_permission_required),
            body = stringResource(
                if (permission.mustUseSettings) R.string.location_permission_denied else R.string.location_permission_reason
            ),
            action = stringResource(if (permission.mustUseSettings) R.string.open_settings else R.string.allow_location),
            onClick = permission::request,
            modifier = modifier
        )

        status.isLocating -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(28.dp))
            Text(
                text = stringResource(R.string.finding_location),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        !status.isEnabled -> Message(
            title = stringResource(R.string.location_off),
            body = stringResource(R.string.location_off_reason),
            action = stringResource(R.string.turn_on_location),
            onClick = permission::openLocationSettings,
            modifier = modifier
        )

        else -> Message(
            title = stringResource(R.string.location_not_found),
            body = stringResource(R.string.location_off_reason),
            action = stringResource(R.string.location_retry),
            onClick = onRetry,
            modifier = modifier
        )
    }
}

/** A tappable explanation with one action. Tapping anywhere does the same as the button. */
@Composable
private fun Message(title: String, body: String, action: String, onClick: () -> Unit, modifier: Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
        FilledTonalButton(onClick = onClick, modifier = Modifier.padding(top = 12.dp)) {
            Text(text = action)
        }
    }
}

/** A settings row with the saved place and a button to allow or update it. */
@Composable
fun LocationSettingItem(
    state: LocationUiState,
    permission: LocationPermissionRequest,
    onUpdate: () -> Unit,
    colors: ListItemColors = ListItemDefaults.colors()
) {
    val saved = state.location
    val status = state.status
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

                status.isLocating -> CircularProgressIndicator(
                    modifier = Modifier.padding(8.dp).size(24.dp),
                    strokeWidth = 2.dp
                )

                else -> IconButton(onClick = if (status.isEnabled) onUpdate else permission::openLocationSettings) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.update_location))
                }
            }
        },
        colors = colors
    )
}

/** For example "28.61° N, 77.21° E". */
fun formatCoordinates(latitude: Double, longitude: Double): String {
    fun part(value: Double, positive: Char, negative: Char) =
        String.format(Locale.ROOT, "%.2f° %c", abs(value), if (value >= 0) positive else negative)
    return leftToRight("${part(latitude, 'N', 'S')}, ${part(longitude, 'E', 'W')}")
}
