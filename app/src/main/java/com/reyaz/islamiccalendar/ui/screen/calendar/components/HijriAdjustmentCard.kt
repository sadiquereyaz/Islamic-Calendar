package com.reyaz.islamiccalendar.ui.screen.calendar.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val ADJUSTMENT_OPTIONS = listOf(-2, -1, 0, 1, 2)

/** Lets the user shift Hijri dates by -2 to +2 days to match local moon sighting. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HijriAdjustmentCard(
    currentAdjustment: Int,
    enabled: Boolean,
    onAdjustmentChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    CustomCardContainer(modifier = modifier) {
        Text(
            text = "Adjust for local moon sighting (days)",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            ADJUSTMENT_OPTIONS.forEachIndexed { index, days ->
                SegmentedButton(
                    selected = days == currentAdjustment,
                    onClick = { onAdjustmentChange(days) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index, ADJUSTMENT_OPTIONS.size),
                    icon = {}
                ) {
                    Text(
                        text = if (days > 0) "+$days" else "$days",
                        modifier = Modifier.semantics {
                            contentDescription = adjustmentLabel(days)
                        }
                    )
                }
            }
        }
    }
}

internal fun adjustmentLabel(days: Int): String = when {
    days == 0 -> "No adjustment"
    days == 1 -> "+1 day"
    days == -1 -> "-1 day"
    days > 0 -> "+$days days"
    else -> "$days days"
}
