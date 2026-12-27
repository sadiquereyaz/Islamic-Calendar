package com.reyaz.islamiccalendar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.reyaz.islamiccalendar.ui.screen.calendar.CalendarUiState
import com.reyaz.islamiccalendar.ui.screen.calendar.components.CalendarContent
import com.reyaz.islamiccalendar.ui.screen.calendar.components.MONTH_PAGE_COUNT
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CalendarPagerWidthTest {
    @get:Rule
    val compose = createComposeRule()

    private var width: Dp by mutableStateOf(0.dp)
    private lateinit var pager: PagerState

    /** A window without a width used to build every remaining month and run out of memory. */
    @Test
    fun aWindowWithoutWidthDoesNotBuildEveryMonth() {
        compose.setContent {
            pager = rememberPagerState(initialPage = FIRST_PAGE) { MONTH_PAGE_COUNT }
            Box(modifier = Modifier.width(width)) {
                CalendarContent(
                    uiState = UI_STATE,
                    pagerState = pager,
                    onCellClick = { _, _ -> },
                    onRetryMonth = {},
                    changeMonth = {},
                    onTodayClick = {}
                )
            }
        }
        // The pages show an endless progress indicator, so waiting for idle would never return.
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeByFrame()
        // Building every month leaves the pager on the very last one.
        assertEquals(FIRST_PAGE, pager.currentPage)

        width = 360.dp
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(listOf(FIRST_PAGE), pager.layoutInfo.visiblePagesInfo.map { it.index })
    }

    private companion object {
        /** Near the end, so a failure is noticed without running the device out of memory. */
        const val FIRST_PAGE = MONTH_PAGE_COUNT - 40
        val UI_STATE = CalendarUiState.Success(todayMonth = FIRST_PAGE, months = emptyMap())
    }
}
