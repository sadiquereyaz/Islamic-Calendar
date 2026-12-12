package com.reyaz.islamiccalendar.data.prayer

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/** The device's approximate location and country, from the platform without Play services. */
class DeviceLocation(private val context: Context) {
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun hasPermission(): Boolean = listOf(
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_FINE_LOCATION
    ).any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    fun isLocationEnabled(): Boolean = LocationManagerCompat.isLocationEnabled(locationManager)

    /** A recent fix if there is one, otherwise a fresh one. Null without permission or a fix. */
    @SuppressLint("MissingPermission")
    suspend fun current(): Location? {
        if (!hasPermission()) return null
        val providers = providers()
        val lastKnown = providers
            .mapNotNull { runCatching { locationManager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (lastKnown != null && System.currentTimeMillis() - lastKnown.time < RECENT_MILLIS) return lastKnown

        for (provider in providers.filter { it != LocationManager.PASSIVE_PROVIDER }) {
            fresh(provider)?.let { return it }
        }
        return lastKnown
    }

    @SuppressLint("MissingPermission")
    private suspend fun fresh(provider: String): Location? = withTimeoutOrNull(FIX_TIMEOUT_MILLIS) {
        suspendCancellableCoroutine { continuation ->
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            try {
                LocationManagerCompat.getCurrentLocation(
                    locationManager, provider, signal, ContextCompat.getMainExecutor(context)
                ) { location -> if (continuation.isActive) continuation.resume(location) }
            } catch (e: Exception) {
                // GPS needs precise permission before Android 12.
                if (continuation.isActive) continuation.resume(null)
            }
        }
    }

    private fun providers(): List<String> {
        val preferred = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        val available = locationManager.allProviders
        return preferred.filter { it in available && runCatching { locationManager.isProviderEnabled(it) }.getOrDefault(false) }
    }

    /** Where the phone is, from the mobile network or SIM, or the system region. */
    fun countryCode(): String {
        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        return listOfNotNull(telephony?.networkCountryIso, telephony?.simCountryIso, Locale.getDefault().country)
            .firstOrNull { it.length == 2 }
            ?.uppercase(Locale.ROOT)
            .orEmpty()
    }

    private companion object {
        const val RECENT_MILLIS = 30 * 60_000L
        const val FIX_TIMEOUT_MILLIS = 15_000L
    }
}
