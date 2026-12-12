package com.reyaz.islamiccalendar.ui.share

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize

private val MARGIN = 16.dp
private val TITLE_GAP = 12.dp
private val CARD_CORNER = 12.dp

/**
 * Keeps what the calendar screen draws, so it can be shared looking just as it does on screen,
 * including the parts scrolled out of view but without the buttons.
 */
class MonthSnapshot(
    private val title: GraphicsLayer,
    private val grid: GraphicsLayer,
    private val holidays: GraphicsLayer,
    private val output: GraphicsLayer,
    private val background: Color,
    private val cardColor: Color,
    private val density: Density,
    private val layoutDirection: LayoutDirection
) {
    val titleModifier = Modifier.recordInto(title)
    val gridModifier = Modifier.recordInto(grid)
    val holidaysModifier = Modifier.recordInto(holidays)

    suspend fun capture(withHolidays: Boolean): ImageBitmap {
        with(density) {
            val margin = MARGIN.roundToPx()
            val gridTop = margin + title.size.height + TITLE_GAP.roundToPx()
            // The holiday card brings its own margins.
            val gridBottom = gridTop + grid.size.height
            val height = gridBottom + if (withHolidays) holidays.size.height + margin / 2 else margin
            val size = IntSize(grid.size.width + 2 * margin, height)

            output.record(this, layoutDirection, size) {
                drawRect(background)
                translate(margin.toFloat(), margin.toFloat()) { drawLayer(title) }
                drawRoundRect(
                    color = cardColor,
                    topLeft = Offset(margin.toFloat(), gridTop.toFloat()),
                    size = grid.size.toSize(),
                    cornerRadius = CornerRadius(CARD_CORNER.toPx())
                )
                translate(margin.toFloat(), gridTop.toFloat()) { drawLayer(grid) }
                if (withHolidays) translate(0f, gridBottom.toFloat()) { drawLayer(holidays) }
            }
        }
        return output.toImageBitmap()
    }
}

@Composable
fun rememberMonthSnapshot(): MonthSnapshot {
    val title = rememberGraphicsLayer()
    val grid = rememberGraphicsLayer()
    val holidays = rememberGraphicsLayer()
    val output = rememberGraphicsLayer()
    val background = MaterialTheme.colorScheme.surface
    val cardColor = MaterialTheme.colorScheme.surfaceContainer
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    return remember(title, grid, holidays, output, background, cardColor, density, layoutDirection) {
        MonthSnapshot(
            title, grid, holidays, output, background, cardColor, density, layoutDirection
        )
    }
}

private fun Modifier.recordInto(layer: GraphicsLayer): Modifier = drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}
