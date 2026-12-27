package com.reyaz.qibla

import android.app.Application
import com.reyaz.feature.qibla.QiblaFeature
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext.startKoin

class QiblaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@QiblaApplication)
            modules(QiblaFeature.modules)
        }
    }
}
