package com.reyaz.islamiccalendar.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.reyaz.islamiccalendar.ui.screen.about.AboutScreen
import com.reyaz.islamiccalendar.ui.screen.calendar.CalendarScreen
import com.reyaz.islamiccalendar.ui.screen.calendar.CalendarViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun IslamicCalendarApp(
    navController: NavHostController = rememberNavController()
) {
        NavHost(
            navController = navController,
            startDestination = Route.Calendar,
        ) {
            composable<Route.Calendar> {
                val viewmodel : CalendarViewModel = koinViewModel()
                val uiState by viewmodel.uiState.collectAsStateWithLifecycle()
                val hijriAdjustment by viewmodel.hijriAdjustment.collectAsStateWithLifecycle()
                val showSwipeHint by viewmodel.showSwipeHint.collectAsStateWithLifecycle()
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
                    }
                )
            }
            composable<Route.About> {
                AboutScreen(onBack = { navController.popBackStack() })
            }
        }

}