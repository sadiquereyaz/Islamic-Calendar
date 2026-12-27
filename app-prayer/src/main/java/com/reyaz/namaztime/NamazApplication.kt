package com.reyaz.namaztime

import android.app.Application
import com.reyaz.feature.prayertimes.PrayerRepository
import com.reyaz.feature.prayertimes.PrayerTimesFeature
import com.reyaz.feature.qibla.QiblaFeature
import com.reyaz.namaztime.azaan.PrayerRinger
import com.reyaz.namaztime.azaan.SoundRepository
import com.reyaz.namaztime.azaan.SoundViewModel
import com.reyaz.namaztime.fasting.FastingReminderScheduler
import com.reyaz.namaztime.fasting.FastingRepository
import com.reyaz.namaztime.fasting.FastingViewModel
import com.reyaz.namaztime.masjid.MasjidRepository
import com.reyaz.namaztime.masjid.MasjidSchedule
import com.reyaz.namaztime.masjid.MasjidViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

private val namazModule = module {
    single { SoundRepository(androidContext()) }
    viewModel { SoundViewModel(get()) }
    single { MasjidRepository(androidContext()) }
    viewModel { MasjidViewModel(get()) }
    single { PrayerRinger(get()) }
    single { FastingRepository(androidContext(), get()) }
    single { FastingReminderScheduler(androidContext(), get(), get(), get()) }
    viewModel { FastingViewModel(get()) }
}

class NamazApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val koin = startKoin {
            androidContext(this@NamazApplication)
            // Both features bring the location.
            modules((PrayerTimesFeature.modules + QiblaFeature.modules).distinct() + namazModule)
        }.koin
        PrayerTimesFeature.ringer = koin.get<PrayerRinger>()
        PrayerTimesFeature.schedule = MasjidSchedule(koin.get())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        PrayerTimesFeature.start(koin, scope)
        koin.get<FastingReminderScheduler>().keepScheduled(scope)
        scope.launch {
            val prayers = koin.get<PrayerRepository>()
            val old = prayers.settings.first().reminders
            if (old.isNotEmpty()) {
                koin.get<MasjidRepository>().moveOldReminders(old)
                old.forEach { prayers.setReminder(it, false) }
            }
        }
    }
}
