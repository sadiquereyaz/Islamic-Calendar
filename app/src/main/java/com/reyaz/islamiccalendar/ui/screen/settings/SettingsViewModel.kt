package com.reyaz.islamiccalendar.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reyaz.islamiccalendar.domain.repository.CalendarRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val calendarRepository: CalendarRepository) : ViewModel() {
    val hijriAdjustment: StateFlow<Int> = calendarRepository.observeHijriAdjustment()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** The calendar reloads its months when this changes. */
    fun setHijriAdjustment(days: Int) {
        viewModelScope.launch { calendarRepository.setHijriAdjustment(days) }
    }
}
