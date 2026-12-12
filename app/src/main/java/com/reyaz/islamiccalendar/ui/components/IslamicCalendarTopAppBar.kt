package com.reyaz.islamiccalendar.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicCalendarTopAppBar(
    title: String,
    subtitle: String?,
    hijriAdjustment: Int,
    onHijriAdjustmentChange: (Int) -> Unit
) {
    TopAppBar(
        title = {
            Column {
                Text(text = title, fontWeight = FontWeight.Bold)
                subtitle?.let { Text(text = it, fontSize = 16.sp) }
            }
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
