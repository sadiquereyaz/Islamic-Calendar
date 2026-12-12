package com.reyaz.islamiccalendar

import android.app.Application
import com.reyaz.core.location.locationModule
import com.reyaz.feature.events.EventsRepository
import com.reyaz.feature.events.eventsModule
import com.reyaz.feature.prayertimes.PrayerReminderScheduler
import com.reyaz.feature.prayertimes.prayerTimesModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import com.reyaz.islamiccalendar.di.appModule
import com.reyaz.islamiccalendar.di.localModule
import com.reyaz.islamiccalendar.di.remoteModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext.startKoin

class BaseApplication: Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@BaseApplication)
            modules(appModule, localModule, remoteModule, locationModule, prayerTimesModule, eventsModule)
        }
        // Lives as long as the app, to keep prayer reminders in step with the settings and place.
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        get<PrayerReminderScheduler>().keepScheduled(appScope)
        appScope.launch { get<EventsRepository>().rescheduleAll() }
    }
}