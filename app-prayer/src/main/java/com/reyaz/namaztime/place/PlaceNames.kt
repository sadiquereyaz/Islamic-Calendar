package com.reyaz.namaztime.place

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatDelegate
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reyaz.core.location.LocationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.round

private const val TIMEOUT_MILLIS = 10_000L

/** Coordinates to about a kilometre. No more than this leaves the phone, and a city's name needs no more. */
internal data class RoughPlace(val latitude: Double, val longitude: Double) {
    /** Within some 3 km, so an unsteady location does not ask again and again. */
    fun isNear(other: RoughPlace): Boolean {
        val east = abs(longitude - other.longitude).let { minOf(it, 360 - it) } * cos(Math.toRadians(latitude))
        return abs(latitude - other.latitude) < 0.03 && east < 0.03
    }

    companion object {
        fun of(latitude: Double, longitude: Double) = RoughPlace(round(latitude * 100) / 100, round(longitude * 100) / 100)
    }
}

/** The city, or the nearest larger thing that has a name. */
internal fun placeName(city: String?, district: String?, region: String?): String? =
    listOf(city, district, region).firstOrNull { !it.isNullOrBlank() }?.trim()

private val Context.placeDataStore by preferencesDataStore(name = "place_name")

/**
 * The name of the city the saved location is in. The phone's own lookup service, Google's on most phones, is asked
 * over the internet, only when the place or the language is a new one. The answer is kept.
 */
class PlaceNames(context: Context, location: LocationRepository) {
    private val context = context.applicationContext
    private val dataStore = this.context.placeDataStore

    /** Null while the name is not known. Collecting it anew tries again. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val current: Flow<String?> = location.savedLocation
        .map { saved -> saved?.let { RoughPlace.of(it.latitude, it.longitude) } }
        .distinctUntilChanged()
        .transformLatest { place ->
            val locale = AppCompatDelegate.getApplicationLocales()[0] ?: Locale.getDefault()
            val known = place?.let { savedName(it, locale) }
            emit(known)
            if (place == null || known != null) return@transformLatest
            val name = lookUp(place, locale) ?: return@transformLatest
            save(place, locale, name)
            emit(name)
        }
        .distinctUntilChanged()

    private suspend fun savedName(place: RoughPlace, locale: Locale): String? {
        val pref = dataStore.data.first()
        val saved = RoughPlace(pref[LATITUDE] ?: return null, pref[LONGITUDE] ?: return null)
        return pref[NAME].takeIf { saved.isNear(place) && pref[LANGUAGE] == locale.toLanguageTag() }
    }

    private suspend fun save(place: RoughPlace, locale: Locale, name: String) {
        dataStore.edit {
            it[LATITUDE] = place.latitude
            it[LONGITUDE] = place.longitude
            it[LANGUAGE] = locale.toLanguageTag()
            it[NAME] = name
        }
    }

    private suspend fun lookUp(place: RoughPlace, locale: Locale): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, locale)
        val address = withTimeoutOrNull(TIMEOUT_MILLIS) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) geocoder.addressAt(place)
            else withContext(Dispatchers.IO) {
                // Offline, this throws.
                @Suppress("DEPRECATION")
                runCatching { geocoder.getFromLocation(place.latitude, place.longitude, 1)?.firstOrNull() }.getOrNull()
            }
        } ?: return null
        return placeName(address.locality, address.subAdminArea, address.adminArea)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private suspend fun Geocoder.addressAt(place: RoughPlace): Address? = suspendCancellableCoroutine { waiting ->
        getFromLocation(place.latitude, place.longitude, 1, object : Geocoder.GeocodeListener {
            override fun onGeocode(addresses: MutableList<Address>) = waiting.resume(addresses.firstOrNull())
            override fun onError(errorMessage: String?) = waiting.resume(null)
        })
    }

    private companion object {
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val LANGUAGE = stringPreferencesKey("language")
        val NAME = stringPreferencesKey("name")
    }
}

class PlaceNameViewModel(names: PlaceNames) : ViewModel() {
    val name: StateFlow<String?> = names.current.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
