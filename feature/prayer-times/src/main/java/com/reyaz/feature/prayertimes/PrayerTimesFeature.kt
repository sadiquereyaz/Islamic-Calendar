package com.reyaz.feature.prayertimes

import com.reyaz.core.location.locationModule
import kotlinx.coroutines.CoroutineScope
import org.koin.core.Koin
import org.koin.core.module.Module

/** What an app needs to include prayer times: its Koin modules, and the work to start with the app. */
object PrayerTimesFeature {
    val modules: List<Module> = listOf(locationModule, prayerTimesModule)

    /** Set it in the application's onCreate, which also runs before an alarm is handled. */
    var ringer: ReminderRinger? = null

    /** Set it as early as [ringer], before [start]. */
    var schedule: ReminderSchedule? = null

    /** Keeps prayer reminders in step with the settings and the place for as long as [scope] lives. */
    fun start(koin: Koin, scope: CoroutineScope) {
        koin.get<PrayerReminderScheduler>().keepScheduled(scope)
    }
}
