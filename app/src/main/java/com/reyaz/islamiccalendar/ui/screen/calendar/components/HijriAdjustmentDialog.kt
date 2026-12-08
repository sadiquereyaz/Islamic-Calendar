package com.reyaz.islamiccalendar.ui.screen.calendar.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

private val ADJUSTMENT_OPTIONS = listOf(-2, -1, 0, 1, 2)

/** Lets the user shift Hijri dates by -2 to +2 days to match local moon sighting. */
@Composable
fun HijriAdjustmentDialog(
    currentAdjustment: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by rememberSaveable { mutableIntStateOf(currentAdjustment) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hijri date adjustment") },
        text = {
            Column {
                Text(
                    text = "Shift Hijri dates if your local moon sighting differs from the calendar.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Column(Modifier.selectableGroup()) {
                    ADJUSTMENT_OPTIONS.forEach { days ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = selected == days,
                                    onClick = { selected = days },
                                    role = Role.RadioButton
                                )
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(selected = selected == days, onClick = null)
                            Text(
                                text = adjustmentLabel(days),
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selected) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun adjustmentLabel(days: Int): String = when {
    days == 0 -> "No adjustment"
    days == 1 -> "+1 day"
    days == -1 -> "-1 day"
    days > 0 -> "+$days days"
    else -> "$days days"
}
