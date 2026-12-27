package com.reyaz.core.camera

import android.hardware.camera2.CameraCharacteristics
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** The lens before the real camera has been read: a common main camera, 26 mm in 35 mm terms. */
val DefaultLens = CameraLens(focalToLongSide = 0.72f)

/** [focalToLongSide] is the focal length divided by the long side of the sensor. */
data class CameraLens(val focalToLongSide: Float) {
    /**
     * Where something [turn] degrees to the right of the view and [rise] degrees above its middle
     * shows on a portrait view of [size]. Null when it is far out of sight.
     */
    fun project(turn: Float, rise: Float, size: Size): Offset? {
        if (turn !in -75f..75f || rise !in -75f..75f) return null
        // The preview fills the view, so its long side always spans the view's height.
        val focal = focalToLongSide * size.height
        return Offset(
            x = size.width / 2f + focal * tan(Math.toRadians(turn.toDouble())).toFloat(),
            y = size.height / 2f - focal * tan(Math.toRadians(rise.toDouble())).toFloat()
        )
    }

    /**
     * Where a point on the floor shows on a portrait view of [size], with the camera raised [pitch]
     * degrees above level. The point is [right] and [ahead] of the camera and [below] it, all in the
     * same unit. Null when it is behind the camera.
     */
    fun projectFloor(right: Float, ahead: Float, below: Float, pitch: Float, size: Size): Offset? {
        val angle = Math.toRadians(pitch.toDouble())
        val sin = sin(angle).toFloat()
        val cos = cos(angle).toFloat()
        val depth = ahead * cos - below * sin
        if (depth < 0.05f) return null
        val focal = focalToLongSide * size.height
        return Offset(
            x = size.width / 2f + focal * right / depth,
            y = size.height / 2f + focal * (ahead * sin + below * cos) / depth
        )
    }
}

/**
 * The live picture from the back camera, while on screen. Needs the camera permission.
 * [onLens] gives the camera's angle of view, and [onError] means the camera could not be opened.
 */
@Composable
fun CameraView(onLens: (CameraLens) -> Unit, onError: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lens = rememberUpdatedState(onLens)
    val error = rememberUpdatedState(onError)
    val view = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            // A TextureView, so the overlay and screen changes stay in step with the picture.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    LaunchedEffect(lifecycleOwner) {
        val preview = Preview.Builder().build().apply { surfaceProvider = view.surfaceProvider }
        var provider: ProcessCameraProvider? = null
        try {
            provider = ProcessCameraProvider.awaitInstance(context)
            val camera = provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
            readLens(camera.cameraInfo)?.let { lens.value(it) }
            awaitCancellation()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // No back camera, or another app or the system holds it.
            error.value()
        } finally {
            provider?.unbind(preview)
        }
    }
    AndroidView(factory = { view }, modifier = modifier)
}

@OptIn(ExperimentalCamera2Interop::class)
private fun readLens(info: CameraInfo): CameraLens? = runCatching {
    val camera = Camera2CameraInfo.from(info)
    val focal = camera.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull()
    val sensor = camera.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
    if (focal == null || sensor == null) null
    else CameraLens(focal / maxOf(sensor.width, sensor.height)).takeIf { it.focalToLongSide in 0.2f..5f }
}.getOrNull()
