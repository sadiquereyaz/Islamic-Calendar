package com.reyaz.islamiccalendar.ui.screen.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reyaz.islamiccalendar.data.prayer.AsrMadhab
import com.reyaz.islamiccalendar.data.prayer.PrayerConfig
import com.reyaz.islamiccalendar.data.prayer.PrayerMethod
import com.reyaz.islamiccalendar.data.prayer.PrayerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LocationStatus(
    val hasPermission: Boolean,
    val isEnabled: Boolean,
    val isLocating: Boolean = false,
    val notFound: Boolean = false
)

data class PrayerUiState(
    /** Null until the saved settings have been read. */
    val config: PrayerConfig?,
    val location: LocationStatus
)

class PrayerViewModel(private val repository: PrayerRepository) : ViewModel() {
    private val status = MutableStateFlow(currentStatus())

    val uiState: StateFlow<PrayerUiState> = combine(repository.config, status) { config, status ->
        PrayerUiState(config, status)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PrayerUiState(null, status.value))

    private fun currentStatus() = LocationStatus(
        hasPermission = repository.hasPermission(),
        isEnabled = repository.isLocationEnabled()
    )

    /** The user may have changed the permission or turned location on in the system settings. */
    fun onResume() {
        val now = currentStatus()
        status.update { it.copy(hasPermission = now.hasPermission, isEnabled = now.isEnabled) }
        if (now.hasPermission && uiState.value.config?.permissionDenied == true) {
            viewModelScope.launch { repository.setPermissionDenied(false) }
        }
        if (now.hasPermission && repository.needsRefresh) refreshLocation()
    }

    /** [deniedForGood] when the user denied and the system won't ask again. */
    fun onPermissionResult(deniedForGood: Boolean) {
        viewModelScope.launch { repository.setPermissionDenied(deniedForGood) }
        onResume()
    }

    fun refreshLocation() {
        if (status.value.isLocating) return
        status.update { it.copy(isLocating = true, notFound = false) }
        viewModelScope.launch {
            val found = repository.refreshLocation()
            status.update {
                it.copy(isLocating = false, notFound = !found, isEnabled = repository.isLocationEnabled())
            }
        }
    }

    fun setMethod(method: PrayerMethod) {
        viewModelScope.launch { repository.setMethod(method) }
    }

    fun setMadhab(madhab: AsrMadhab) {
        viewModelScope.launch { repository.setMadhab(madhab) }
    }
}
