package com.reyaz.islamiccalendar.data.prayer

import com.reyaz.islamiccalendar.data.local.PrefDataStore.PrefDataStore
import com.reyaz.islamiccalendar.data.local.PrefDataStore.SavedLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** What prayer times are calculated with: the saved place and the user's choices. */
data class PrayerConfig(
    val location: SavedLocation?,
    val method: PrayerMethod,
    val madhab: AsrMadhab,
    val countryCode: String,
    /** The system will no longer ask for location; it must be allowed in the settings. */
    val permissionDenied: Boolean
) {
    val resolvedMethod: PrayerMethod get() = method.resolve(countryCode)
    val resolvedMadhab: AsrMadhab get() = madhab.resolve(countryCode)
}

class PrayerRepository(
    private val prefs: PrefDataStore,
    private val deviceLocation: DeviceLocation
) {
    val config: Flow<PrayerConfig> = combine(
        prefs.savedLocation,
        prefs.prayerMethod,
        prefs.asrMadhab,
        prefs.locationPermissionDenied
    ) { location, method, madhab, denied ->
        PrayerConfig(
            location = location,
            method = PrayerMethod.fromName(method),
            madhab = AsrMadhab.fromName(madhab),
            countryCode = deviceLocation.countryCode(),
            permissionDenied = denied
        )
    }.distinctUntilChanged()

    fun hasPermission(): Boolean = deviceLocation.hasPermission()

    fun isLocationEnabled(): Boolean = deviceLocation.isLocationEnabled()

    /** True until the location has been looked up since the app started. */
    var needsRefresh: Boolean = true
        private set

    /** Finds the device and saves where it is. False when there was no fix. */
    suspend fun refreshLocation(): Boolean {
        val location = deviceLocation.current() ?: return false
        needsRefresh = false
        prefs.setSavedLocation(SavedLocation(location.latitude, location.longitude, location.time))
        return true
    }

    suspend fun setMethod(method: PrayerMethod) = prefs.setPrayerMethod(method.name)

    suspend fun setMadhab(madhab: AsrMadhab) = prefs.setAsrMadhab(madhab.name)

    suspend fun setPermissionDenied(denied: Boolean) = prefs.setLocationPermissionDenied(denied)
}
