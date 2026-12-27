package com.reyaz.core.camera

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

enum class CameraAccess { GRANTED, NOT_ASKED, DENIED, NO_CAMERA }

class CameraPermission(val access: CameraAccess, private val ask: () -> Unit, private val openSettings: () -> Unit) {
    /** Asks with the system dialog, or opens the app's settings once the system no longer asks. */
    fun request() = if (access == CameraAccess.DENIED) openSettings() else ask()
}

/** Follows the camera permission, also when the user changes it in the system settings. Never asks by itself. */
@Composable
fun rememberCameraPermission(): CameraPermission {
    val context = LocalContext.current
    val hasCamera = remember(context) { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    fun granted() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var isGranted by remember { mutableStateOf(granted()) }
    var deniedForGood by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
        isGranted = result
        // Without a rationale after a denial, the system will not show the dialog again.
        val activity = context.findActivity()
        deniedForGood = !result && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
    }
    LifecycleResumeEffect(context) {
        isGranted = granted()
        onPauseOrDispose { }
    }
    return CameraPermission(
        access = when {
            !hasCamera -> CameraAccess.NO_CAMERA
            isGranted -> CameraAccess.GRANTED
            deniedForGood -> CameraAccess.DENIED
            else -> CameraAccess.NOT_ASKED
        },
        ask = { launcher.launch(Manifest.permission.CAMERA) },
        openSettings = {
            val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            runCatching { context.startActivity(details) }
        }
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
