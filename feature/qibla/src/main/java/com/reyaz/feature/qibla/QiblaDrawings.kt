package com.reyaz.feature.qibla

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp

/** The colours of the Qibla drawings, so each app draws them in its own. */
@Immutable
data class QiblaColors(
    /** Ticks and letters. */
    val ink: Color,
    /** Only for the Qibla itself. */
    val accent: Color,
    /** The cloth of the prayer mat. */
    val mat: Color,
    val kaaba: Color = Color(0xFF14120F)
)

/**
 * An open ring of fine ticks that turns with the phone. The Kaaba glides along it, and an arc from
 * the top shows how far there is still to turn. The ring lights up when they meet.
 */
@Composable
fun QiblaRing(
    reading: QiblaReading,
    colors: QiblaColors,
    labelStyle: TextStyle,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glow by animateFloatAsState(if (reading.isAligned) 1f else 0f, tween(500), label = "glow")
    val points = stringArrayResource(com.reyaz.core.sensors.R.array.compass_points)
    val measurer = rememberTextMeasurer()
    Box(contentAlignment = Alignment.Center, modifier = modifier.aspectRatio(1f)) {
        Canvas(Modifier.fillMaxSize()) {
            val kaaba = 26.dp.toPx()
            val radius = size.minDimension / 2f - kaaba * 0.8f
            rotate(-reading.heading) {
                for (degree in 0 until 360 step 3) {
                    val strong = degree % 90 == 0
                    val medium = degree % 30 == 0
                    rotate(degree.toFloat()) {
                        drawLine(
                            color = colors.ink.copy(alpha = if (strong) 0.9f else if (medium) 0.55f else 0.22f),
                            start = Offset(center.x, center.y - radius + 14.dp.toPx()),
                            end = Offset(center.x, center.y - radius + (if (medium) 26 else 20).dp.toPx()),
                            strokeWidth = (if (strong) 2f else 1f).dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                for (quarter in 0..3) {
                    val text = measurer.measure(points[quarter * 2], labelStyle)
                    rotate(quarter * 90f) {
                        val middle = Offset(center.x, center.y - radius + 44.dp.toPx())
                        // Letters stay upright while the ring turns.
                        rotate(reading.heading - quarter * 90f, middle) {
                            drawText(
                                text,
                                color = colors.ink.copy(alpha = if (quarter == 0) 0.95f else 0.5f),
                                topLeft = middle - Offset(text.size.width / 2f, text.size.height / 2f)
                            )
                        }
                    }
                }
            }

            val ring = Rect(center, radius)
            drawCircle(colors.ink.copy(alpha = 0.12f), radius, style = Stroke(1.dp.toPx()))
            drawCircle(colors.accent.copy(alpha = 0.10f * glow), radius)
            drawCircle(colors.accent.copy(alpha = glow), radius, style = Stroke(2.dp.toPx()))
            drawArc(
                color = colors.accent.copy(alpha = 0.85f * (1f - glow)),
                startAngle = -90f,
                sweepAngle = reading.turn,
                useCenter = false,
                topLeft = ring.topLeft,
                size = ring.size,
                style = Stroke(2.5f.dp.toPx(), cap = StrokeCap.Round)
            )
            // Where the phone points.
            drawLine(
                color = if (reading.isAligned) colors.accent else colors.ink,
                start = Offset(center.x, center.y - radius - 8.dp.toPx()),
                end = Offset(center.x, center.y - radius + 8.dp.toPx()),
                strokeWidth = 2.5f.dp.toPx(),
                cap = StrokeCap.Round
            )
            rotate(reading.turn) {
                drawKaaba(Offset(center.x, center.y - radius), kaaba, colors)
            }
        }
        content()
    }
}

/** A prayer mat seen from above, turned so that its niche points to the Kaaba. */
@Composable
fun PrayerMat(reading: QiblaReading, colors: QiblaColors, modifier: Modifier = Modifier) {
    val line by animateColorAsState(
        if (reading.isAligned) colors.accent else colors.accent.copy(alpha = 0.55f), tween(500), label = "mat lines"
    )
    Canvas(modifier.aspectRatio(1f)) {
        val length = size.minDimension * 0.74f
        val width = length * 0.56f
        val kaaba = 24.dp.toPx()
        // Where the phone points.
        drawLine(
            color = if (reading.isAligned) colors.accent else colors.ink.copy(alpha = 0.6f),
            start = Offset(center.x, 0f),
            end = Offset(center.x, 12.dp.toPx()),
            strokeWidth = 2.5f.dp.toPx(),
            cap = StrokeCap.Round
        )
        rotate(reading.turn) {
            drawKaaba(Offset(center.x, center.y - size.minDimension / 2f + kaaba), kaaba, colors)
            drawPrayerMat(Rect(Offset(center.x - width / 2f, center.y - length / 2f + kaaba * 0.6f), Size(width, length)), colors.mat, line)
        }
    }
}

/** The prayer mat itself, filling [mat] with its niche at the top. The fringes reach a little beyond. */
fun DrawScope.drawPrayerMat(mat: Rect, cloth: Color, line: Color) {
    val thin = Stroke(1.2f.dp.toPx())
    // Fringe at both ends
    val fringe = 7.dp.toPx()
    val threads = 22
    for (i in 0..threads) {
        val x = mat.left + mat.width * (0.02f + 0.96f * i / threads)
        drawLine(line.copy(alpha = 0.6f), Offset(x, mat.top - fringe), Offset(x, mat.top), 1.dp.toPx())
        drawLine(line.copy(alpha = 0.6f), Offset(x, mat.bottom), Offset(x, mat.bottom + fringe), 1.dp.toPx())
    }
    drawRoundRect(cloth, mat.topLeft, mat.size, CornerRadius(4.dp.toPx()))
    fun frame(inset: Float) = drawRect(line, mat.topLeft + Offset(inset, inset), Size(mat.width - 2 * inset, mat.height - 2 * inset), style = thin)
    val border = mat.width * 0.12f
    frame(mat.width * 0.04f)
    frame(border)
    // A row of small diamonds in the border
    val middle = (mat.width * 0.04f + border) / 2f
    val diamond = mat.width * 0.02f
    fun diamond(at: Offset, r: Float) = drawPath(
        Path().apply {
            moveTo(at.x, at.y - r); lineTo(at.x + r, at.y); lineTo(at.x, at.y + r); lineTo(at.x - r, at.y); close()
        },
        line
    )
    for (i in 0..12) {
        val y = mat.top + middle + (mat.height - 2 * middle) * i / 12f
        diamond(Offset(mat.left + middle, y), diamond)
        diamond(Offset(mat.right - middle, y), diamond)
    }
    for (i in 1..5) {
        val x = mat.left + middle + (mat.width - 2 * middle) * i / 6f
        diamond(Offset(x, mat.top + middle), diamond)
        diamond(Offset(x, mat.bottom - middle), diamond)
    }
    // The niche: a pointed arch, open to the foot of the mat
    val left = mat.left + mat.width * 0.22f
    val right = mat.right - mat.width * 0.22f
    val foot = mat.bottom - mat.width * 0.2f
    val shoulder = mat.top + mat.height * 0.36f
    val tip = mat.top + mat.height * 0.13f
    val arch = Path().apply {
        moveTo(left, foot)
        lineTo(left, shoulder)
        cubicTo(left, shoulder - mat.height * 0.12f, mat.center.x - mat.width * 0.06f, tip + mat.height * 0.05f, mat.center.x, tip)
        cubicTo(mat.center.x + mat.width * 0.06f, tip + mat.height * 0.05f, right, shoulder - mat.height * 0.12f, right, shoulder)
        lineTo(right, foot)
        close()
    }
    drawPath(arch, line.copy(alpha = line.alpha * 0.10f))
    drawPath(arch, line, style = Stroke(1.8f.dp.toPx()))
    // A lamp hanging in it
    val lamp = Offset(mat.center.x, shoulder + mat.height * 0.02f)
    drawLine(line, Offset(mat.center.x, tip), lamp, 1.dp.toPx())
    diamond(lamp, mat.width * 0.045f)
}

/** A black cube with a band in the accent colour. */
fun DrawScope.drawKaaba(at: Offset, size: Float, colors: QiblaColors) {
    val topLeft = at - Offset(size / 2f, size / 2f)
    drawRoundRect(colors.kaaba, topLeft, Size(size, size), CornerRadius(size * 0.14f))
    drawRoundRect(colors.accent, topLeft, Size(size, size), CornerRadius(size * 0.14f), style = Stroke(1.dp.toPx()))
    drawRect(colors.accent, topLeft + Offset(0f, size * 0.24f), Size(size, size * 0.13f))
}
