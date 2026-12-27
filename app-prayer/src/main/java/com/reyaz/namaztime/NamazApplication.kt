package com.reyaz.namaztime

import android.app.Application
import com.reyaz.feature.prayertimes.PrayerTimesFeature
import com.reyaz.feature.qibla.QiblaFeature
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext.startKoin

class NamazApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val koin = startKoin {
            androidContext(this@NamazApplication)
            // Both features bring the location.
            modules((PrayerTimesFeature.modules + QiblaFeature.modules).distinct())
        }.koin
        PrayerTimesFeature.start(koin, CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }
}
