package com.reyaz.core.location

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

data class LocationUiState(
    val status: LocationStatus,
    /** The place to use, or null until one is known or while permission is missing. */
    val location: SavedLocation? = null,
    /** The system will no longer ask; the user must allow location in the settings. */
    val permissionDenied: Boolean = false
)

class LocationViewModel(private val repository: LocationRepository) : ViewModel() {
    private val status = MutableStateFlow(currentStatus())

    val uiState: StateFlow<LocationUiState> = combine(
        status, repository.savedLocation, repository.permissionDenied
    ) { status, saved, denied ->
        LocationUiState(status, saved.takeIf { status.hasPermission }, denied)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocationUiState(status.value))

    private fun currentStatus() = LocationStatus(
        hasPermission = repository.hasPermission(),
        isEnabled = repository.isLocationEnabled()
    )

    /** The user may have changed the permission or turned location on in the system settings. */
    fun onResume() {
        val now = currentStatus()
        status.update { it.copy(hasPermission = now.hasPermission, isEnabled = now.isEnabled) }
        if (now.hasPermission && uiState.value.permissionDenied) {
            viewModelScope.launch { repository.setPermissionDenied(false) }
        }
        if (now.hasPermission && repository.needsRefresh) refresh()
    }

    /** [deniedForGood] when the user denied and the system won't ask again. */
    fun onPermissionResult(deniedForGood: Boolean) {
        viewModelScope.launch { repository.setPermissionDenied(deniedForGood) }
        onResume()
    }

    fun refresh() {
        if (status.value.isLocating) return
        status.update { it.copy(isLocating = true, notFound = false) }
        viewModelScope.launch {
            val found = repository.refresh()
            status.update {
                it.copy(isLocating = false, notFound = !found, isEnabled = repository.isLocationEnabled())
            }
        }
    }
}
