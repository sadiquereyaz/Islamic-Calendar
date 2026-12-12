package com.reyaz.islamiccalendar.ui.screen.calendar.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reyaz.islamiccalendar.ui.screen.calendar.CalendarUiState
import com.reyaz.islamiccalendar.ui.text.hijriMonthNames
import com.reyaz.islamiccalendar.ui.text.rememberGregorianMonthNamer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val DAY_CHANGE_MILLIS = 450

/** Wheel radius as a share of the title's width. */
private const val WHEEL_RADIUS = 0.6f

/**
 * The Hijri month with the selected Gregorian date below it, both moving with the calendar:
 * the Hijri name turns like a wheel seen from the side, and the Gregorian date slides.
 */
@Composable
fun MonthPagerTitle(
    uiState: CalendarUiState.Success,
    pagerState: PagerState,
    modifier: Modifier = Modifier
) {
    val months by remember(pagerState) { derivedStateOf { pagerState.visibleMonths() } }
    val monthNames = hijriMonthNames()
    val gregorianMonthName = rememberGregorianMonthNamer()
    // Later months come in from the left in a right-to-left language.
    val towardsLater = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val titleWidth = with(LocalDensity.current) { maxWidth.toPx() }
        // Keeps a long name clear of the buttons beside it.
        val nameWidth = with(LocalDensity.current) { (maxWidth - 12.dp).toPx() }
        val radius = titleWidth * WHEEL_RADIUS
        Column {
            Box {
                months.forEach { month ->
                    key(month) {
                        // A neighbouring month's day can be selected without leaving this month.
                        val shownMonth = uiState.loaded(month)?.selectedMonthOrdinal ?: month
                        Box(Modifier.wheel(radius) { pagerState.distanceTo(month) * 90f * towardsLater }) {
                            HijriMonthName(
                                monthTitle = { uiState.hijriMonthYear(it, monthNames) },
                                month = shownMonth,
                                maxNameWidth = nameWidth,
                                radius = radius,
                                towardsLater = towardsLater
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
            ) {
                months.forEach { month ->
                    key(month) {
                        Text(
                            text = uiState.loaded(month)?.selectedGregorianDate(gregorianMonthName).orEmpty(),
                            fontSize = 16.sp,
                            maxLines = 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val distance = pagerState.distanceTo(month)
                                    translationX = distance * size.width * towardsLater
                                    alpha = (1f - abs(distance)).coerceIn(0f, 1f)
                                }
                        )
                    }
                }
            }
        }
    }
}

/** Turns the wheel on its own when picking a day changes the month without a drag. */
@Composable
private fun HijriMonthName(
    monthTitle: (month: Int) -> String,
    month: Int,
    maxNameWidth: Float,
    radius: Float,
    towardsLater: Float
) {
    val textMeasurer = rememberTextMeasurer()
    val style = LocalTextStyle.current.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)
    val transition = updateTransition(month, label = "selectedMonth")
    val direction = with(transition.segment) { if (targetState >= initialState) towardsLater else -towardsLater }

    transition.AnimatedContent(
        transitionSpec = {
            EnterTransition.None
                .togetherWith(ExitTransition.None)
                .using(SizeTransform(clip = false))
        }
    ) { shownMonth ->
        val angle by this.transition.animateFloat(
            transitionSpec = { tween(DAY_CHANGE_MILLIS) },
            label = "wheelAngle"
        ) { state ->
            when (state) {
                EnterExitState.PreEnter -> 90f * direction
                EnterExitState.Visible -> 0f
                EnterExitState.PostExit -> -90f * direction
            }
        }
        val name = monthTitle(shownMonth)
        // Shrinks a long name, so its year is never cut off.
        val fit = remember(name, style, maxNameWidth) {
            val width = textMeasurer.measure(name, style, maxLines = 1, softWrap = false).size.width
            if (width > maxNameWidth) maxNameWidth / width * 0.98f else 1f
        }
        Text(
            text = name,
            style = style,
            fontSize = style.fontSize * fit,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.wheel(radius) { angle }
        )
    }
}

/**
 * Places content on a wheel with a vertical axle: 0 degrees faces the user, and 90 degrees
 * to the right or left is edge-on and out of sight.
 */
private fun Modifier.wheel(radius: Float, angle: () -> Float): Modifier = graphicsLayer {
    val degrees = angle().coerceIn(-90f, 90f)
    val radians = degrees * PI.toFloat() / 180f
    rotationY = degrees
    translationX = sin(radians) * radius
    alpha = cos(radians).coerceIn(0f, 1f)
}
