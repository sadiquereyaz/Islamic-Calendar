package com.reyaz.islamiccalendar.ui.screen.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reyaz.islamiccalendar.data.calendar.hijriMonthFromOrdinal
import com.reyaz.islamiccalendar.domain.repository.CalendarRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CalendarViewModel(
    private val calendarRepository: CalendarRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<CalendarUiState>(CalendarUiState.Loading)
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    /** Saved Hijri date adjustment in days, from -4 to +4. */
    val hijriAdjustment: StateFlow<Int> = calendarRepository.observeHijriAdjustment()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** True until the user has dismissed the swipe hint. Starts false so it never flashes. */
    val showSwipeHint: StateFlow<Boolean> = calendarRepository.observeSwipeHintSeen()
        .map { seen -> !seen }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Months the calendar should scroll to. */
    private val _scrollToMonth = Channel<Int>(Channel.CONFLATED)
    val scrollToMonth: Flow<Int> = _scrollToMonth.receiveAsFlow()

    private var todayJob: Job? = null
    private val monthJobs = mutableMapOf<Int, Job>()

    init {
        loadToday()
        // The adjustment can also change on the Settings screen.
        viewModelScope.launch {
            calendarRepository.observeHijriAdjustment()
                .distinctUntilChanged()
                .drop(1)
                .collect { reloadAdjusted() }
        }
    }

    private fun loadToday() {
        todayJob?.cancel()
        todayJob = viewModelScope.launch { showToday(keepMonths = true) }
    }

    /** Loads the month containing today and scrolls to it. */
    private suspend fun showToday(keepMonths: Boolean) {
        calendarRepository.getCalendar(month = null, year = null).fold(
            onSuccess = { data ->
                val page = MonthPage.Loaded(data)
                val month = page.monthOrdinal
                _uiState.update { state ->
                    val kept = (state as? CalendarUiState.Success)?.months.orEmpty()
                    CalendarUiState.Success(
                        todayMonth = month,
                        months = (if (keepMonths) kept else emptyMap()) + (month to page)
                    )
                }
                onMonthVisible(month)
                _scrollToMonth.send(month)
            },
            onFailure = { e ->
                val state = _uiState.value
                if (keepMonths && state is CalendarUiState.Success) {
                    _scrollToMonth.send(state.todayMonth)
                } else {
                    _uiState.value = CalendarUiState.Error(e.message ?: "Unknown error")
                }
            }
        )
    }

    /** Loads [month] and its neighbours, so both are ready before the user drags to them. */
    fun onMonthVisible(month: Int) {
        listOf(month, month + 1, month - 1).forEach(::loadMonth)
    }

    fun loadMonth(month: Int) {
        val state = _uiState.value as? CalendarUiState.Success ?: return
        if (state.loaded(month) != null || monthJobs[month]?.isActive == true) return

        setPage(month, null)
        monthJobs[month] = viewModelScope.launch {
            val (number, year) = hijriMonthFromOrdinal(month)
            val page = calendarRepository.getCalendar(number, year).fold(
                onSuccess = { MonthPage.Loaded(it) },
                onFailure = { MonthPage.Failed(it.message ?: "Unknown error") }
            )
            setPage(month, page)
        }
    }

    private fun setPage(month: Int, page: MonthPage?) {
        _uiState.update { state ->
            if (state !is CalendarUiState.Success) return@update state
            state.copy(months = if (page == null) state.months - month else state.months + (month to page))
        }
    }

    /** Puts the other months back to their default day, ready for the next time they open. */
    fun onMonthSettled(month: Int) {
        _uiState.update { state ->
            if (state !is CalendarUiState.Success) return@update state
            state.copy(months = state.months.mapValues { (key, page) ->
                if (key != month && page is MonthPage.Loaded) MonthPage.Loaded(page.data) else page
            })
        }
    }

    fun onCellClick(month: Int, cellIndex: Int) {
        val page = (_uiState.value as? CalendarUiState.Success)?.loaded(month) ?: return
        setPage(month, page.copy(selectedIndex = cellIndex))
    }

    fun setHijriAdjustment(days: Int) {
        if (days == hijriAdjustment.value) return
        viewModelScope.launch { calendarRepository.setHijriAdjustment(days) }
    }

    private fun reloadAdjusted() {
        todayJob?.cancel()
        // Loads started before the change would bring back unadjusted dates.
        monthJobs.values.forEach { it.cancel() }
        monthJobs.clear()
        todayJob = viewModelScope.launch { showToday(keepMonths = false) }
    }

    fun onSwipeHintDismissed() {
        viewModelScope.launch { calendarRepository.setSwipeHintSeen() }
    }

    /** Jump back to the month that contains today. */
    fun goToToday() = loadToday()

    fun retry() {
        _uiState.value = CalendarUiState.Loading
        loadToday()
    }
}
