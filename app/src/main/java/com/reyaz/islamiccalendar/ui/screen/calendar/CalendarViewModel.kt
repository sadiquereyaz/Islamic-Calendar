package com.reyaz.islamiccalendar.ui.screen.calendar

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reyaz.islamiccalendar.data.calendar.shiftHijriMonth
import com.reyaz.islamiccalendar.domain.repository.CalendarRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "CALENDAR_VIEW_MODEL"

class CalendarViewModel(
    private val calendarRepository: CalendarRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<CalendarUiState>(CalendarUiState.Loading)
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    /** Saved Hijri date adjustment in days, from -2 to +2. */
    val hijriAdjustment: StateFlow<Int> = calendarRepository.observeHijriAdjustment()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** True until the user has dismissed the swipe hint. Starts false so it never flashes. */
    val showSwipeHint: StateFlow<Boolean> = calendarRepository.observeSwipeHintSeen()
        .map { seen -> !seen }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** One-off messages for the snackbar. */
    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    // The collector for the month currently on screen. Cancelled whenever a new month
    // is requested so a slower, older load can never overwrite the newer month.
    private var observeJob: Job? = null

    init {
        observeCalendar(month = null, year = null)
    }

    private fun observeCalendar(month: Int?, year: Int?) {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            Log.d(TAG, "observeCalendar called with month: $month, year: $year")
            try {
                _uiState.value = CalendarUiState.Loading
                calendarRepository.observeCalendar(month, year).collect { result ->
                    result.fold(
                        onSuccess = { completeCalendar ->
                            _uiState.value = CalendarUiState.Success(data = completeCalendar)
//                            Log.d(TAG, "Index of today is: ${completeCalendar.currentHijriMonthDayIndex}")
                            Log.d(TAG, "observeCalendar month: ${completeCalendar.hijriMonth}, year: ${completeCalendar.hijriYear}")
                        },
                        onFailure = { e ->
                            _uiState.value = CalendarUiState.Error(e.message ?: "Unknown error")
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception){
                Log.e(TAG, "observeCalendar error", e)
            }
        }
    }

    fun changeMonth(changeBy: Int) {
        if (uiState.value is CalendarUiState.Success) {
            val current = (_uiState.value as CalendarUiState.Success).data
            val (targetMonth, targetYear) =
                shiftHijriMonth(current.hijriMonth, current.hijriYear, changeBy)
            observeCalendar(month = targetMonth, year = targetYear)
//            Log.d(TAG, "changeMonth called with targetMonth: $targetMonth, targetYear: $targetYear")

        }
    }

    fun onCellClick(cellIndex: Int) {
        _uiState.update { currentState ->
            when (currentState) {
                is CalendarUiState.Success -> {
                    currentState.copy(selectedIndex = cellIndex)
                }

                else -> currentState // Ignore clicks if not in Success state
            }
        }
    }

    fun setHijriAdjustment(days: Int) {
        val previousState = _uiState.value
        // Wait for a running load, so months fetched with the old adjustment are never cached
        // after the cache has been cleared.
        if (days == hijriAdjustment.value || previousState is CalendarUiState.Loading) return
        observeJob?.cancel()
        _uiState.value = CalendarUiState.Loading
        viewModelScope.launch {
            if (calendarRepository.setHijriAdjustment(days)) {
                observeCalendar(month = null, year = null)
            } else {
                _uiState.value = previousState
                _messages.send("Connect to the internet to change the adjustment")
            }
        }
    }

    fun onSwipeHintDismissed() {
        viewModelScope.launch { calendarRepository.setSwipeHintSeen() }
    }

    /** Jump back to the month that contains today. */
    fun goToToday() {
        observeCalendar(month = null, year = null)
    }

    fun retry() {
        observeCalendar(month = null, year = null)
    }

}