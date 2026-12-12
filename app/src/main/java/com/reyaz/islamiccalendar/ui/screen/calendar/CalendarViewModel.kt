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
import kotlinx.coroutines.flow.map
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

    // The collector for the month currently on screen. Cancelled whenever a new month
    // is requested so a slower, older load can never overwrite the newer month.
    private var observeJob: Job? = null

    // The (month, year) last asked for, or null for the current month. Lets quick swipes
    // add up while the first one is still loading.
    private var requestedMonth: Pair<Int, Int>? = null

    init {
        observeCalendar(month = null, year = null)
    }

    private fun observeCalendar(month: Int?, year: Int?) {
        observeJob?.cancel()
        requestedMonth = if (month != null && year != null) month to year else null
        observeJob = viewModelScope.launch {
            Log.d(TAG, "observeCalendar called with month: $month, year: $year")
            try {
                // Keep the month on screen while the next one loads, so the screen doesn't flicker.
                _uiState.update { state ->
                    if (state is CalendarUiState.Success) state.copy(isLoadingMonth = true)
                    else CalendarUiState.Loading
                }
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
            val (baseMonth, baseYear) =
                requestedMonth ?: (current.hijriMonth to current.hijriYear)
            val (targetMonth, targetYear) = shiftHijriMonth(baseMonth, baseYear, changeBy)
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
        if (days == hijriAdjustment.value) return
        viewModelScope.launch {
            calendarRepository.setHijriAdjustment(days)
            observeCalendar(month = null, year = null)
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