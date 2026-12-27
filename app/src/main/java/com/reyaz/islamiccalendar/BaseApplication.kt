package com.reyaz.islamiccalendar

import android.app.Application
import com.reyaz.feature.events.EventsFeature
import com.reyaz.feature.prayertimes.PrayerTimesFeature
import com.reyaz.feature.qibla.QiblaFeature
import com.reyaz.islamiccalendar.di.appModule
import com.reyaz.islamiccalendar.di.localModule
import com.reyaz.islamiccalendar.di.remoteModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext.startKoin

class BaseApplication: Application() {
    override fun onCreate() {
        super.onCreate()
        val features = PrayerTimesFeature.modules + QiblaFeature.modules + EventsFeature.modules
        val koin = startKoin {
            androidContext(this@BaseApplication)
            // Features can share a module, such as location.
            modules((listOf(appModule, localModule, remoteModule) + features).distinct())
        }.koin
        // Lives as long as the app, to keep reminders in step with the settings and place.
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        PrayerTimesFeature.start(koin, appScope)
        EventsFeature.start(koin, appScope)
    }
}
