package com.reyaz.islamiccalendar.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.reyaz.islamiccalendar.ui.screen.about.AboutScreen
import com.reyaz.islamiccalendar.ui.screen.calendar.CalendarScreen
import com.reyaz.islamiccalendar.ui.screen.calendar.CalendarViewModel
import com.reyaz.islamiccalendar.ui.screen.prayer.PrayerTimesSection
import com.reyaz.islamiccalendar.ui.screen.prayer.PrayerViewModel
import com.reyaz.islamiccalendar.ui.screen.prayer.rememberLocationPermission
import com.reyaz.islamiccalendar.ui.screen.qibla.QiblaScreen
import com.reyaz.islamiccalendar.ui.screen.settings.SettingsScreen
import com.reyaz.islamiccalendar.ui.screen.settings.SettingsViewModel
import org.koin.androidx.compose.koinViewModel
import kotlin.reflect.KClass

private enum class Tab(val route: Route, val routeClass: KClass<out Route>, @StringRes val label: Int) {
    CALENDAR(Route.Calendar, Route.Calendar::class, R.string.nav_calendar),
    QIBLA(Route.Qibla, Route.Qibla::class, R.string.qibla),
    SETTINGS(Route.Settings, Route.Settings::class, R.string.settings)
}

@Composable
private fun Tab.icon(): Painter = when (this) {
    Tab.CALENDAR -> rememberVectorPainter(Icons.Filled.DateRange)
    Tab.QIBLA -> painterResource(R.drawable.ic_compass)
    Tab.SETTINGS -> rememberVectorPainter(Icons.Filled.Settings)
}

@Composable
fun IslamicCalendarApp(
    navController: NavHostController = rememberNavController()
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val currentTab = Tab.entries.firstOrNull { tab -> destination?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true }

    fun openTab(tab: Tab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        // Each screen handles the status bar itself.
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (currentTab != null) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == currentTab,
                            onClick = { openTab(tab) },
                            icon = { Icon(painter = tab.icon(), contentDescription = null) },
                            label = { Text(text = stringResource(tab.label)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Route.Calendar,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable<Route.Calendar> {
                val viewmodel: CalendarViewModel = koinViewModel()
                val uiState by viewmodel.uiState.collectAsStateWithLifecycle()
                val hijriAdjustment by viewmodel.hijriAdjustment.collectAsStateWithLifecycle()
                val showSwipeHint by viewmodel.showSwipeHint.collectAsStateWithLifecycle()
                val prayerViewModel: PrayerViewModel = koinViewModel()
                val prayerState by prayerViewModel.uiState.collectAsStateWithLifecycle()
                val permission = rememberLocationPermission(
                    prayerViewModel,
                    deniedForGood = prayerState.config?.permissionDenied == true
                )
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
                    onAboutClick = {
                        navController.navigate(Route.About) { launchSingleTop = true }
                    },
                    prayerTimes = { date ->
                        PrayerTimesSection(
                            date = date,
                            state = prayerState,
                            permission = permission,
                            onRetryLocation = prayerViewModel::refreshLocation,
                            onOpenSettings = { openTab(Tab.SETTINGS) }
                        )
                    }
                )
            }
            composable<Route.Qibla> {
                val prayerViewModel: PrayerViewModel = koinViewModel()
                val prayerState by prayerViewModel.uiState.collectAsStateWithLifecycle()
                QiblaScreen(
                    prayerState = prayerState,
                    permission = rememberLocationPermission(
                        prayerViewModel,
                        deniedForGood = prayerState.config?.permissionDenied == true
                    ),
                    onRetryLocation = prayerViewModel::refreshLocation,
                    modifier = Modifier.fillMaxSize()
                )
            }
            composable<Route.Settings> {
                val settingsViewModel: SettingsViewModel = koinViewModel()
                val hijriAdjustment by settingsViewModel.hijriAdjustment.collectAsStateWithLifecycle()
                val prayerViewModel: PrayerViewModel = koinViewModel()
                val prayerState by prayerViewModel.uiState.collectAsStateWithLifecycle()
                SettingsScreen(
                    prayerState = prayerState,
                    permission = rememberLocationPermission(
                        prayerViewModel,
                        deniedForGood = prayerState.config?.permissionDenied == true
                    ),
                    onMethodChange = prayerViewModel::setMethod,
                    onMadhabChange = prayerViewModel::setMadhab,
                    onUpdateLocation = prayerViewModel::refreshLocation,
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
    }
}
