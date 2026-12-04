package com.rideak.shared.designsystem.manga

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rideak.shared.designsystem.RideakColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// The printed page's three gestures, as draw modifiers: the panel (flat fill + ink border + hard
// shadow), the screentone (a grid of ink dots) and the speed lines. Nothing here changes a layout:
// shadows and tilts are drawn, bounds and touch targets stay square.

/**
 * A manga panel: a flat [fill], a thick [RideakColors.line] border and square corners. With [shadow]
 * a hard ink shadow, offset down-right and never blurred, sits under it (drawn outside the bounds).
 */
fun Modifier.panel(
    colors: RideakColors,
    fill: Color = colors.surface,
    shadow: Boolean = false,
    border: Dp = PANEL_BORDER,
): Modifier =
    drawBehind {
        if (shadow) drawRect(colors.shadow, topLeft = Offset(PANEL_SHADOW.toPx(), PANEL_SHADOW.toPx()), size = size)
        drawRect(fill)
        inkFrame(colors.line, border.toPx())
    }

/** Draws the panel's border inside the bounds, so the ink never eats the neighbour's gutter. */
internal fun DrawScope.inkFrame(
    line: Color,
    width: Float,
    topLeft: Offset = Offset.Zero,
    frame: Size = size,
) {
    drawRect(
        line,
        topLeft = Offset(topLeft.x + width / 2, topLeft.y + width / 2),
        size = Size(frame.width - width, frame.height - width),
        style = Stroke(width),
    )
}

/**
 * Screentone: staggered dots of [dot] every [pitch], like the tone sheets glued on a manga page.
 * Drawn behind the content (after the panel fill when chained after [panel]). One drawPoints call.
 */
fun Modifier.screentone(
    dot: Color,
    pitch: Dp = 6.dp,
    radius: Dp = 1.1.dp,
): Modifier =
    drawWithCache {
        val step = pitch.toPx()
        val area = size
        val points = buildList {
            var row = 0
            var y = step / 2
            while (y < area.height) {
                var x = if (row % 2 == 0) step / 2 else step
                while (x < area.width) {
                    add(Offset(x, y))
                    x += step
                }
                y += step * ROW_RATIO
                row++
            }
        }
        val width = radius.toPx() * 2
        onDrawBehind { drawPoints(points, PointMode.Points, dot, strokeWidth = width, cap = StrokeCap.Round) }
    }

/**
 * Speed lines drawn over the content: thin ink wedges rushing from the edges toward a focus point
 * ([focusX], [focusY] as fractions of the size). Their lengths vary but never change between frames.
 */
fun Modifier.speedLines(
    color: Color,
    count: Int = 34,
    focusX: Float = 0.5f,
    focusY: Float = 0.5f,
): Modifier =
    drawWithCache {
        val focus = Offset(size.width * focusX, size.height * focusY)
        val reach = size.maxDimension
        val path = Path()
        repeat(count) { i ->
            val angle = 2 * PI * (i + jitter(i, JITTER_ANGLE)) / count
            val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
            val inner = reach * (INNER_MIN + jitter(i * 7 + 3, INNER_SPREAD)).toFloat()
            val half = (WEDGE_MIN + jitter(i * 5 + 1, WEDGE_SPREAD)).toFloat()
            val side = Offset(-dir.y, dir.x)
            val tip = focus + dir * inner
            val base = focus + dir * reach
            path.moveTo(tip.x, tip.y)
            path.lineTo(base.x + side.x * half * reach / SPREAD_DIVISOR, base.y + side.y * half * reach / SPREAD_DIVISOR)
            path.lineTo(base.x - side.x * half * reach / SPREAD_DIVISOR, base.y - side.y * half * reach / SPREAD_DIVISOR)
            path.close()
        }
        onDrawWithContent {
            drawContent()
            drawPath(path, color)
        }
    }

/** A slant drawn on the content only: the layout and the touch target stay straight. */
fun Modifier.tilted(degrees: Float): Modifier = drawWithContent { rotate(degrees) { this@drawWithContent.drawContent() } }

/** Stable pseudo-random value in [0, scale) for index [i]: the same lines on every frame and every run. */
private fun jitter(
    i: Int,
    scale: Double,
): Double {
    val x = sin(i * HASH_A + HASH_B) * HASH_C
    return (x - kotlin.math.floor(x)) * scale
}

private val PANEL_BORDER = 3.dp
private val PANEL_SHADOW = 4.dp
private const val ROW_RATIO = 0.866f
private const val JITTER_ANGLE = 0.6
private const val INNER_MIN = 0.42
private const val INNER_SPREAD = 0.22
private const val WEDGE_MIN = 0.2
private const val WEDGE_SPREAD = 0.8
private const val SPREAD_DIVISOR = 140f
private const val HASH_A = 12.9898
private const val HASH_B = 4.1414
private const val HASH_C = 43_758.5453
