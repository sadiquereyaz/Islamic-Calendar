package com.reyaz.namaztime.azaan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reyaz.feature.prayertimes.PrayerSlot
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SoundViewModel(private val repository: SoundRepository) : ViewModel() {
    val choices: StateFlow<SoundChoices> = repository.choices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SoundChoices())

    fun setMain(sound: ReminderSound) {
        viewModelScope.launch { repository.setMain(sound) }
    }

    fun setPlayWhenQuiet(play: Boolean) {
        viewModelScope.launch { repository.setPlayWhenQuiet(play) }
    }

    fun setOwn(slot: PrayerSlot, sound: ReminderSound?) {
        viewModelScope.launch { repository.setOwn(slot, sound) }
    }
}
