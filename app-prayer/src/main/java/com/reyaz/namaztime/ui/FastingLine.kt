package com.reyaz.namaztime.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.reyaz.core.location.leftToRight
import com.reyaz.feature.prayertimes.PrayerDay
import com.reyaz.feature.prayertimes.PrayerIcons
import com.reyaz.namaztime.R
import com.reyaz.namaztime.fasting.FastingState
import com.reyaz.namaztime.fasting.FastingTime
import com.reyaz.namaztime.fasting.on
import java.util.Date
import com.reyaz.feature.prayertimes.R as PrayerR

/** When the fast of [day] begins and ends, side by side. Each half opens its reminder. */
@Composable
fun FastingLine(day: PrayerDay, state: FastingState, formatTime: (Date) -> String, onReminder: (FastingTime) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        FastingTime.entries.forEach { time ->
            val label = stringResource(PrayerR.string.prayer_reminder, time.label())
            val isOn = state.reminderTime(time, day) != null
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .semantics { toggleableState = ToggleableState(isOn) }
                    .clickable(role = Role.Button, onClickLabel = label) { onReminder(time) }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = if (time == FastingTime.SUHOOR) PrayerIcons.Bowl else PrayerIcons.Meal,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.padding(end = 16.dp).size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (time == FastingTime.SUHOOR) stringResource(R.string.suhoor_ends) else time.label(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(leftToRight(formatTime(time.on(day))), style = MaterialTheme.typography.titleMedium)
                }
                ReminderBell(isOn, state.of(time).sound, label)
            }
        }
    }
}
