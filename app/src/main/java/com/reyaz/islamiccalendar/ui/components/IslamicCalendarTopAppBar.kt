package com.reyaz.islamiccalendar.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicCalendarTopAppBar(
    title: String,
    subtitle: String?,
    monthOrdinal: Int,
    hijriAdjustment: Int,
    onHijriAdjustmentChange: (Int) -> Unit
) {
    TopAppBar(
        title = {
            AnimatedMonthTitle(title = title, subtitle = subtitle, monthOrdinal = monthOrdinal)
        },
        actions = {
            HijriAdjustmentMenu(
                currentAdjustment = hijriAdjustment,
                onAdjustmentChange = onHijriAdjustmentChange,
                modifier = Modifier.padding(end = 16.dp)
            )
        }
    )
}
