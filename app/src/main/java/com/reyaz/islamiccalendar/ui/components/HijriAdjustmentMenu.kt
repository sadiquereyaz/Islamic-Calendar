package com.reyaz.islamiccalendar.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val ADJUSTMENT_OPTIONS = listOf(-2, -1, 0, 1, 2)

/**
 * Top bar control to shift Hijri dates by -2 to +2 days to match local moon sighting.
 * Shows the active adjustment, highlighted, when there is one.
 */
@Composable
fun HijriAdjustmentMenu(
    currentAdjustment: Int,
    onAdjustmentChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val isAdjusted = currentAdjustment != 0

    Box(modifier = modifier) {
        AssistChip(
            onClick = { expanded = true },
            label = {
                Text(
                    text = if (isAdjusted) adjustmentLabel(currentAdjustment) else "Adjust",
                    modifier = Modifier.semantics {
                        contentDescription =
                            "Hijri date adjustment: ${adjustmentLabel(currentAdjustment)}"
                    }
                )
            },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = if (isAdjusted) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    Color.Transparent
                }
            )
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Text(
                text = "Match local moon sighting",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
            ADJUSTMENT_OPTIONS.forEach { days ->
                val isSelected = days == currentAdjustment
                DropdownMenuItem(
                    text = { Text(text = adjustmentLabel(days)) },
                    onClick = {
                        expanded = false
                        onAdjustmentChange(days)
                    },
                    trailingIcon = {
                        if (isSelected) Icon(Icons.Filled.Check, contentDescription = null)
                    },
                    modifier = Modifier.semantics { selected = isSelected }
                )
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
