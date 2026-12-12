package com.reyaz.core.location

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/** Asks for location permission, or says the user must allow it in the app's settings. */
class LocationPermissionRequest(
    /** True when the system will no longer show the permission dialog. */
    val mustUseSettings: Boolean,
    private val launch: () -> Unit,
    private val context: Context
) {
    fun request() {
        if (mustUseSettings) openAppSettings() else launch()
    }

    fun openAppSettings() {
        context.startSafely(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        )
    }

    fun openLocationSettings() {
        context.startSafely(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    }
}

private fun Context.startSafely(intent: Intent) {
    runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Keeps [viewModel] in step with the permission, and checks again when the user comes back
 * from the system settings.
 */
@Composable
fun rememberLocationPermission(viewModel: LocationViewModel): LocationPermissionRequest {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // Without a rationale after a denial, the system will not show the dialog again.
        val activity = context.findActivity()
        viewModel.onPermissionResult(
            deniedForGood = !granted && activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    return LocationPermissionRequest(
        mustUseSettings = state.permissionDenied,
        launch = { launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
        context = context
    )
}
