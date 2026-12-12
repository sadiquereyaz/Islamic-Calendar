package com.reyaz.feature.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EventsViewModel(private val repository: EventsRepository) : ViewModel() {
    val datesWithEvents: StateFlow<Set<EventDate>> = repository.datesWithEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun eventsOn(date: EventDate): Flow<List<Event>> = repository.eventsOn(date)

    fun save(event: Event) {
        viewModelScope.launch { repository.save(event) }
    }

    fun delete(event: Event) {
        viewModelScope.launch { repository.delete(event) }
    }
}
