package com.reyaz.islamiccalendar.ui.screen.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.reyaz.islamiccalendar.ui.components.IslamicCalendarTopAppBar
import com.reyaz.islamiccalendar.ui.screen.calendar.components.CalendarContent
import com.reyaz.islamiccalendar.ui.screen.calendar.components.HijriAdjustmentDialog
import com.reyaz.islamiccalendar.ui.screen.calendar.components.HolidayContent

@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    onCellClick: (Int) -> Unit,
    uiState: CalendarUiState,
    onNavigateClick: (Int) -> Unit,
    onTodayClick: () -> Unit,
    retry: () -> Unit,
    hijriAdjustment: Int = 0,
    onHijriAdjustmentChange: (Int) -> Unit = {}
) {
    var showAdjustmentDialog by rememberSaveable { mutableStateOf(false) }
    if (showAdjustmentDialog) {
        HijriAdjustmentDialog(
            currentAdjustment = hijriAdjustment,
            onConfirm = { days ->
                showAdjustmentDialog = false
                onHijriAdjustmentChange(days)
            },
            onDismiss = { showAdjustmentDialog = false }
        )
    }

    val lastTitle = rememberSaveable { mutableStateOf("Islamic Calendar") }
    val lastSubtitle = rememberSaveable { mutableStateOf<String?>(null) }

    if (uiState is CalendarUiState.Success) {
        lastTitle.value = uiState.currCalHijriMonthYear
        lastSubtitle.value = uiState.selectedGregorianDate
    }

    val title = lastTitle.value
    val subtitle = lastSubtitle.value

    // Today is only in the grid when the current Hijri month is on screen, so a missing
    // index means the user has swiped to another month.
    val showTodayButton =
        uiState is CalendarUiState.Success && uiState.data.currentHijriMonthDayIndex == null

    Scaffold(
        modifier = modifier.pointerInput(Unit) {
            detectHorizontalDragGestures { change, dragAmount ->
                change.consume()
                if (dragAmount > 50) {
                    // Swiped right, go to previous month
                    onNavigateClick(-1)
                } else if (dragAmount < -50) {
                    // Swiped left, go to next month
                    onNavigateClick(1)
                }
            }
        },
        topBar = {
            IslamicCalendarTopAppBar(
                title = title,
                subtitle = subtitle,
                isEnabled = uiState is CalendarUiState.Success,
                changeMonth = onNavigateClick,
                onSettingsClick = { showAdjustmentDialog = true }
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showTodayButton,
                enter = scaleIn(),
                exit = scaleOut()
            ) {
                ExtendedFloatingActionButton(
                    onClick = onTodayClick,
                    icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                    text = { Text(text = "Today") }
                )
            }
        },
    ) { innerPadding ->
        when (uiState) {
            is CalendarUiState.Loading -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    CircularProgressIndicator(modifier = Modifier
                        .size(32.dp)
                        .padding())
                    Text(text = "Loading...", modifier = Modifier.padding(top = 16.dp))
                }
            }

            is CalendarUiState.Success -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    CalendarContent(
                        modifier = Modifier,
                        uiState = uiState,
                        onCellClick = onCellClick
                    )
                    uiState.selectedHolidayList?.isNotEmpty()?.let {
                        AnimatedVisibility(it) {
                            HolidayContent(
                                modifier = Modifier,
                                holidayList = uiState.selectedHolidayList
                            )
                        }
                    }
                }
            }

            is CalendarUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = uiState.message,
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = { retry() }
                    ) {
                        Text(text = "Retry")
                    }
                }
            }
        }
    }
}
