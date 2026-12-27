package com.reyaz.namaztime

import android.app.Application
import com.reyaz.core.location.LocationRepository
import com.reyaz.feature.prayertimes.PrayerDate
import com.reyaz.feature.prayertimes.PrayerRepository
import com.reyaz.feature.prayertimes.PrayerTimesCalculator
import com.reyaz.feature.prayertimes.PrayerTimesFeature
import com.reyaz.feature.prayertimes.day
import com.reyaz.feature.qibla.QiblaFeature
import com.reyaz.namaztime.azaan.PrayerRinger
import com.reyaz.namaztime.azaan.SoundRepository
import com.reyaz.namaztime.azaan.SoundViewModel
import com.reyaz.namaztime.masjid.MasjidRepository
import com.reyaz.namaztime.masjid.MasjidSchedule
import com.reyaz.namaztime.masjid.MasjidViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filterNotNull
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
}

class NamazApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val koin = startKoin {
            androidContext(this@NamazApplication)
            // Both features bring the location.
            modules((PrayerTimesFeature.modules + QiblaFeature.modules).distinct() + namazModule)
        }.koin
        PrayerTimesFeature.ringer = PrayerRinger(koin.get())
        PrayerTimesFeature.schedule = MasjidSchedule(koin.get())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        PrayerTimesFeature.start(koin, scope)
        scope.launch {
            val place = koin.get<LocationRepository>().savedLocation.filterNotNull().first()
            val settings = koin.get<PrayerRepository>().settings.first()
            val today = PrayerTimesCalculator.day(PrayerDate.today(), place.latitude, place.longitude, settings)
            koin.get<MasjidRepository>().fixTimesAfterAzaan(today)
        }
    }
}
