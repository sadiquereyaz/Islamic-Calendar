package com.reyaz.islamiccalendar.ui.navigation

import kotlinx.serialization.Serializable

sealed class Route {
    @Serializable
    data object Calendar : Route()

    @Serializable
    data object Prayer : Route()

    @Serializable
    data object Qibla : Route()

    @Serializable
    data object Settings : Route()

    @Serializable
    data object About : Route()
}
