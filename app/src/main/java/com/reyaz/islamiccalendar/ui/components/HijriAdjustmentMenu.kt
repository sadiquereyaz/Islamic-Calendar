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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.reyaz.islamiccalendar.R
import kotlin.math.abs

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
    val currentLabel = adjustmentLabel(currentAdjustment)
    val description = stringResource(R.string.hijri_adjustment_description, currentLabel)

    Box(modifier = modifier) {
        AssistChip(
            onClick = { expanded = true },
            label = {
                Text(
                    text = if (isAdjusted) currentLabel else stringResource(R.string.adjust),
                    modifier = Modifier.semantics { contentDescription = description }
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
                text = stringResource(R.string.match_local_moon_sighting),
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

@Composable
private fun adjustmentLabel(days: Int): String =
    if (days == 0) {
        stringResource(R.string.no_adjustment)
    } else {
        pluralStringResource(R.plurals.adjustment_days, abs(days), signedDays(days))
    }

/** "+2" or "-1". Built here, not by the formatter, so digits stay as they are on the calendar. */
internal fun signedDays(days: Int): String = if (days > 0) "+$days" else "$days"

