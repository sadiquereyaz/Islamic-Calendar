package com.reyaz.feature.events

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Koin wiring, for apps that use Koin. */
val eventsModule = module {
    single { EventsRepository(androidContext()) }
    viewModel { EventsViewModel(get()) }
}
