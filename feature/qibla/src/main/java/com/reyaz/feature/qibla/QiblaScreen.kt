package com.reyaz.feature.qibla

import android.hardware.GeomagneticField
import android.location.Location
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.PaddingValues
import com.reyaz.core.location.LocationPermissionRequest
import com.reyaz.core.location.LocationStateMessage
import com.reyaz.core.location.LocationUiState
import com.reyaz.core.location.leftToRight
import com.reyaz.core.sensors.hasCompass
import com.reyaz.core.sensors.rememberCompassReading
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class CompassMode { QIBLA, COMPASS }

/** Facing within this many degrees of the Qibla counts as facing it. */
private const val ALIGNED_DEGREES = 3


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaScreen(
    location: LocationUiState,
    permission: LocationPermissionRequest,
    onRetryLocation: () -> Unit,
    modifier: Modifier = Modifier,
    /** Extra room around the content, such as for a bar drawn over the screen. */
    contentPadding: PaddingValues = PaddingValues()
) {
    var mode by rememberSaveable { mutableStateOf(CompassMode.QIBLA) }
    val context = LocalContext.current
    val hasCompass = remember(context) { context.hasCompass() }
    val savedLocation = location.location

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(text = stringResource(R.string.qibla), fontWeight = FontWeight.Bold) }) }
    ) { innerPadding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(contentPadding)
                .padding(16.dp)
        ) {
            val modes = CompassMode.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()) {
                modes.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = mode == option,
                        onClick = { mode = option },
                        shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                        label = {
                            Text(text = stringResource(if (option == CompassMode.QIBLA) R.string.qibla else com.reyaz.core.sensors.R.string.compass))
                        }
                    )
                }
            }

            when {
                !hasCompass -> Notice(text = stringResource(com.reyaz.core.sensors.R.string.no_compass))
                mode == CompassMode.QIBLA && savedLocation == null -> Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                ) {
                    LocationStateMessage(location, permission, onRetryLocation)
                }

                else -> CompassContent(
                    mode = mode,
                    latitude = savedLocation?.latitude,
                    longitude = savedLocation?.longitude
                )
            }
        }
    }
}

@Composable
private fun CompassContent(mode: CompassMode, latitude: Double?, longitude: Double?) {
    val reading by rememberCompassReading()
    // Magnetic north is a few degrees off true north in most places.
    val declination = remember(latitude, longitude) {
        if (latitude == null || longitude == null) 0f
        else GeomagneticField(latitude.toFloat(), longitude.toFloat(), 0f, System.currentTimeMillis()).declination
    }
    val qibla = remember(latitude, longitude) {
        if (latitude == null || longitude == null) null
        else QiblaDirection.from(latitude, longitude).toFloat()
    }
    val distanceKm = remember(latitude, longitude) {
        if (latitude == null || longitude == null) null
        else FloatArray(1).also {
            Location.distanceBetween(latitude, longitude, QiblaDirection.KAABA_LATITUDE, QiblaDirection.KAABA_LONGITUDE, it)
        }[0] / 1000f
    }

    val current = reading
    if (current == null) {
        Notice(text = stringResource(com.reyaz.core.sensors.R.string.compass_starting))
        return
    }
    val heading = current.heading + declination
    val bearing = ((heading % 360f) + 360f) % 360f
    val showQibla = mode == CompassMode.QIBLA && qibla != null
    // Negative to turn left, positive to turn right.
    val turn = qibla?.let { ((it - bearing) % 360f + 540f) % 360f - 180f } ?: 0f
    val isAligned = showQibla && abs(turn) <= ALIGNED_DEGREES

    val haptics = LocalHapticFeedback.current
    LaunchedEffect(isAligned) {
        if (isAligned) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    // Above the compass, so it is seen without scrolling. It slides, so the compass does not jump.
    AnimatedVisibility(
        visible = current.isUnreliable,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Notice(text = stringResource(com.reyaz.core.sensors.R.string.compass_calibrate), needsCalibration = true)
    }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        val dialSize = minOf(maxWidth, 320.dp)
        CompassDial(
            heading = heading,
            qibla = if (showQibla) qibla else null,
            isAligned = isAligned,
            modifier = Modifier.size(dialSize)
        )
    }

    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        if (showQibla) {
            val turnDegrees = abs(turn).roundToInt()
            Text(
                text = when {
                    isAligned -> stringResource(R.string.facing_qibla)
                    turn > 0 -> stringResource(R.string.turn_right, leftToRight("$turnDegrees°"))
                    else -> stringResource(R.string.turn_left, leftToRight("$turnDegrees°"))
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isAligned) colors.primary else colors.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.qibla_direction, leftToRight("${qibla!!.roundToInt()}°")),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            distanceKm?.let {
                Text(
                    text = stringResource(
                        R.string.distance_to_makkah,
                        NumberFormat.getIntegerInstance(Locale.ROOT).apply { isGroupingUsed = true }.format(it.roundToInt())
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        } else {
            val points = stringArrayResource(com.reyaz.core.sensors.R.array.compass_points)
            val point = points[((bearing + 22.5f) / 45f).toInt() % 8]
            Text(
                text = "${leftToRight("${bearing.roundToInt() % 360}°")} $point",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold
            )
            if (latitude == null) {
                Text(
                    text = stringResource(com.reyaz.core.sensors.R.string.magnetic_north_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (!current.isUnreliable) Notice(text = stringResource(R.string.compass_tip))
}

@Composable
private fun Notice(text: String, needsCalibration: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (needsCalibration) colors.errorContainer else colors.surfaceContainer,
            contentColor = if (needsCalibration) colors.onErrorContainer else colors.onSurfaceVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            // The animation has its own empty edge.
            modifier = if (needsCalibration) Modifier.padding(start = 8.dp, top = 4.dp, end = 16.dp, bottom = 4.dp) else Modifier.padding(16.dp)
        ) {
            if (needsCalibration) CalibrationAnimation(modifier = Modifier.size(104.dp))
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * A dial that turns so its north points to true north. With [qibla], a Kaaba marker sits on the
 * dial at that bearing. The marker at the top of the dial is where the phone points.
 */
@Composable
private fun CompassDial(heading: Float, qibla: Float?, isAligned: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val textMeasurer = rememberTextMeasurer()
    val cardinals = stringArrayResource(com.reyaz.core.sensors.R.array.compass_points)
    val labelStyle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
    val northStyle = labelStyle.copy(color = colors.error)
    val numberStyle = TextStyle(fontSize = 11.sp, color = colors.onSurfaceVariant)
    val accent = if (isAligned) colors.primary else colors.tertiary

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val ringRadius = radius * 0.86f

        drawCircle(color = colors.surfaceContainerHigh, radius = ringRadius, center = center)
        drawCircle(color = colors.outlineVariant, radius = ringRadius, center = center, style = Stroke(2.dp.toPx()))

        rotate(degrees = -heading, pivot = center) {
            for (degree in 0 until 360 step 5) {
                val major = degree % 30 == 0
                val length = if (major) 14.dp.toPx() else 7.dp.toPx()
                rotate(degrees = degree.toFloat(), pivot = center) {
                    drawLine(
                        color = if (major) colors.onSurface else colors.outline,
                        start = Offset(center.x, center.y - ringRadius + 4.dp.toPx()),
                        end = Offset(center.x, center.y - ringRadius + 4.dp.toPx() + length),
                        strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            for (degree in 0 until 360 step 30) {
                val isCardinal = degree % 90 == 0
                val text = if (isCardinal) cardinals[degree / 45] else degree.toString()
                val style = when {
                    degree == 0 -> northStyle
                    isCardinal -> labelStyle
                    else -> numberStyle
                }
                val layout = textMeasurer.measure(text, style)
                val distance = ringRadius - (if (isCardinal) 36.dp else 30.dp).toPx()
                val angle = Math.toRadians(degree.toDouble())
                val position = Offset(
                    center.x + (distance * kotlin.math.sin(angle)).toFloat(),
                    center.y - (distance * kotlin.math.cos(angle)).toFloat()
                )
                // Letters turn with the dial, so they read from outside like on a real compass.
                rotate(degrees = degree.toFloat(), pivot = position) {
                    drawText(
                        textLayoutResult = layout,
                        topLeft = position - Offset(layout.size.width / 2f, layout.size.height / 2f)
                    )
                }
            }

            if (qibla == null) {
                // A plain needle: red to north, grey to south.
                val half = 10.dp.toPx()
                val reach = ringRadius - 64.dp.toPx()
                drawPath(
                    Path().apply {
                        moveTo(center.x, center.y - reach)
                        lineTo(center.x - half, center.y)
                        lineTo(center.x + half, center.y)
                        close()
                    },
                    color = colors.error
                )
                drawPath(
                    Path().apply {
                        moveTo(center.x, center.y + reach)
                        lineTo(center.x - half, center.y)
                        lineTo(center.x + half, center.y)
                        close()
                    },
                    color = colors.outline
                )
            } else {
                rotate(degrees = qibla, pivot = center) {
                    drawLine(
                        color = accent,
                        start = center,
                        end = Offset(center.x, center.y - ringRadius + 76.dp.toPx()),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawKaaba(
                        center = Offset(center.x, center.y - ringRadius + 64.dp.toPx()),
                        size = 22.dp.toPx(),
                        band = Color(0xFFD4AF37)
                    )
                }
            }
        }

        // Where the phone points.
        val pointer = Path().apply {
            moveTo(center.x, center.y - radius + 2.dp.toPx())
            lineTo(center.x - 10.dp.toPx(), center.y - radius + 18.dp.toPx())
            lineTo(center.x + 10.dp.toPx(), center.y - radius + 18.dp.toPx())
            close()
        }
        drawPath(pointer, color = if (isAligned) colors.primary else colors.onSurfaceVariant)
        drawCircle(color = accent, radius = 6.dp.toPx(), center = center)
    }
}

/** A small black cube with a gold band. */
private fun DrawScope.drawKaaba(center: Offset, size: Float, band: Color) {
    val topLeft = Offset(center.x - size / 2f, center.y - size / 2f)
    drawRoundRect(
        color = Color(0xFF1C1C1C),
        topLeft = topLeft,
        size = Size(size, size),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size * 0.12f)
    )
    drawRect(
        color = band,
        topLeft = Offset(topLeft.x, topLeft.y + size * 0.22f),
        size = Size(size, size * 0.14f)
    )
}
