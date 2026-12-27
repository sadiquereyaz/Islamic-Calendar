package com.reyaz.qibla.ui

import android.graphics.Matrix
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reyaz.core.camera.CameraAccess
import com.reyaz.core.camera.CameraLens
import com.reyaz.core.camera.CameraView
import com.reyaz.core.camera.DefaultLens
import com.reyaz.core.camera.rememberCameraPermission
import com.reyaz.feature.qibla.QiblaReading
import com.reyaz.feature.qibla.R
import com.reyaz.feature.qibla.drawKaaba
import com.reyaz.feature.qibla.drawPrayerMat
import com.reyaz.feature.qibla.instruction
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import com.reyaz.core.camera.R as CameraR
import com.reyaz.core.sensors.R as SensorsR

/** The Kaaba's direction and a prayer mat on the floor, drawn over the live camera. The camera is only asked for here. */
@Composable
fun CameraPage(reading: QiblaReading) {
    val permission = rememberCameraPermission()
    var failed by remember { mutableStateOf(false) }
    when {
        failed || permission.access == CameraAccess.NO_CAMERA -> Explanation(stringResource(CameraR.string.camera_none))
        permission.access == CameraAccess.GRANTED -> LiveView(reading, onError = { failed = true })
        permission.access == CameraAccess.DENIED -> Explanation(
            text = stringResource(CameraR.string.camera_denied),
            action = stringResource(CameraR.string.camera_open_settings),
            onClick = permission::request
        )
        else -> Explanation(
            text = stringResource(CameraR.string.camera_reason),
            action = stringResource(CameraR.string.camera_allow),
            onClick = permission::request
        )
    }
}

@Composable
private fun Explanation(text: String, action: String? = null, onClick: () -> Unit = {}) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterVertically),
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        if (action != null) Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(CircleShape)
                .border(1.dp, Gold, CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 48.dp)
                .padding(horizontal = 28.dp, vertical = 12.dp)
        ) {
            Text(text = action, style = MaterialTheme.typography.bodyLarge, color = Gold)
        }
    }
}

@Composable
private fun LiveView(reading: QiblaReading, onError: () -> Unit) {
    var lens by remember { mutableStateOf(DefaultLens) }
    Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
        CameraView(onLens = { lens = it }, onError = onError, modifier = Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) { drawDirections(reading, lens) }
        // Dark behind the words, so they read on any picture.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Night.copy(alpha = 0.85f), Night.copy(alpha = 0.6f), Color.Transparent)))
                .statusBarsPadding()
                .padding(start = 24.dp, top = 16.dp, end = 24.dp, bottom = 48.dp)
        ) {
            Text(
                text = reading.instruction(),
                style = MaterialTheme.typography.headlineSmall,
                color = if (reading.isAligned) Gold else Ivory,
                textAlign = TextAlign.Center
            )
            val hint = when {
                reading.orientation.needsCalibration -> stringResource(SensorsR.string.compass_calibrate)
                !reading.orientation.isUpright -> stringResource(R.string.camera_hint)
                else -> null
            }
            if (hint != null) Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

private fun DrawScope.drawDirections(reading: QiblaReading, lens: CameraLens) {
    val kaaba = 44.dp.toPx()
    val phone = reading.orientation
    // The world stays level while the phone is tilted sideways.
    rotate(-phone.roll) {
        val horizon = lens.project(0f, -phone.pitch, size)?.y
        if (horizon != null) drawLine(
            color = Ivory.copy(alpha = 0.45f),
            start = Offset(-size.width, horizon),
            end = Offset(size.width * 2, horizon),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 8.dp.toPx()))
        )
        drawMatOnFloor(reading, lens)
        val mark = lens.project(reading.turn, -phone.pitch, size)
        if (mark != null) {
            if (reading.isAligned) drawCircle(Gold, kaaba * 0.95f, mark, style = Stroke(2.dp.toPx()))
            drawKaaba(mark, kaaba, QiblaPalette)
        }
    }
    val shown = lens.project(reading.turn, -phone.pitch, size)
    if (shown == null || shown.x !in 0f..size.width) {
        // Out of sight: an arrow at the edge to turn to.
        val right = reading.turn > 0
        val tip = if (right) size.width - 20.dp.toPx() else 20.dp.toPx()
        val back = if (right) tip - 14.dp.toPx() else tip + 14.dp.toPx()
        val half = 18.dp.toPx()
        val stroke = 3.dp.toPx()
        drawCircle(Night.copy(alpha = 0.6f), 34.dp.toPx(), Offset((tip + back) / 2f, center.y))
        drawLine(Gold, Offset(back, center.y - half), Offset(tip, center.y), stroke, StrokeCap.Round)
        drawLine(Gold, Offset(back, center.y + half), Offset(tip, center.y), stroke, StrokeCap.Round)
    }
}

/** How far off the mat lies, and half its width and length. Metres, but only their proportions show. */
private const val MAT_DISTANCE = 2.2f
private const val MAT_HALF_WIDTH = 0.34f
private const val MAT_HALF_LENGTH = 0.6f

/** Where the middle of the mat shows, as a part of the view's height below its middle. */
private const val MAT_BELOW_MIDDLE = 0.24f

/**
 * A prayer mat lying flat on the floor in front of the user, its niche towards the Qibla. It stays
 * ahead of the user and turns under them, so it can be seen whichever way they face.
 */
private fun DrawScope.drawMatOnFloor(reading: QiblaReading, lens: CameraLens) {
    val pitch = reading.orientation.pitch
    // Down from level to the mat. Looking up leaves it on the floor, so it slides out of view.
    val down = Math.toRadians((Math.toDegrees(atan(MAT_BELOW_MIDDLE / lens.focalToLongSide).toDouble()) - pitch).coerceAtLeast(12.0))
    val ahead = MAT_DISTANCE * cos(down).toFloat()
    val below = MAT_DISTANCE * sin(down).toFloat()
    val turn = Math.toRadians(reading.turn.toDouble())
    val sinTurn = sin(turn).toFloat()
    val cosTurn = cos(turn).toFloat()

    val flat = Rect(Offset.Zero, Size(260.dp.toPx() * MAT_HALF_WIDTH / MAT_HALF_LENGTH, 260.dp.toPx()))
    val corners = listOf(-1f to 1f, 1f to 1f, 1f to -1f, -1f to -1f).map { (x, z) ->
        val across = x * MAT_HALF_WIDTH
        val along = z * MAT_HALF_LENGTH
        lens.projectFloor(
            right = across * cosTurn + along * sinTurn,
            ahead = ahead - across * sinTurn + along * cosTurn,
            below = below,
            pitch = pitch,
            size = size
        ) ?: return
    }
    val perspective = Matrix()
    val fits = perspective.setPolyToPoly(
        floatArrayOf(flat.left, flat.top, flat.right, flat.top, flat.right, flat.bottom, flat.left, flat.bottom), 0,
        corners.flatMap { listOf(it.x, it.y) }.toFloatArray(), 0,
        4
    )
    if (!fits) return
    drawIntoCanvas { canvas ->
        canvas.save()
        canvas.nativeCanvas.concat(perspective)
        drawPrayerMat(flat, QiblaPalette.mat, if (reading.isAligned) Gold else Gold.copy(alpha = 0.75f))
        canvas.restore()
    }
}
