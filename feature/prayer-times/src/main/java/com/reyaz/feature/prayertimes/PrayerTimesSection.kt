package com.reyaz.feature.prayertimes

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reyaz.core.location.LocationPermissionRequest
import com.reyaz.core.location.LocationStateMessage
import com.reyaz.core.location.LocationUiState
import com.reyaz.core.location.leftToRight
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Date

private const val CLOCK_TICK_MILLIS = 30_000L

/** A Gregorian date. [month] is 1 for January. */
data class PrayerDate(val year: Int, val month: Int, val day: Int)

/**
 * A card with the prayer times of [date], or what is needed to show them.
 * [onOpenSettings], when given, adds a settings button to the heading.
 */
@Composable
fun PrayerTimesSection(
    date: PrayerDate?,
    settings: PrayerSettingsState?,
    location: LocationUiState,
    permission: LocationPermissionRequest,
    onRetryLocation: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp)
                .then(if (onOpenSettings == null) Modifier.padding(vertical = 14.dp) else Modifier)
        ) {
            Text(
                text = stringResource(R.string.prayer_times),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (onOpenSettings != null) {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.prayer_time_settings),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        HorizontalDivider()

        val place = location.location
        when {
            settings == null || date == null -> Unit
            place != null -> {
                val windows = remember(date, settings, place) {
                    PrayerTimesCalculator.windows(
                        year = date.year,
                        month = date.month,
                        day = date.day,
                        latitude = place.latitude,
                        longitude = place.longitude,
                        method = settings.resolvedMethod,
                        madhab = settings.resolvedMadhab
                    )
                }
                PrayerList(windows = windows, isToday = date.isToday())
            }

            else -> LocationStateMessage(location, permission, onRetryLocation)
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

private fun PrayerDate.isToday(): Boolean {
    val today = Calendar.getInstance()
    return today.get(Calendar.YEAR) == year &&
        today.get(Calendar.MONTH) + 1 == month &&
        today.get(Calendar.DAY_OF_MONTH) == day
}
