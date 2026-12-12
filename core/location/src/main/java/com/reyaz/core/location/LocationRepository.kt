package com.reyaz.core.location

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** The last place the device was found, kept so features work at once and without a fix. */
data class SavedLocation(val latitude: Double, val longitude: Double, val timeMillis: Long)

private val Context.locationDataStore by preferencesDataStore(name = "location_preferences")

/** Finds the device and remembers where it was. One instance per app. */
class LocationRepository(context: Context, private val device: DeviceLocation = DeviceLocation(context)) {
    private val dataStore = context.applicationContext.locationDataStore

    val savedLocation: Flow<SavedLocation?> = dataStore.data.map { pref ->
        val latitude = pref[LATITUDE] ?: return@map null
        val longitude = pref[LONGITUDE] ?: return@map null
        SavedLocation(latitude, longitude, pref[TIME] ?: 0L)
    }.distinctUntilChanged()

    /** True when the user denied location for good, so only the system settings can allow it. */
    val permissionDenied: Flow<Boolean> = dataStore.data.map { it[PERMISSION_DENIED] ?: false }.distinctUntilChanged()

    suspend fun setPermissionDenied(denied: Boolean) {
        dataStore.edit { it[PERMISSION_DENIED] = denied }
    }

    fun hasPermission(): Boolean = device.hasPermission()

    fun isLocationEnabled(): Boolean = device.isLocationEnabled()

    /** ISO 3166 code of the country the phone is in, or empty when unknown. */
    fun countryCode(): String = device.countryCode()

    /** True until the location has been looked up since the app started. */
    var needsRefresh: Boolean = true
        private set

    /** Finds the device and saves where it is. False when there was no fix. */
    suspend fun refresh(): Boolean {
        val location = device.current() ?: return false
        needsRefresh = false
        dataStore.edit { pref ->
            pref[LATITUDE] = location.latitude
            pref[LONGITUDE] = location.longitude
            pref[TIME] = location.time
        }
        return true
    }

    private companion object {
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val TIME = longPreferencesKey("time")
        val PERMISSION_DENIED = booleanPreferencesKey("permission_denied")
    }
}
