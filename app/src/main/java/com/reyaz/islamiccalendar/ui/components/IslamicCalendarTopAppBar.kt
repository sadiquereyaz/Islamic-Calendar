package com.reyaz.islamiccalendar.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicCalendarTopAppBar(
    title: @Composable () -> Unit,
    hijriAdjustment: Int,
    onHijriAdjustmentChange: (Int) -> Unit,
    onShareMonth: (() -> Unit)?,
    onAboutClick: () -> Unit
) {
    TopAppBar(
        title = title,
        actions = {
            HijriAdjustmentMenu(
                currentAdjustment = hijriAdjustment,
                onAdjustmentChange = onHijriAdjustmentChange
            )
            MoreOptionsMenu(onShareMonth = onShareMonth, onAboutClick = onAboutClick)
        }
    )
}
