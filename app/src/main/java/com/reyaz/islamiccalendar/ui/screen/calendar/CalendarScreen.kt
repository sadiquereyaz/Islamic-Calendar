package com.reyaz.islamiccalendar.ui.screen.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import com.reyaz.islamiccalendar.ui.navigation.FloatingNavBarSpace
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.reyaz.islamiccalendar.R
import com.reyaz.islamiccalendar.domain.model.CalDate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reyaz.islamiccalendar.ui.components.IslamicCalendarTopAppBar
import com.reyaz.islamiccalendar.ui.share.rememberMonthSnapshot
import com.reyaz.islamiccalendar.ui.share.shareMonth
import com.reyaz.islamiccalendar.ui.screen.calendar.components.CalendarContent
import com.reyaz.islamiccalendar.ui.screen.calendar.components.HolidayContent
import com.reyaz.islamiccalendar.ui.screen.calendar.components.MONTH_PAGE_COUNT
import com.reyaz.islamiccalendar.ui.screen.calendar.components.MonthPagerTitle
import com.reyaz.islamiccalendar.ui.screen.calendar.components.SHOW_HOLIDAYS
import com.reyaz.islamiccalendar.ui.screen.calendar.components.SwipeHintOverlay
import com.reyaz.islamiccalendar.ui.screen.calendar.components.isCentredOn
import com.reyaz.islamiccalendar.ui.screen.calendar.components.monthDrag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Keeps the loading and error content near the middle of the screen. */
private val PLACEHOLDER_MIN_HEIGHT = 400.dp

@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    uiState: CalendarUiState,
    scrollToMonth: Flow<Int>,
    onCellClick: (month: Int, cellIndex: Int) -> Unit,
    onMonthVisible: (Int) -> Unit,
    onMonthSettled: (Int) -> Unit,
    onRetryMonth: (Int) -> Unit,
    onTodayClick: () -> Unit,
    retry: () -> Unit,
    hijriAdjustment: Int = 0,
    onHijriAdjustmentChange: (Int) -> Unit = {},
    showSwipeHint: Boolean = false,
    onSwipeHintDismiss: () -> Unit = {},
    /** Whether the user added an event on the day. */
    hasEvent: (CalDate) -> Boolean = { false },
    /** Shown below the month for the selected day. */
    selectedDayContent: @Composable (day: GregorianDay?, isRamadan: Boolean) -> Unit = { _, _ -> },
    /** Gets the selected day, to act on it. */
    floatingActionButton: @Composable (GregorianDay?) -> Unit = {}
) {
    // Only exists once there is a month to open on.
    val pagerState = (uiState as? CalendarUiState.Success)?.let { state ->
        rememberPagerState(initialPage = state.todayMonth) { MONTH_PAGE_COUNT }
    }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snapshot = rememberMonthSnapshot()
    val shownMonth = pagerState?.let {
        (uiState as? CalendarUiState.Success)?.loaded(it.currentPage)
    }

    if (pagerState != null) {
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.currentPage }.collect { onMonthVisible(it) }
        }
        LaunchedEffect(pagerState) {
            // Wait until the other months are out of sight before resetting their selection.
            snapshotFlow { pagerState.currentPage.takeIf { pagerState.isCentredOn(it) } }
                .filterNotNull()
                .collect { onMonthSettled(it) }
        }
        LaunchedEffect(pagerState, scrollToMonth) {
            // collectLatest: a new target replaces a scroll that is still running.
            scrollToMonth.collectLatest { month ->
                if (month != pagerState.currentPage || pagerState.isScrollInProgress) {
                    pagerState.animateScrollToPage(month)
                }
            }
        }
    }

    // Wait for a calendar, so there is something to swipe.
    val isSwipeHintVisible = showSwipeHint && pagerState != null
    if (isSwipeHintVisible) {
        LaunchedEffect(pagerState) {
            // Trying the swipe counts as having learned it.
            val openedOn = pagerState.currentPage
            snapshotFlow { pagerState.currentPage }.first { it != openedOn }
            onSwipeHintDismiss()
        }
    }

    Box(
        modifier = if (pagerState != null) modifier.monthDrag(pagerState) else modifier
    ) {
        Scaffold(
            topBar = {
                IslamicCalendarTopAppBar(
                    title = {
                        if (uiState is CalendarUiState.Success && pagerState != null) {
                            MonthPagerTitle(
                                uiState = uiState,
                                pagerState = pagerState,
                                modifier = snapshot.titleModifier
                            )
                        } else {
                            Text(text = stringResource(R.string.app_name), fontWeight = FontWeight.Bold)
                        }
                    },
                    hijriAdjustment = hijriAdjustment,
                    onHijriAdjustmentChange = onHijriAdjustmentChange,
                    onShareMonth = shownMonth?.let { month ->
                        {
                            scope.launch {
                                val image = snapshot.capture(
                                    withHolidays = SHOW_HOLIDAYS && month.selectedHolidayList.isNotEmpty()
                                )
                                context.shareMonth(month.data, image)
                            }
                        }
                    }
                )
            },
            floatingActionButton = {
                if (pagerState != null && uiState is CalendarUiState.Success) {
                    Box(modifier = Modifier.padding(bottom = FloatingNavBarSpace - 8.dp)) {
                        floatingActionButton(uiState.loaded(pagerState.currentPage)?.selectedGregorianDay)
                    }
                }
            }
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
                            Text(text = stringResource(R.string.loading), modifier = Modifier.padding(top = 16.dp))
                        }
                    }

                    is CalendarUiState.Success -> if (pagerState != null) {
                        CalendarContent(
                            uiState = uiState,
                            pagerState = pagerState,
                            gridModifier = snapshot.gridModifier,
                            onCellClick = onCellClick,
                            onRetryMonth = onRetryMonth,
                            changeMonth = { changeBy ->
                                // From the target, so quick taps add up.
                                val target = pagerState.targetPage + changeBy
                                scope.launch { pagerState.animateScrollToPage(target) }
                            },
                            onTodayClick = onTodayClick,
                            hasEvent = hasEvent
                        )

                        val holidays = uiState.loaded(pagerState.currentPage)?.selectedHolidayList
                        if (SHOW_HOLIDAYS && !holidays.isNullOrEmpty()) {
                            HolidayContent(modifier = snapshot.holidaysModifier, holidayList = holidays)
                        }
                        val page = uiState.loaded(pagerState.currentPage)
                        selectedDayContent(page?.selectedGregorianDay, page?.isRamadanSelected == true)
                        // Room for the add button above the bar.
                        Spacer(modifier = Modifier.height(FloatingNavBarSpace + 72.dp))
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
                            // The cause is technical; the user only needs to know to retry.
                            Text(
                                text = stringResource(R.string.error_loading),
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.error
                            )
                            Button(
                                onClick = { retry() }
                            ) {
                                Text(text = stringResource(R.string.retry))
                            }
                        }
                    }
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
