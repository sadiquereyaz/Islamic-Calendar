package com.reyaz.islamiccalendar.ui.screen.calendar.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.DragScope
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** Enough pages for Hijri years up to 1999. */
const val MONTH_PAGE_COUNT = 2000 * 12

/** A release slower than this settles on the nearest month instead of the next one. */
private val FLICK_VELOCITY = 300.dp

/**
 * How far [month] is from the middle of the screen, in pages: 0 is centred, 1 is one to the right.
 * While jumping over several months this can briefly be far outside that range.
 */
fun PagerState.distanceTo(month: Int): Float = (month - currentPage) - currentPageOffsetFraction

/** The month under the user's finger and, during a drag, the one coming in. */
fun PagerState.visibleMonths(): List<Int> = when {
    currentPageOffsetFraction > 0f -> listOf(currentPage, currentPage + 1)
    currentPageOffsetFraction < 0f -> listOf(currentPage - 1, currentPage)
    else -> listOf(currentPage)
}

/** True when [month] is lined up with the screen, give or take a rounding error. */
fun PagerState.isCentredOn(month: Int): Boolean = abs(distanceTo(month)) < 0.01f

/**
 * Lets a horizontal drag anywhere on this element move [pagerState] along with the finger.
 *
 * Uses draggable rather than scrollable: scrollable grabs any touch while the pager is moving,
 * which would swallow quick taps on the month arrows.
 */
@Composable
fun Modifier.monthDrag(pagerState: PagerState): Modifier {
    val flickVelocity = with(LocalDensity.current) { FLICK_VELOCITY.toPx() }
    // Dragging towards the start of the line brings in later months.
    val forward = if (LocalLayoutDirection.current == LayoutDirection.Ltr) -1f else 1f
    return draggable(
        state = remember(pagerState, forward) { PagerDragState(pagerState, forward) },
        orientation = Orientation.Horizontal,
        onDragStopped = { velocity -> pagerState.snapToMonth(velocity * forward, flickVelocity) }
    )
}

private class PagerDragState(
    private val pagerState: PagerState,
    private val forward: Float
) : DraggableState {
    override suspend fun drag(dragPriority: MutatePriority, block: suspend DragScope.() -> Unit) {
        pagerState.scroll(dragPriority) {
            val scrollScope = this
            block(object : DragScope {
                override fun dragBy(pixels: Float) {
                    scrollScope.scrollBy(pixels * forward)
                }
            })
        }
    }

    override fun dispatchRawDelta(delta: Float) {
        pagerState.dispatchRawDelta(delta * forward)
    }
}

/** On release, carries on at the finger's speed to the next month or back to the nearest one. */
private suspend fun PagerState.snapToMonth(velocity: Float, flickVelocity: Float) = scroll {
    val pageSize = layoutInfo.pageSize + layoutInfo.pageSpacing
    val target = pageSize * pagesToSnap(currentPageOffsetFraction, velocity, flickVelocity)
    val range = minOf(0f, target)..maxOf(0f, target)
    var scrolled = 0f
    animate(
        initialValue = 0f,
        targetValue = target,
        initialVelocity = velocity,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
    ) { value, _ ->
        // A fast flick can overshoot the spring; never show past the target month.
        val next = value.coerceIn(range)
        scrollBy(next - scrolled)
        scrolled = next
    }
}

/**
 * Pages to move after a release. [offset] is the current page's offset, -0.5 to 0.5, and a
 * positive velocity heads for later months.
 */
internal fun pagesToSnap(offset: Float, velocity: Float, flickVelocity: Float): Float = when {
    velocity > flickVelocity && offset > 0f -> 1f - offset
    velocity < -flickVelocity && offset < 0f -> -1f - offset
    else -> -offset
}
