package com.reyaz.namaztime.fasting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FastingViewModel(private val repository: FastingRepository) : ViewModel() {
    val state: StateFlow<FastingState> = repository.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FastingState())

    fun setEveryDay(show: Boolean) {
        viewModelScope.launch { repository.setEveryDay(show) }
    }

    fun setReminder(time: FastingTime, reminder: FastingReminder) {
        viewModelScope.launch { repository.setReminder(time, reminder) }
    }
}
