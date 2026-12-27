package com.reyaz.islamiccalendar.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.dp
import com.reyaz.islamiccalendar.data.local.PrefDataStore.PrefDataStore
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.reyaz.islamiccalendar.R
import com.reyaz.core.designsystem.FloatingNavBar
import com.reyaz.core.designsystem.FloatingNavBarSpace
import com.reyaz.core.designsystem.FloatingNavItem
import com.reyaz.islamiccalendar.ui.screen.about.AboutScreen
import com.reyaz.islamiccalendar.ui.screen.calendar.CalendarScreen
import com.reyaz.islamiccalendar.ui.screen.calendar.CalendarViewModel
import com.reyaz.core.location.LocationViewModel
import com.reyaz.core.location.rememberLocationPermission
import com.reyaz.feature.events.Event
import com.reyaz.feature.events.EventDate
import com.reyaz.feature.events.EventEditorSheet
import com.reyaz.feature.events.EventsSection
import com.reyaz.feature.events.EventsViewModel
import com.reyaz.feature.prayertimes.FastingTimes
import com.reyaz.feature.prayertimes.PrayerDate
import com.reyaz.feature.prayertimes.PrayerIcons
import com.reyaz.feature.prayertimes.PrayerScreen
import com.reyaz.islamiccalendar.domain.model.gregorianMonth
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.flowOf
import com.reyaz.feature.prayertimes.PrayerViewModel
import com.reyaz.feature.qibla.QiblaScreen
import androidx.compose.foundation.layout.PaddingValues
import com.reyaz.islamiccalendar.ui.screen.settings.SettingsScreen
import com.reyaz.islamiccalendar.ui.screen.settings.SettingsViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import kotlin.reflect.KClass

private enum class Tab(val route: Route, val routeClass: KClass<out Route>, @StringRes val label: Int) {
    CALENDAR(Route.Calendar, Route.Calendar::class, R.string.nav_calendar),
    PRAYER(Route.Prayer, Route.Prayer::class, com.reyaz.feature.prayertimes.R.string.nav_prayer),
    QIBLA(Route.Qibla, Route.Qibla::class, com.reyaz.feature.qibla.R.string.qibla),
    SETTINGS(Route.Settings, Route.Settings::class, com.reyaz.core.ui.R.string.settings)
}

/** The app opens on whichever of these was used last. */
private val REMEMBERED_TABS = listOf(Tab.CALENDAR, Tab.PRAYER)

@Composable
private fun Tab.icon(): Painter = when (this) {
    Tab.CALENDAR -> rememberVectorPainter(Icons.Filled.DateRange)
    Tab.PRAYER -> rememberVectorPainter(PrayerIcons.Mosque)
    Tab.QIBLA -> painterResource(R.drawable.ic_compass)
    Tab.SETTINGS -> rememberVectorPainter(Icons.Filled.Settings)
}

@Composable
fun IslamicCalendarApp(
    navController: NavHostController = rememberNavController(),
    preferences: PrefDataStore = koinInject()
) {
    // Read once per launch and kept through recreation, so the graph never changes under the user.
    var startTab by rememberSaveable { mutableStateOf<Tab?>(null) }
    LaunchedEffect(Unit) {
        if (startTab == null) {
            val saved = preferences.lastTab()
            startTab = REMEMBERED_TABS.firstOrNull { it.name == saved } ?: Tab.CALENDAR
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val currentTab = Tab.entries.firstOrNull { tab -> destination?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true }

    var lastTab by remember { mutableIntStateOf(0) }
    SideEffect { if (currentTab != null) lastTab = currentTab.ordinal }
    LaunchedEffect(currentTab) {
        if (currentTab in REMEMBERED_TABS) currentTab?.let { preferences.setLastTab(it.name) }
    }

    fun openTab(tab: Tab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // The theme's background sits under every screen, so a tab switch never shows
    // the white window behind Compose.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Only the background shows for the moment it takes to read the saved tab.
        val start = startTab ?: return@Box
        NavHost(
            navController = navController,
            startDestination = start.route,
            modifier = Modifier.fillMaxSize(),
            // No animation: a tab change swaps screens instantly.
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            composable<Route.Calendar> {
                val viewmodel: CalendarViewModel = koinViewModel()
                val uiState by viewmodel.uiState.collectAsStateWithLifecycle()
                val hijriAdjustment by viewmodel.hijriAdjustment.collectAsStateWithLifecycle()
                val showSwipeHint by viewmodel.showSwipeHint.collectAsStateWithLifecycle()
                val eventsViewModel: EventsViewModel = koinViewModel()
                val eventDates by eventsViewModel.datesWithEvents.collectAsStateWithLifecycle()
                val prayerViewModel: PrayerViewModel = koinViewModel()
                val prayerSettings by prayerViewModel.settings.collectAsStateWithLifecycle()
                val locationViewModel: LocationViewModel = koinViewModel()
                val location by locationViewModel.uiState.collectAsStateWithLifecycle()
                // Null when closed; a new event has no id yet.
                var editing by remember { mutableStateOf<Pair<EventDate, Event?>?>(null) }
                CalendarScreen(
                    modifier = Modifier.fillMaxSize(),
                    uiState = uiState,
                    scrollToMonth = viewmodel.scrollToMonth,
                    onMonthVisible = viewmodel::onMonthVisible,
                    onMonthSettled = viewmodel::onMonthSettled,
                    onRetryMonth = viewmodel::loadMonth,
                    onTodayClick = {
                        viewmodel.goToToday()
                    },
                    onCellClick = viewmodel::onCellClick,
                    retry = {
                        viewmodel.retry()
                    },
                    hijriAdjustment = hijriAdjustment,
                    onHijriAdjustmentChange = { days ->
                        viewmodel.setHijriAdjustment(days)
                    },
                    showSwipeHint = showSwipeHint,
                    onSwipeHintDismiss = {
                        viewmodel.onSwipeHintDismissed()
                    },
                    hasEvent = { day ->
                        day.gregorianMonth?.let { EventDate(day.gregorianYear, it, day.gregorianDate) in eventDates } == true
                    },
                    selectedDayContent = { day, isRamadan ->
                        // Keeps its last day while the card closes.
                        var fastingDay by remember { mutableStateOf<PrayerDate?>(null) }
                        LaunchedEffect(day, isRamadan) {
                            if (isRamadan && day != null) fastingDay = PrayerDate(day.year, day.month, day.day)
                        }
                        AnimatedVisibility(
                            visible = isRamadan && fastingDay != null,
                            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                        ) {
                            fastingDay?.let { date ->
                                FastingTimes(
                                    date = date,
                                    settings = prayerSettings,
                                    location = location,
                                    permission = rememberLocationPermission(locationViewModel),
                                    onRetryLocation = locationViewModel::refresh,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                        val date = day?.let { EventDate(it.year, it.month, it.day) }
                        // The card keeps its last list while the next day's events load, and
                        // through its exit, so it only opens or closes when that really changes.
                        var hasEvents by remember { mutableStateOf(false) }
                        var shown by remember { mutableStateOf<Pair<EventDate?, List<Event>>>(null to emptyList()) }
                        LaunchedEffect(date) {
                            (date?.let(eventsViewModel::eventsOn) ?: flowOf(emptyList())).collect { events ->
                                hasEvents = events.isNotEmpty()
                                if (events.isNotEmpty()) shown = date to events
                            }
                        }
                        AnimatedVisibility(
                            visible = hasEvents,
                            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                        ) {
                            EventsSection(
                                date = shown.first,
                                events = shown.second,
                                onEventClick = { event -> editing = event.date to event },
                                // Grows or shrinks when the next day has more or fewer events.
                                modifier = Modifier.animateContentSize()
                            )
                        }
                    },
                    floatingActionButton = { day ->
                        if (day != null) {
                            FloatingActionButton(onClick = { editing = EventDate(day.year, day.month, day.day) to null }) {
                                Icon(Icons.Filled.Add, contentDescription = stringResource(com.reyaz.feature.events.R.string.add_event))
                            }
                        }
                    }
                )
                editing?.let { (date, event) ->
                    EventEditorSheet(
                        event = event,
                        date = date,
                        onSave = { saved ->
                            eventsViewModel.save(saved)
                            editing = null
                        },
                        onDelete = { deleted ->
                            eventsViewModel.delete(deleted)
                            editing = null
                        },
                        onDismiss = { editing = null }
                    )
                }
            }
            composable<Route.Prayer> {
                val prayerViewModel: PrayerViewModel = koinViewModel()
                val prayerSettings by prayerViewModel.settings.collectAsStateWithLifecycle()
                val locationViewModel: LocationViewModel = koinViewModel()
                val location by locationViewModel.uiState.collectAsStateWithLifecycle()
                val settingsViewModel: SettingsViewModel = koinViewModel()
                val hijriAdjustment by settingsViewModel.hijriAdjustment.collectAsStateWithLifecycle()
                PrayerScreen(
                    settings = prayerSettings,
                    location = location,
                    permission = rememberLocationPermission(locationViewModel),
                    onRetryLocation = locationViewModel::refresh,
                    onReminderChange = prayerViewModel::setReminder,
                    hijriAdjustment = hijriAdjustment,
                    onOpenSettings = { openTab(Tab.SETTINGS) },
                    contentPadding = PaddingValues(bottom = FloatingNavBarSpace),
                    modifier = Modifier.fillMaxSize()
                )
            }
            composable<Route.Qibla> {
                val locationViewModel: LocationViewModel = koinViewModel()
                val location by locationViewModel.uiState.collectAsStateWithLifecycle()
                QiblaScreen(
                    location = location,
                    permission = rememberLocationPermission(locationViewModel),
                    onRetryLocation = locationViewModel::refresh,
                    contentPadding = PaddingValues(bottom = FloatingNavBarSpace),
                    modifier = Modifier.fillMaxSize()
                )
            }
            composable<Route.Settings> {
                val settingsViewModel: SettingsViewModel = koinViewModel()
                val hijriAdjustment by settingsViewModel.hijriAdjustment.collectAsStateWithLifecycle()
                val prayerViewModel: PrayerViewModel = koinViewModel()
                val prayerSettings by prayerViewModel.settings.collectAsStateWithLifecycle()
                val locationViewModel: LocationViewModel = koinViewModel()
                val location by locationViewModel.uiState.collectAsStateWithLifecycle()
                SettingsScreen(
                    prayerSettings = prayerSettings,
                    location = location,
                    permission = rememberLocationPermission(locationViewModel),
                    onMethodChange = prayerViewModel::setMethod,
                    onMadhabChange = prayerViewModel::setMadhab,
                    onUpdateLocation = locationViewModel::refresh,
                    hijriAdjustment = hijriAdjustment,
                    onHijriAdjustmentChange = settingsViewModel::setHijriAdjustment,
                    onAboutClick = { navController.navigate(Route.About) { launchSingleTop = true } },
                    modifier = Modifier.fillMaxSize()
                )
            }
            composable<Route.About> {
                AboutScreen(onBack = { navController.popBackStack() })
            }
        }

        AnimatedVisibility(
            visible = currentTab != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val items = Tab.entries.map { FloatingNavItem(stringResource(it.label), it.icon()) }
            FloatingNavBar(
                items = items,
                // Keeps the last tab while the bar slides away.
                selectedIndex = currentTab?.ordinal ?: lastTab,
                onSelect = { openTab(Tab.entries[it]) }
            )
        }
    }
}
