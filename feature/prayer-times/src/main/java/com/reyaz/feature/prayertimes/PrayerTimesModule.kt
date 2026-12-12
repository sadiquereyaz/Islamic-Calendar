package com.reyaz.feature.prayertimes

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Koin wiring, for apps that use Koin. Needs [com.reyaz.core.location.locationModule] too. */
val prayerTimesModule = module {
    single { PrayerRepository(androidContext(), get()) }
    single { PrayerReminderScheduler(androidContext(), get(), get()) }
    viewModel { PrayerViewModel(get()) }
}
