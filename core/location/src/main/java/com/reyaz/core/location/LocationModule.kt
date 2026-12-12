package com.reyaz.core.location

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Koin wiring, for apps that use Koin. */
val locationModule = module {
    single { LocationRepository(androidContext()) }
    viewModel { LocationViewModel(get()) }
}
