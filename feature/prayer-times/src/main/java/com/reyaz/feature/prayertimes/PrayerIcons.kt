package com.reyaz.feature.prayertimes

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Simple 24dp icons for the times of day, drawn here so the module needs no icon library. */
object PrayerIcons {
    private val ink = SolidColor(Color.Black)

    private fun icon(name: String, build: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(build).build()

    private fun ImageVector.Builder.rays(cx: Float, cy: Float, inner: Float, outer: Float, from: Int = 0, to: Int = 360) =
        path(stroke = ink, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
            for (degree in from..to step 45) {
                val angle = degree * PI / 180
                moveTo(cx + inner * sin(angle).toFloat(), cy - inner * cos(angle).toFloat())
                lineTo(cx + outer * sin(angle).toFloat(), cy - outer * cos(angle).toFloat())
            }
        }

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = cx + r, y1 = cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = cx - r, y1 = cy)
        close()
    }

    /** A crescent: a circle with another, offset to the upper right, taken out of it. */
    val Moon: ImageVector by lazy {
        icon("Moon") {
            val r = 8.5f
            val cx = 12f
            val cy = 12f
            val r2 = 7f
            val cx2 = 16.5f
            val cy2 = 8.5f
            // Where the two circles cross, found from the line between their centres.
            val dx = cx2 - cx
            val dy = cy2 - cy
            val d = sqrt(dx * dx + dy * dy)
            val a = (r * r - r2 * r2 + d * d) / (2 * d)
            val h = sqrt(r * r - a * a)
            val mx = cx + a * dx / d
            val my = cy + a * dy / d
            val p1x = mx + h * dy / d
            val p1y = my - h * dx / d
            val p2x = mx - h * dy / d
            val p2y = my + h * dx / d
            path(fill = ink) {
                moveTo(p1x, p1y)
                arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = false, x1 = p2x, y1 = p2y)
                arcTo(r2, r2, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = p1x, y1 = p1y)
                close()
            }
        }
    }

    /** An outlined sun, for midday. */
    val Sun: ImageVector by lazy {
        icon("Sun") {
            path(stroke = ink, strokeLineWidth = 1.8f) { circle(12f, 12f, 4.2f) }
            rays(12f, 12f, 7f, 9.5f)
        }
    }

    /** A filled sun, for the afternoon. */
    val SunFilled: ImageVector by lazy {
        icon("SunFilled") {
            path(fill = ink) { circle(12f, 12f, 4.6f) }
            rays(12f, 12f, 7f, 9.5f)
        }
    }

    /** Half a sun on the horizon, for sunrise and sunset. */
    val Horizon: ImageVector by lazy {
        icon("Horizon") {
            path(fill = ink) {
                moveTo(6.5f, 16f)
                arcTo(5.5f, 5.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 17.5f, y1 = 16f)
                close()
            }
            rays(12f, 16f, 7.5f, 9.8f, from = -90, to = 90)
            path(stroke = ink, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(2.5f, 19f)
                lineTo(21.5f, 19f)
            }
        }
    }

    /** A dome between two minarets with a crescent above. */
    val Mosque: ImageVector by lazy {
        icon("Mosque") {
            path(fill = ink, pathFillType = PathFillType.EvenOdd) {
                // Dome and hall
                moveTo(6f, 21f)
                lineTo(6f, 13f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 18f, y1 = 13f)
                lineTo(18f, 21f)
                close()
                // Door
                moveTo(10.5f, 21f)
                lineTo(10.5f, 17.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 13.5f, y1 = 17.5f)
                lineTo(13.5f, 21f)
                close()
            }
            path(fill = ink) {
                // Minarets
                moveTo(2f, 21f); lineTo(2f, 11f); lineTo(3f, 9f); lineTo(4f, 11f); lineTo(4f, 21f); close()
                moveTo(20f, 21f); lineTo(20f, 11f); lineTo(21f, 9f); lineTo(22f, 11f); lineTo(22f, 21f); close()
                // Finial
                circle(12f, 5.2f, 1.1f)
            }
        }
    }

    /** A fork and knife, for iftar. */
    val Meal: ImageVector by lazy {
        icon("Meal") {
            path(fill = ink) {
                // Fork
                moveTo(5f, 2f); lineTo(6f, 2f); lineTo(6f, 8f); lineTo(7f, 8f); lineTo(7f, 2f); lineTo(8f, 2f)
                lineTo(8f, 8f); lineTo(9f, 8f); lineTo(9f, 2f); lineTo(10f, 2f); lineTo(10f, 9f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 8.25f, y1 = 11.4f)
                lineTo(8.25f, 22f); lineTo(6.75f, 22f); lineTo(6.75f, 11.4f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 5f, y1 = 9f)
                close()
                // Knife
                moveTo(15f, 14f); lineTo(15f, 7f)
                arcTo(4f, 5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 19f, y1 = 2f)
                lineTo(19f, 22f); lineTo(17.25f, 22f); lineTo(17.25f, 14f); close()
            }
        }
    }

    /** A crescent and a star above the horizon, for the dawn prayer. */
    val Dawn: ImageVector by lazy {
        icon("Dawn") {
            path(fill = ink) {
                // Crescent: an outer circle with an offset circle taken out.
                moveTo(10.2f, 3.2f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = false, x1 = 16.8f, y1 = 14.2f)
                arcTo(5.6f, 5.6f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 10.2f, y1 = 3.2f)
                close()
                // Four-point star
                moveTo(18f, 3f)
                lineTo(18.8f, 5.2f)
                lineTo(21f, 6f)
                lineTo(18.8f, 6.8f)
                lineTo(18f, 9f)
                lineTo(17.2f, 6.8f)
                lineTo(15f, 6f)
                lineTo(17.2f, 5.2f)
                close()
            }
            path(stroke = ink, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(3f, 18.5f)
                lineTo(21f, 18.5f)
                moveTo(7f, 21.5f)
                lineTo(17f, 21.5f)
            }
        }
    }

    /** A steaming bowl, for the meal before dawn. */
    val Bowl: ImageVector by lazy {
        icon("Bowl") {
            path(fill = ink) {
                moveTo(2.5f, 12f)
                lineTo(21.5f, 12f)
                arcTo(9.5f, 8f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 2.5f, y1 = 12f)
                close()
                moveTo(8f, 20.5f)
                lineTo(16f, 20.5f)
                lineTo(16f, 22f)
                lineTo(8f, 22f)
                close()
            }
            path(stroke = ink, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round) {
                for (x in listOf(8f, 12f, 16f)) {
                    moveTo(x, 9.5f)
                    curveTo(x - 1.5f, 8f, x + 1.5f, 6.5f, x, 5f)
                    curveTo(x - 1.2f, 4f, x + 0.6f, 3f, x, 2.2f)
                }
            }
        }
    }
}
