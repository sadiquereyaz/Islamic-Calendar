package com.reyaz.islamiccalendar.ui.screen.calendar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.reyaz.islamiccalendar.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.reyaz.islamiccalendar.domain.model.CalDate
import com.reyaz.islamiccalendar.ui.screen.calendar.CalendarUiState
import com.reyaz.islamiccalendar.ui.screen.calendar.MonthPage
import kotlin.math.abs
import kotlin.math.roundToInt

private const val LOADER_DELAY_MILLIS = 200L

/** Holidays are on hold for now: the section and the dots on each day are not shown. */
const val SHOW_HOLIDAYS = false

private val CELL_HEIGHT = 56.dp
private val CELL_SPACING = 4.dp
private val GRID_PADDING = 8.dp
private const val DEFAULT_ROWS = 5

/** Weeks start on Monday. */
private const val FRIDAY_COLUMN = 4
private val CELL_SHAPE = RoundedCornerShape(6.dp)

private fun gridHeight(rows: Int): Dp =
    CELL_HEIGHT * rows + CELL_SPACING * (rows - 1) + GRID_PADDING * 2

@Composable
fun CalendarContent(
    modifier: Modifier = Modifier,
    gridModifier: Modifier = Modifier,
    uiState: CalendarUiState.Success,
    pagerState: PagerState,
    onCellClick: (month: Int, cellIndex: Int) -> Unit,
    onRetryMonth: (Int) -> Unit,
    changeMonth: (Int) -> Unit,
    onTodayClick: () -> Unit,
    /** Whether the user added an event on the day, which shows a dot. */
    hasEvent: (CalDate) -> Boolean = { false }
) {
    CustomCardContainer(
        modifier = modifier
            .fillMaxWidth()
    ) {
        val dayList = stringArrayResource(R.array.weekdays_short)
        Column(modifier = gridModifier) {
            // week days row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // week days row
                dayList.forEachIndexed { column, day ->
                    Text(
                        text = day,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .weight(1f)
                            .background(
                                color = if (column == FRIDAY_COLUMN) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
                                shape = CircleShape
                            )
                            .padding(vertical = 2.dp)

                    )
                }

            }
            HorizontalPager(
                state = pagerState,
                // The whole screen handles the drag, see monthDrag.
                userScrollEnabled = false,
                // Build the neighbouring months in advance, so a drag starts without a hitch.
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.layout { measurable, constraints ->
                    // A window can briefly have no width. The pager would then build every
                    // remaining month at once, because none of them fills any of the screen.
                    if (constraints.maxWidth == 0) return@layout layout(0, 0) {}

                    // Between a 5 and a 6 week month the height changes along with the drag.
                    fun heightOf(month: Int): Float {
                        val rows = uiState.loaded(month)?.let { it.data.dateList.size / 7 } ?: DEFAULT_ROWS
                        return gridHeight(rows).toPx()
                    }

                    val months = pagerState.visibleMonths()
                    val height = lerp(
                        heightOf(months.first()),
                        heightOf(months.last()),
                        abs(pagerState.distanceTo(months.first())).coerceIn(0f, 1f)
                    ).roundToInt()
                    val placeable = measurable.measure(
                        constraints.copy(minHeight = height, maxHeight = height)
                    )
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }
            ) { month ->
                when (val page = uiState.months[month]) {
                    is MonthPage.Loaded -> MonthGrid(
                        page = page,
                        hasEvent = hasEvent,
                        onCellClick = { index -> onCellClick(month, index) }
                    )

                    is MonthPage.Failed -> MonthMessage {
                        Text(
                            text = stringResource(R.string.error_loading),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.error
                        )
                        TextButton(onClick = { onRetryMonth(month) }) { Text(text = stringResource(R.string.retry)) }
                    }

                    null -> MonthMessage { CircularProgressIndicator(modifier = Modifier.size(32.dp)) }
                }
            }
        }
        MonthNavigationRow(
            changeMonth = changeMonth,
            pagerState = pagerState,
            todayMonth = uiState.todayMonth,
            onTodayClick = onTodayClick
        )
    }
}

/** Centred content for a month that has no grid to show, as tall as a usual month. */
@Composable
private fun MonthMessage(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(gridHeight(DEFAULT_ROWS))
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

@Composable
private fun MonthGrid(
    page: MonthPage.Loaded,
    hasEvent: (CalDate) -> Boolean,
    onCellClick: (Int) -> Unit
) {
    // Plain rows, not a lazy grid: the whole screen scrolls vertically and a month is
    // at most 6 rows.
    Column(
        // Keeps its full height while the card is still growing or shrinking.
        modifier = Modifier
            .wrapContentHeight(align = Alignment.Top, unbounded = true)
            .padding(GRID_PADDING),
        verticalArrangement = Arrangement.spacedBy(CELL_SPACING)
    ) {
        page.data.dateList.withIndex().chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(CELL_SPACING)) {
                week.forEach { (index, calCell) ->
                    DayCell(
                        day = calCell,
                        isToday = index == page.data.currentHijriMonthDayIndex && calCell.isIncluded,
                        isFriday = index % 7 == FRIDAY_COLUMN,
                        isSelected = index == page.selectedIndex,
                        hasEvent = calCell.isIncluded && hasEvent(calCell),
                        onClick = { onCellClick(index) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** Built from plain layouts rather than a Card, because up to 126 of these exist at once. */
@Composable
private fun DayCell(
    day: CalDate,
    isToday: Boolean,
    isFriday: Boolean,
    isSelected: Boolean,
    hasEvent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val background = when {
        isToday -> colors.primary
        // Fainter in a neighbouring month, so the column is unbroken but still reads as disabled.
        isFriday -> colors.tertiaryContainer.let { if (day.isIncluded) it else it.copy(alpha = 0.35f) }
        day.isIncluded -> colors.surfaceVariant
        else -> Color.Transparent
    }
    Column(
        modifier = modifier
            .height(CELL_HEIGHT)
            .clip(CELL_SHAPE)
            .background(background)
            .then(if (isSelected) Modifier.border(2.dp, colors.primary, CELL_SHAPE) else Modifier)
            .clickable(onClick = onClick)
            .padding(top = 4.dp, bottom = 4.dp)
    ) {
        Text(
            text = "${day.hijriDate}",
            fontSize = 14.sp,
            color = when {
                isToday -> colors.onPrimary
                day.isIncluded -> colors.onSurface
                else -> colors.outline
            },
            modifier = Modifier.padding(start = 4.dp)
        )
        Text(
            text = "(${day.gregorianDate})",
            fontSize = 12.sp,
            lineHeight = 12.sp,
            color = colors.outline,
            modifier = Modifier.padding(start = 4.dp)
        )
        if (SHOW_HOLIDAYS && day.holidays.isNotEmpty()) {
            Spacer(modifier = Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                repeat(day.holidays.size) { index ->
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(getPaletteColorByIndex(index), CircleShape)
                    )
                }
            }
        }
        if (hasEvent) {
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .padding(start = 6.dp)
                    .size(6.dp)
                    .background(if (isToday) colors.onPrimary else colors.primary, CircleShape)
            )
        }
    }
}

@Composable
private fun MonthNavigationRow(
    changeMonth: (Int) -> Unit,
    pagerState: PagerState,
    todayMonth: Int,
    onTodayClick: () -> Unit
) {
    // Fades with the drag as today's month leaves or comes back.
    val showTodayButton by remember(pagerState, todayMonth) {
        derivedStateOf { !pagerState.isCentredOn(todayMonth) }
    }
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
                contentDescription = stringResource(R.string.previous_month)
            )
        }
        if (showTodayButton) {
            OutlinedButton(
                onClick = onTodayClick,
                modifier = Modifier.graphicsLayer {
                    alpha = abs(pagerState.distanceTo(todayMonth)).coerceAtMost(1f)
                }
            ) {
                Text(text = stringResource(R.string.today))
            }
        }
        FilledTonalIconButton(onClick = { changeMonth(1) }) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.next_month)
            )
        }
    }
}
