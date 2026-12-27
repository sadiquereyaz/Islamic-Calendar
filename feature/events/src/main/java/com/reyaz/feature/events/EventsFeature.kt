package com.reyaz.feature.events

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.Koin
import org.koin.core.module.Module

/** What an app needs to include events: its Koin modules, and the work to start with the app. */
object EventsFeature {
    val modules: List<Module> = listOf(eventsModule)

    /** Sets the event reminders again. */
    fun start(koin: Koin, scope: CoroutineScope) {
        scope.launch { koin.get<EventsRepository>().rescheduleAll() }
    }
}
