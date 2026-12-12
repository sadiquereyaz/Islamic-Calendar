package com.reyaz.islamiccalendar.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reyaz.islamiccalendar.ui.screen.calendar.components.adjustmentLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicCalendarTopAppBar(
    title: String,
    subtitle: String?,
    hijriAdjustment: Int
) {
    TopAppBar(
        title = {
            Column {
                Text(text = title, fontWeight = FontWeight.Bold)
                subtitle?.let { Text(text = it, fontSize = 16.sp) }
            }
        },
        actions = {
            if (hijriAdjustment != 0) {
                val label = adjustmentLabel(hijriAdjustment)
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .padding(end = 16.dp)
                        .semantics { contentDescription = "Hijri date adjusted by $label" }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    )
}
