package com.reyaz.namaztime.masjid

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reyaz.feature.prayertimes.PrayerSlot
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MasjidViewModel(private val repository: MasjidRepository) : ViewModel() {
    /** Null until the saved masjids have been read. */
    val state: StateFlow<MasjidState?> = repository.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun select(id: String?) {
        viewModelScope.launch { repository.select(id) }
    }

    /** Saves the masjid with its times as right from now. */
    fun save(masjid: Masjid) {
        viewModelScope.launch { repository.save(masjid.copy(updatedAt = System.currentTimeMillis())) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.delete(id) }
    }

    fun setReminderDays(slot: PrayerSlot, days: Set<Int>) {
        viewModelScope.launch { repository.setReminderDays(slot, days) }
    }

    fun setReminder(slot: PrayerSlot, reminder: JamaatReminder?) {
        viewModelScope.launch { repository.setReminder(slot, reminder) }
    }
}
