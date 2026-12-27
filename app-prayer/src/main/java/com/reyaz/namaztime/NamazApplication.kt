package com.reyaz.namaztime

import android.app.Application
import com.reyaz.feature.prayertimes.PrayerTimesFeature
import com.reyaz.feature.qibla.QiblaFeature
import com.reyaz.namaztime.azaan.PrayerRinger
import com.reyaz.namaztime.azaan.SoundRepository
import com.reyaz.namaztime.azaan.SoundViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

private val soundModule = module {
    single { SoundRepository(androidContext()) }
    viewModel { SoundViewModel(get()) }
}

class NamazApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val koin = startKoin {
            androidContext(this@NamazApplication)
            // Both features bring the location.
            modules((PrayerTimesFeature.modules + QiblaFeature.modules).distinct() + soundModule)
        }.koin
        PrayerTimesFeature.ringer = PrayerRinger(koin.get())
        PrayerTimesFeature.start(koin, CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }
}
