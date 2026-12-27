package com.reyaz.namaztime.azaan

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reyaz.feature.prayertimes.PrayerSlot
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SoundViewModel(private val repository: SoundRepository) : ViewModel() {
    val files: StateFlow<List<ReminderSound>> = repository.files
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val choices: StateFlow<SoundChoices> = repository.choices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SoundChoices())

    fun setAll(sound: ReminderSound) {
        viewModelScope.launch { repository.setAll(sound) }
    }

    fun setPlayWhenQuiet(play: Boolean) {
        viewModelScope.launch { repository.setPlayWhenQuiet(play) }
    }

    fun setOwn(slot: PrayerSlot, sound: ReminderSound) {
        viewModelScope.launch { repository.setOwn(slot, sound) }
    }

    /** Calls [onDone] with the new sound, or with null when the file cannot be played. */
    fun addFile(uri: Uri, onDone: (ReminderSound?) -> Unit) {
        viewModelScope.launch { onDone(repository.addFile(uri)) }
    }

    fun removeFile(sound: ReminderSound) {
        viewModelScope.launch { repository.removeFile(sound) }
    }
}
