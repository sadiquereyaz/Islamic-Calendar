package com.reyaz.islamiccalendar.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val MONTH_CHANGE_MILLIS = 450

private data class MonthTitle(val title: String, val subtitle: String?, val monthOrdinal: Int)

/**
 * The Hijri month with the selected Gregorian date below it. When the month changes, the Hijri
 * name rolls like a wheel and the Gregorian date slides sideways with the calendar. Picking
 * another day in the same month only updates the text.
 */
@Composable
fun AnimatedMonthTitle(
    title: String,
    subtitle: String?,
    monthOrdinal: Int,
    modifier: Modifier = Modifier
) {
    val transition = updateTransition(MonthTitle(title, subtitle, monthOrdinal), label = "month")
    // 1 for a later month, -1 for an earlier one.
    val direction = with(transition.segment) {
        if (targetState.monthOrdinal >= initialState.monthOrdinal) 1 else -1
    }

    Column(modifier = modifier) {
        transition.AnimatedContent(
            contentKey = { it.monthOrdinal },
            transitionSpec = {
                // The wheel below moves and fades the text itself; a fade here would clip it.
                EnterTransition.None
                    .togetherWith(ExitTransition.None)
                    .using(SizeTransform(clip = false))
            }
        ) { month ->
            // Position on the wheel: 0 faces the user, 90 degrees either way is out of sight.
            val angle by this.transition.animateFloat(
                transitionSpec = { tween(MONTH_CHANGE_MILLIS) },
                label = "wheelAngle"
            ) { state ->
                when (state) {
                    EnterExitState.PreEnter -> -90f * direction
                    EnterExitState.Visible -> 0f
                    EnterExitState.PostExit -> 90f * direction
                }
            }
            Text(
                text = month.title,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    val radians = angle * PI.toFloat() / 180f
                    rotationX = angle
                    translationY = -sin(radians) * size.height
                    alpha = cos(radians).coerceIn(0f, 1f)
                }
            )
        }
        transition.AnimatedContent(
            contentKey = { it.monthOrdinal },
            transitionSpec = {
                (slideInHorizontally(tween(MONTH_CHANGE_MILLIS)) { width -> direction * width } +
                    fadeIn(tween(MONTH_CHANGE_MILLIS)))
                    .togetherWith(
                        slideOutHorizontally(tween(MONTH_CHANGE_MILLIS)) { width -> -direction * width } +
                            fadeOut(tween(MONTH_CHANGE_MILLIS))
                    )
                    .using(SizeTransform(clip = false))
            },
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
        ) { month ->
            month.subtitle?.let { Text(text = it, fontSize = 16.sp, maxLines = 1) }
        }
    }
}
