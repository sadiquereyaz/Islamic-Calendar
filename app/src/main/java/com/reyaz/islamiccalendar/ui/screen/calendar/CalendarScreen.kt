package com.reyaz.islamiccalendar.ui.screen.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.reyaz.islamiccalendar.ui.components.IslamicCalendarTopAppBar
import com.reyaz.islamiccalendar.ui.screen.calendar.components.CalendarContent
import com.reyaz.islamiccalendar.ui.screen.calendar.components.HijriAdjustmentCard
import com.reyaz.islamiccalendar.ui.screen.calendar.components.HolidayContent
import com.reyaz.islamiccalendar.ui.screen.calendar.components.SwipeHintOverlay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** How far a horizontal drag must travel to change the month. */
private val SWIPE_THRESHOLD = 56.dp

/** Keeps the adjustment card from jumping to the top while there is no calendar to show. */
private val PLACEHOLDER_MIN_HEIGHT = 400.dp

@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    onCellClick: (Int) -> Unit,
    uiState: CalendarUiState,
    onNavigateClick: (Int) -> Unit,
    onTodayClick: () -> Unit,
    retry: () -> Unit,
    hijriAdjustment: Int = 0,
    onHijriAdjustmentChange: (Int) -> Unit = {},
    showSwipeHint: Boolean = false,
    onSwipeHintDismiss: () -> Unit = {},
    messages: Flow<String> = emptyFlow()
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(messages) {
        messages.collect { snackbarHostState.showSnackbar(it) }
    }

    val lastTitle = rememberSaveable { mutableStateOf("Islamic Calendar") }
    val lastSubtitle = rememberSaveable { mutableStateOf<String?>(null) }

    if (uiState is CalendarUiState.Success) {
        lastTitle.value = uiState.currCalHijriMonthYear
        lastSubtitle.value = uiState.selectedGregorianDate
    }

    // Wait for a calendar, so there is something to swipe.
    val isSwipeHintVisible = showSwipeHint && uiState is CalendarUiState.Success

    val onSwipe by rememberUpdatedState { changeBy: Int ->
        if (isSwipeHintVisible) onSwipeHintDismiss()
        onNavigateClick(changeBy)
    }

    Box(
        modifier = modifier.pointerInput(Unit) {
            var dragged = 0f
            detectHorizontalDragGestures(
                onDragStart = { dragged = 0f },
                onDragEnd = {
                    val threshold = SWIPE_THRESHOLD.toPx()
                    if (dragged > threshold) {
                        // Swiped right, go to previous month
                        onSwipe(-1)
                    } else if (dragged < -threshold) {
                        // Swiped left, go to next month
                        onSwipe(1)
                    }
                }
            ) { change, dragAmount ->
                change.consume()
                dragged += dragAmount
            }
        }
    ) {
        Scaffold(
            topBar = {
                IslamicCalendarTopAppBar(
                    title = lastTitle.value,
                    subtitle = lastSubtitle.value,
                    hijriAdjustment = hijriAdjustment
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(innerPadding)
            ) {
                when (uiState) {
                    is CalendarUiState.Loading -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = PLACEHOLDER_MIN_HEIGHT)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(32.dp))
                            Text(text = "Loading...", modifier = Modifier.padding(top = 16.dp))
                        }
                    }

                    is CalendarUiState.Success -> {
                        CalendarContent(
                            uiState = uiState,
                            onCellClick = onCellClick,
                            changeMonth = onNavigateClick,
                            onTodayClick = onTodayClick
                        )
                    }

                    is CalendarUiState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = PLACEHOLDER_MIN_HEIGHT)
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

                HijriAdjustmentCard(
                    currentAdjustment = hijriAdjustment,
                    enabled = uiState !is CalendarUiState.Loading,
                    onAdjustmentChange = onHijriAdjustmentChange
                )

                val holidays = (uiState as? CalendarUiState.Success)?.selectedHolidayList
                if (!holidays.isNullOrEmpty()) {
                    HolidayContent(modifier = Modifier, holidayList = holidays)
                }
            }
        }

        AnimatedVisibility(
            visible = isSwipeHintVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SwipeHintOverlay(onDismiss = onSwipeHintDismiss)
        }
    }
}
