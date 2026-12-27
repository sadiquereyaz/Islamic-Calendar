package com.reyaz.feature.qibla

import com.reyaz.core.location.locationModule
import org.koin.core.module.Module

/** What an app needs to include the Qibla: its Koin modules. */
object QiblaFeature {
    val modules: List<Module> = listOf(locationModule)
}
