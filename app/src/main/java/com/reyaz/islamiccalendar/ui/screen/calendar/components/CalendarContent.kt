package com.reyaz.islamiccalendar.ui.screen.calendar.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import kotlinx.coroutines.delay
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reyaz.islamiccalendar.ui.screen.calendar.CalendarUiState

private const val LOADER_DELAY_MILLIS = 200L

/** Orders months across years, to tell which way to slide. */
private val CalendarUiState.Success.monthOrdinal: Int
    get() = data.hijriYear * 12 + data.hijriMonth

@Composable
fun CalendarContent(
    modifier: Modifier = Modifier,
    uiState: CalendarUiState.Success,
    onCellClick: (Int) -> Unit,
    changeMonth: (Int) -> Unit,
    onTodayClick: () -> Unit
) {
    // Saved months load almost instantly, so only show the loader for slower ones.
    var showLoader by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.isLoadingMonth) {
        if (uiState.isLoadingMonth) delay(LOADER_DELAY_MILLIS)
        showLoader = uiState.isLoadingMonth
    }

    CustomCardContainer(
        modifier = modifier
            .fillMaxWidth()
    ) {
        val dayList = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
        // week days row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // week days row
            dayList.forEach { day ->
                Text(
                    text = day,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .weight(1f)
                        .background(
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape
                        )
                        .padding(vertical = 2.dp)

                )
            }

        }
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = uiState,
                contentKey = { it.monthOrdinal },
                transitionSpec = {
                    // A later month comes in from the right, an earlier one from the left.
                    val direction =
                        if (targetState.monthOrdinal > initialState.monthOrdinal) 1 else -1
                    (slideInHorizontally { width -> direction * width } + fadeIn())
                        .togetherWith(slideOutHorizontally { width -> -direction * width } + fadeOut())
                        .using(SizeTransform(clip = true))
                },
                modifier = Modifier.alpha(if (showLoader) 0.4f else 1f),
                label = "month"
            ) { state ->
                MonthGrid(uiState = state, onCellClick = onCellClick)
            }
            if (showLoader) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
            }
        }
        MonthNavigationRow(
            changeMonth = changeMonth,
            // Today is only in the grid when the current Hijri month is on screen, so a
            // missing index means the user has moved to another month.
            showTodayButton = uiState.data.currentHijriMonthDayIndex == null,
            onTodayClick = onTodayClick
        )
    }
}

@Composable
private fun MonthGrid(
    uiState: CalendarUiState.Success,
    onCellClick: (Int) -> Unit
) {
    // Plain rows, not a lazy grid: the whole screen scrolls vertically and a month is
    // at most 6 rows.
    Column(
        modifier = Modifier.padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        uiState.data.dateList.withIndex().chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { (index, calCell) ->
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(80.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (index == uiState.data.currentHijriMonthDayIndex && calCell.isIncluded) MaterialTheme.colorScheme.primary else if (calCell.isIncluded) Color.Unspecified else Color.Transparent,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        border = if (index == uiState.selectedIndex) BorderStroke(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        else BorderStroke(width = 0.dp, color = Color.Transparent),
                        onClick = { onCellClick(index) }
                    ) {
                        Text(
                            text = "${calCell.hijriDate}",
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                            //                            .weight(1f)
                            color = if (calCell.isIncluded) Color.Unspecified else MaterialTheme.colorScheme.outline
                        )

                        Text(
                            text = "(${calCell.gregorianDate})",
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(start = 4.dp)
                            //                                .weight(1f)
                            ,
                            color = MaterialTheme.colorScheme.outline,
                            lineHeight = 12.sp
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Row(
                            modifier = Modifier
                                .align(Alignment.End)
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            repeat(calCell.holidays.size) { index ->
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
//                                        .padding(horizontal = 8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            getPaletteColorByIndex(index)
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthNavigationRow(
    changeMonth: (Int) -> Unit,
    showTodayButton: Boolean,
    onTodayClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalIconButton(onClick = { changeMonth(-1) }) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Previous month"
            )
        }
        if (showTodayButton) {
            TextButton(onClick = onTodayClick) {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(text = "Today", modifier = Modifier.padding(start = 8.dp))
            }
        }
        FilledTonalIconButton(onClick = { changeMonth(1) }) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next month"
            )
        }
    }
}
