package com.reyaz.qibla.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reyaz.core.location.LocationPermissionRequest
import com.reyaz.core.location.LocationStateMessage
import com.reyaz.core.location.LocationUiState
import com.reyaz.core.location.leftToRight
import com.reyaz.core.sensors.SensorReading
import com.reyaz.core.sensors.hasCompass
import com.reyaz.core.ui.MoreApps
import com.reyaz.feature.qibla.PrayerMat
import com.reyaz.feature.qibla.QiblaReading
import com.reyaz.feature.qibla.QiblaRing
import com.reyaz.feature.qibla.R
import com.reyaz.feature.qibla.bearingLabel
import com.reyaz.feature.qibla.distanceLabel
import com.reyaz.feature.qibla.instruction
import com.reyaz.feature.qibla.rememberQiblaReading
import com.reyaz.feature.settings.PlainFeedbackRow
import com.reyaz.feature.settings.PlainLanguageRow
import com.reyaz.feature.settings.PlainLocationRow
import com.reyaz.feature.settings.PlainRateRow
import com.reyaz.feature.settings.PrivacyPolicyLink
import kotlin.math.abs
import kotlin.math.roundToInt
import com.reyaz.core.sensors.R as SensorsR
import com.reyaz.core.ui.R as UiR

/** Shows [content] once there is a compass, a place and a first reading, and otherwise what is missing. */
@Composable
fun QiblaPage(
    location: LocationUiState,
    permission: LocationPermissionRequest,
    onRetryLocation: () -> Unit,
    content: @Composable (QiblaReading) -> Unit
) {
    val context = LocalContext.current
    val hasCompass = remember(context) { context.hasCompass() }
    val place = location.location
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        when {
            !hasCompass -> Message(stringResource(SensorsR.string.no_compass))
            place == null -> LocationStateMessage(location, permission, onRetryLocation)
            else -> {
                val reading by rememberQiblaReading(place.latitude, place.longitude)
                when (val shown = reading) {
                    null -> Message(stringResource(SensorsR.string.compass_starting))
                    SensorReading.Unavailable -> Message(stringResource(SensorsR.string.no_compass))
                    is SensorReading.Value -> content(shown.value)
                }
            }
        }
    }
}

@Composable
private fun Message(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(32.dp)
    )
}

@Composable
fun CompassPage(reading: QiblaReading) = FinderLayout(
    reading = reading,
    hint = stringResource(R.string.compass_tip),
    drawing = {
        QiblaRing(
            reading = reading,
            colors = QiblaPalette,
            labelStyle = MaterialTheme.typography.titleMedium,
            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth()
        ) {
            Text(
                text = leftToRight("${abs(reading.turn).roundToInt()}°"),
                style = MaterialTheme.typography.displayLarge,
                color = if (reading.isAligned) Gold else Ivory
            )
        }
    }
)

@Composable
fun MatPage(reading: QiblaReading) = FinderLayout(
    reading = reading,
    hint = stringResource(R.string.mat_hint),
    drawing = { PrayerMat(reading, QiblaPalette, Modifier.widthIn(max = 400.dp).fillMaxWidth()) }
)

/** One drawing, one instruction and one quiet line of detail. */
@Composable
private fun FinderLayout(reading: QiblaReading, hint: String, drawing: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Text(
            text = reading.instruction(),
            style = MaterialTheme.typography.headlineSmall,
            color = if (reading.isAligned) Gold else Ivory,
            textAlign = TextAlign.Center,
            // Room for two lines, so the drawing does not move when the words change.
            modifier = Modifier.heightIn(min = 64.dp)
        )
        drawing()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 16.dp)
        ) {
            Text(
                text = "${reading.place.bearingLabel()} · ${reading.place.distanceLabel()}",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (reading.orientation.needsCalibration) stringResource(SensorsR.string.compass_calibrate) else hint,
                style = MaterialTheme.typography.bodyMedium,
                color = if (reading.orientation.needsCalibration) Gold else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp).heightIn(min = 44.dp)
            )
        }
    }
}

@Composable
fun SettingsPage(location: LocationUiState, permission: LocationPermissionRequest, onUpdateLocation: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 24.dp)
    ) {
        Text(
            text = stringResource(UiR.string.settings),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp)
        )
        PlainLocationRow(location, permission, onUpdateLocation)
        PlainLanguageRow()
        PlainRateRow()
        PlainFeedbackRow(appName = stringResource(com.reyaz.qibla.R.string.app_name))
        MoreApps(modifier = Modifier.padding(horizontal = 24.dp).padding(top = 32.dp))
        PrivacyPolicyLink(modifier = Modifier.padding(top = 24.dp))
    }
}
