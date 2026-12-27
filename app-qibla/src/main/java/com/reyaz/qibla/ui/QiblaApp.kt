package com.reyaz.qibla.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reyaz.core.location.LocationViewModel
import com.reyaz.core.location.rememberLocationPermission
import org.koin.androidx.compose.koinViewModel
import com.reyaz.core.sensors.R as SensorsR
import com.reyaz.core.ui.R as UiR
import com.reyaz.feature.qibla.R as QiblaR

private enum class Page(@get:StringRes val label: Int) {
    COMPASS(SensorsR.string.compass),
    MAT(QiblaR.string.prayer_mat),
    CAMERA(QiblaR.string.camera_view),
    SETTINGS(UiR.string.settings)
}

@Composable
fun QiblaApp() {
    var page by rememberSaveable { mutableStateOf(Page.COMPASS) }
    BackHandler(enabled = page != Page.COMPASS) { page = Page.COMPASS }
    val locationViewModel: LocationViewModel = koinViewModel()
    val location by locationViewModel.uiState.collectAsStateWithLifecycle()
    val permission = rememberLocationPermission(locationViewModel)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Crossfade(targetState = page, label = "page", modifier = Modifier.weight(1f)) { shown ->
            when (shown) {
                Page.COMPASS -> QiblaPage(location, permission, locationViewModel::refresh) { CompassPage(it) }
                Page.MAT -> QiblaPage(location, permission, locationViewModel::refresh) { MatPage(it) }
                Page.CAMERA -> QiblaPage(location, permission, locationViewModel::refresh) { CameraPage(it) }
                Page.SETTINGS -> SettingsPage(location, permission, locationViewModel::refresh)
            }
        }
        Tabs(selected = page, onSelect = { page = it })
    }
}

/** Words with a dot of gold over the one that is open. */
@Composable
private fun Tabs(selected: Page, onSelect: (Page) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .selectableGroup()
    ) {
        Page.entries.forEach { page ->
            val isSelected = page == selected
            val color by animateColorAsState(if (isSelected) Ivory else MaterialTheme.colorScheme.onSurfaceVariant, label = "tab")
            val dot by animateColorAsState(if (isSelected) Gold else Color.Transparent, label = "dot")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 64.dp)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(page) })
            ) {
                Box(Modifier.size(4.dp).background(dot, CircleShape))
                Text(
                    text = stringResource(page.label),
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
