package com.reyaz.islamiccalendar.di

import com.reyaz.islamiccalendar.data.repository.CalendarRepositoryImpl
import com.reyaz.islamiccalendar.domain.repository.CalendarRepository
import com.reyaz.islamiccalendar.ui.screen.calendar.CalendarViewModel
import com.reyaz.islamiccalendar.data.prayer.DeviceLocation
import com.reyaz.islamiccalendar.data.prayer.PrayerRepository
import com.reyaz.islamiccalendar.ui.screen.prayer.PrayerViewModel
import com.reyaz.islamiccalendar.ui.screen.settings.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<CalendarRepository>{CalendarRepositoryImpl(get(), get(), get(), get())}
    viewModel { CalendarViewModel(get()) }
    single { DeviceLocation(androidContext()) }
    single { PrayerRepository(get(), get()) }
    viewModel { PrayerViewModel(get()) }
    viewModel { SettingsViewModel(get()) }
}