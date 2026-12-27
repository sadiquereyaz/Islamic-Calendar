package com.reyaz.namaztime.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reyaz.core.location.LocationViewModel
import com.reyaz.core.location.rememberLocationPermission
import com.reyaz.feature.prayertimes.PrayerDate
import com.reyaz.feature.prayertimes.PrayerIcons
import com.reyaz.feature.prayertimes.PrayerTimesCalculator
import com.reyaz.feature.prayertimes.PrayerViewModel
import com.reyaz.feature.prayertimes.day
import com.reyaz.feature.prayertimes.rememberPrayerMoment
import com.reyaz.namaztime.R
import com.reyaz.namaztime.azaan.SoundViewModel
import com.reyaz.namaztime.fasting.FastingViewModel
import com.reyaz.namaztime.masjid.MasjidViewModel
import org.koin.androidx.compose.koinViewModel
import com.reyaz.core.ui.R as UiR
import com.reyaz.feature.prayertimes.R as PrayerR
import com.reyaz.feature.qibla.R as QiblaR

private enum class Page(@get:StringRes val label: Int) {
    PRAYER(PrayerR.string.settings_section_prayer),
    QIBLA(QiblaR.string.qibla),
    SETTINGS(UiR.string.settings)
}

@Composable
private fun Page.icon(): Painter = when (this) {
    Page.PRAYER -> rememberVectorPainter(PrayerIcons.Mosque)
    Page.QIBLA -> painterResource(R.drawable.ic_compass)
    Page.SETTINGS -> rememberVectorPainter(Icons.Outlined.Settings)
}

@Composable
fun NamazApp() {
    var page by rememberSaveable { mutableStateOf(Page.PRAYER) }
    BackHandler(enabled = page != Page.PRAYER) { page = Page.PRAYER }

    val locationViewModel: LocationViewModel = koinViewModel()
    val location by locationViewModel.uiState.collectAsStateWithLifecycle()
    val permission = rememberLocationPermission(locationViewModel)
    val prayerViewModel: PrayerViewModel = koinViewModel()
    val settings by prayerViewModel.settings.collectAsStateWithLifecycle()

    val soundViewModel: SoundViewModel = koinViewModel()
    val sounds by soundViewModel.choices.collectAsStateWithLifecycle()

    val fastingViewModel: FastingViewModel = koinViewModel()
    val fasting by fastingViewModel.state.collectAsStateWithLifecycle()

    val masjidViewModel: MasjidViewModel = koinViewModel()
    val masjids by masjidViewModel.state.collectAsStateWithLifecycle()

    // One sky behind every page. It is night until the place, and so the sun, is known.
    val place = location.location
    val prayerSettings = settings
    val sky = if (place != null && prayerSettings != null) {
        val now = rememberPrayerMoment(prayerSettings, place).now
        val date = PrayerDate.today()
        val today = remember(date, prayerSettings, place) {
            PrayerTimesCalculator.day(date, place.latitude, place.longitude, prayerSettings)
        }
        skyAt(now, today)
    } else {
        Sky.Night
    }
    val top by animateColorAsState(sky.top, tween(1_200), label = "sky top")
    val bottom by animateColorAsState(sky.bottom, tween(1_200), label = "sky bottom")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(top, bottom)))
    ) {
        Crossfade(
            targetState = page,
            label = "page",
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
        ) { shown ->
            when (shown) {
                Page.PRAYER -> PrayerPage(
                    settings = settings,
                    location = location,
                    permission = permission,
                    onRetryLocation = locationViewModel::refresh,
                    sounds = sounds,
                    onReminderChange = prayerViewModel::setReminder,
                    onSoundChange = soundViewModel::setOwn,
                    onReminderTimeChange = masjidViewModel::setReminder,
                    onReminderDaysChange = masjidViewModel::setReminderDays,
                    fasting = fasting,
                    onFastingChange = fastingViewModel::setReminder,
                    masjids = masjids,
                    onSelectMasjid = masjidViewModel::select,
                    onSaveMasjid = masjidViewModel::save,
                    onDeleteMasjid = masjidViewModel::delete
                )

                Page.QIBLA -> QiblaPage(location, permission, locationViewModel::refresh)
                Page.SETTINGS -> SettingsPage(
                    settings = settings,
                    location = location,
                    permission = permission,
                    onUpdateLocation = locationViewModel::refresh,
                    onMethodChange = prayerViewModel::setMethod,
                    onMadhabChange = prayerViewModel::setMadhab,
                    showFastingEveryDay = fasting.everyDay,
                    onShowFastingEveryDayChange = fastingViewModel::setEveryDay,
                    sounds = sounds,
                    onMainSoundChange = soundViewModel::setMain,
                    onOwnSoundChange = soundViewModel::setOwn,
                    onPlayWhenQuietChange = soundViewModel::setPlayWhenQuiet,
                    masjids = masjids,
                    onReminderTimeChange = masjidViewModel::setReminder
                )
            }
        }
        Tabs(selected = page, onSelect = { page = it })
    }
}

/** Three quiet signs. The open one is bright, over a short line in the sun's colour. */
@Composable
private fun Tabs(selected: Page, onSelect: (Page) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .selectableGroup()
    ) {
        Page.entries.forEach { page ->
            val isSelected = page == selected
            val tint by animateColorAsState(Color.White.copy(alpha = if (isSelected) 1f else 0.6f), label = "tab")
            val line by animateColorAsState(if (isSelected) Sun else Color.Transparent, label = "line")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                modifier = Modifier
                    .size(width = 88.dp, height = 60.dp)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(page) })
            ) {
                Icon(page.icon(), contentDescription = stringResource(page.label), tint = tint, modifier = Modifier.size(24.dp))
                Box(Modifier.width(16.dp).height(2.dp).background(line, CircleShape))
            }
        }
    }
}
