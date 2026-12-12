package com.reyaz.islamiccalendar.ui.screen.prayer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reyaz.islamiccalendar.R
import com.reyaz.islamiccalendar.data.prayer.PrayerTimesCalculator
import com.reyaz.islamiccalendar.data.prayer.PrayerWindow
import com.reyaz.islamiccalendar.ui.screen.calendar.GregorianDay
import com.reyaz.islamiccalendar.ui.screen.calendar.components.CustomCardContainer
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Date

private const val CLOCK_TICK_MILLIS = 30_000L

/** Prayer times for the day selected in the calendar, or what is needed to show them. */
@Composable
fun PrayerTimesSection(
    date: GregorianDay?,
    state: PrayerUiState,
    permission: LocationPermissionRequest,
    onRetryLocation: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    CustomCardContainer(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp)
        ) {
            Text(
                text = stringResource(R.string.prayer_times),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.prayer_time_settings),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        HorizontalDivider()

        val config = state.config
        val savedLocation = config?.location
        when {
            config == null || date == null -> Unit
            state.location.hasPermission && savedLocation != null -> {
                val windows = remember(date, config) {
                    PrayerTimesCalculator.windows(
                        year = date.year,
                        month = date.month,
                        day = date.day,
                        latitude = savedLocation.latitude,
                        longitude = savedLocation.longitude,
                        method = config.resolvedMethod,
                        madhab = config.resolvedMadhab
                    )
                }
                PrayerList(windows = windows, isToday = date.isToday())
            }

            else -> LocationStateMessage(state.location, permission, onRetryLocation)
        }
    }
}

/** Says why there is no location yet and offers the way to get one. */
@Composable
fun LocationStateMessage(
    location: LocationStatus,
    permission: LocationPermissionRequest,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        !location.hasPermission -> Message(
            title = stringResource(R.string.location_permission_required),
            body = stringResource(
                if (permission.mustUseSettings) R.string.location_permission_denied else R.string.location_permission_reason
            ),
            action = stringResource(if (permission.mustUseSettings) R.string.open_settings else R.string.allow_location),
            onClick = permission::request,
            modifier = modifier
        )

        location.isLocating -> Column(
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

        !location.isEnabled -> Message(
            title = stringResource(R.string.location_off),
            body = stringResource(R.string.location_off_reason),
            action = stringResource(R.string.turn_on_location),
            onClick = permission::openLocationSettings,
            modifier = modifier
        )

        else -> Message(
            title = stringResource(R.string.location_not_found),
            body = stringResource(R.string.location_off_reason),
            action = stringResource(R.string.retry),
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

@Composable
private fun PrayerList(windows: List<PrayerWindow>, isToday: Boolean) {
    val formatTime = rememberTimeFormatter()
    val now by produceState(initialValue = Date(), isToday) {
        while (isToday) {
            delay(CLOCK_TICK_MILLIS)
            value = Date()
        }
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        windows.forEach { window ->
            PrayerRow(
                window = window,
                isCurrent = isToday && now in window,
                formatTime = formatTime
            )
        }
    }
}

@Composable
private fun PrayerRow(window: PrayerWindow, isCurrent: Boolean, formatTime: (Date) -> String) {
    val colors = MaterialTheme.colorScheme
    val contentColor = when {
        isCurrent -> colors.onPrimaryContainer
        window.isForbidden -> colors.onSurfaceVariant
        else -> colors.onSurface
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isCurrent) colors.primaryContainer else colors.surfaceContainer)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = window.slot.label(),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (window.isForbidden) FontWeight.Normal else FontWeight.Medium,
                    color = contentColor
                )
                if (isCurrent) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.prayer_now),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.primary)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            if (window.isForbidden) {
                Text(
                    text = stringResource(R.string.prayer_forbidden),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.error
                )
            }
        }
        Text(
            text = leftToRight("${formatTime(window.start)} – ${formatTime(window.end)}"),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor
        )
    }
}

private fun GregorianDay.isToday(): Boolean {
    val today = Calendar.getInstance()
    return today.get(Calendar.YEAR) == year &&
        today.get(Calendar.MONTH) + 1 == month &&
        today.get(Calendar.DAY_OF_MONTH) == day
}
