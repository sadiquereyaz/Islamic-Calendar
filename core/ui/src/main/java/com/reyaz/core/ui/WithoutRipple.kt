package com.reyaz.core.ui

import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationInstance
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.ripple.LocalRippleTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material.ripple.RippleTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope

/**
 * No ripples in [content], on a tap or a long press. What is pressed dims a little instead. To be used inside
 * MaterialTheme, which sets ripples of its own.
 */
@Composable
fun WithoutRipple(content: @Composable () -> Unit) = CompositionLocalProvider(
    LocalIndication provides PressDim,
    LocalRippleTheme provides NoRipple,
    content = content
)

/** Material's own components always ask for a ripple, so theirs is made invisible. */
private object NoRipple : RippleTheme {
    @Composable
    override fun defaultColor(): Color = Color.Transparent

    @Composable
    override fun rippleAlpha() = RippleAlpha(draggedAlpha = 0f, focusedAlpha = 0f, hoveredAlpha = 0f, pressedAlpha = 0f)
}

private object PressDim : Indication {
    private val paint = Paint().apply { alpha = 0.6f }

    @Composable
    override fun rememberUpdatedInstance(interactionSource: InteractionSource): IndicationInstance {
        val isPressed = interactionSource.collectIsPressedAsState()
        return remember(interactionSource) { Instance(isPressed) }
    }

    private class Instance(private val isPressed: State<Boolean>) : IndicationInstance {
        override fun ContentDrawScope.drawIndication() {
            if (!isPressed.value) return drawContent()
            val canvas = drawContext.canvas
            canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
            drawContent()
            canvas.restore()
        }
    }
}
