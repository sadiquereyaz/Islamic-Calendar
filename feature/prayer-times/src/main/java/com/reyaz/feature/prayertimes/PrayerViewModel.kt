package com.reyaz.feature.prayertimes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PrayerViewModel(private val repository: PrayerRepository) : ViewModel() {
    /** Null until the saved settings have been read. */
    val settings: StateFlow<PrayerSettingsState?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setMethod(method: PrayerMethod) {
        viewModelScope.launch { repository.setMethod(method) }
    }

    fun setMadhab(madhab: AsrMadhab) {
        viewModelScope.launch { repository.setMadhab(madhab) }
    }

    fun setReminder(slot: PrayerSlot, enabled: Boolean) {
        viewModelScope.launch { repository.setReminder(slot, enabled) }
    }
}
