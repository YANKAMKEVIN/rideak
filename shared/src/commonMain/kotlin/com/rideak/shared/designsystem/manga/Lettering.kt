package com.rideak.shared.designsystem.manga

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rideak.shared.designsystem.RideakTheme

// The page's lettering: speech bubbles, narration cartouches, capital labels, page titles and tags.

/**
 * A speech bubble: Manga White, thick ink outline, a tail toward the bottom left, slanted by [tilt]
 * degrees. The slant is only drawn: the text is laid out and read straight.
 */
@Composable
fun SpeechBubble(
    modifier: Modifier = Modifier,
    tilt: Float = -4f,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = RideakTheme.colors
    Column(
        modifier
            .tilted(tilt)
            .drawWithCache {
                val line = BUBBLE_LINE.toPx()
                val radius = minOf(size.height / 2, BUBBLE_RADIUS.toPx())
                val body = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius))) }
                val tailX = size.width * TAIL_AT
                val tail =
                    Path().apply {
                        moveTo(tailX, size.height - line * 2)
                        lineTo(tailX - TAIL_REACH.toPx() * 0.9f, size.height + TAIL_REACH.toPx())
                        lineTo(tailX + TAIL_BASE.toPx(), size.height - line * 2)
                        close()
                    }
                val bubble = Path.combine(PathOperation.Union, body, tail)
                onDrawBehind {
                    drawPath(bubble, colors.mangaWhite)
                    drawPath(bubble, colors.night, style = Stroke(line))
                }
            }.padding(horizontal = 22.dp, vertical = 12.dp),
        content = content,
    )
}

/**
 * Narration cartouche: a flat yellow box in an ink frame, Inter 800 capitals, the voice-over of the
 * page. Read as written (not spelled letter by letter).
 */
@Composable
fun NarrationBox(
    text: String,
    modifier: Modifier = Modifier,
    fill: Color = RideakTheme.colors.reward,
    tilt: Float = 0f,
) {
    val colors = RideakTheme.colors
    Box(
        modifier
            .tilted(tilt)
            .panel(colors, fill = fill, shadow = true, border = CARTOUCHE_LINE)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        CapsText(text, color = colors.onAccent)
    }
}

/**
 * Inter 800 capitals for labels. The screen shows capitals; accessibility and tests keep the words
 * as written, so a screen reader reads "Sorties", not "S-O-R-T-I-E-S".
 */
@Composable
fun CapsText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = RideakTheme.colors.textPrimary,
    style: TextStyle = RideakTheme.typography.caps,
    maxLines: Int = 2,
    fit: Boolean = false,
) {
    BasicText(
        text.uppercase(),
        style = style.copy(color = color),
        maxLines = if (fit) 1 else maxLines,
        softWrap = !fit,
        overflow = if (fit) TextOverflow.Clip else TextOverflow.Ellipsis,
        // fit: one line that shrinks down to 8 sp rather than being cut (narrow 320 dp screens).
        autoSize = if (fit) TextAutoSize.StepBased(FIT_MIN, style.fontSize, FIT_STEP) else null,
        modifier = modifier.clearAndSetSemantics { this.text = AnnotatedString(text) },
    )
}

/**
 * A page title in Bangers, over a slanted yellow stroke like a marker on the panel. It is the screen's
 * heading for accessibility.
 */
@Composable
fun PageTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = RideakTheme.colors
    Text(
        text,
        style = RideakTheme.typography.impact.copy(fontSize = 40.sp, lineHeight = 44.sp),
        color = colors.textPrimary,
        modifier =
            modifier
                .drawBehind {
                    val top = size.height * MARKER_TOP
                    rotate(MARKER_TILT) {
                        val bleed = MARKER_BLEED.toPx()
                        drawRect(colors.reward, topLeft = Offset(-bleed, top), size = Size(size.width + 2 * bleed, size.height * MARKER_HEIGHT))
                    }
                }.semantics { heading() },
    )
}

/** A small square tag ("+6 zones", "Débloqué"): flat fill, ink frame, ink Inter 800. */
@Composable
fun Tag(
    text: String,
    modifier: Modifier = Modifier,
    fill: Color = RideakTheme.colors.reward,
) {
    val colors = RideakTheme.colors
    Text(
        text,
        style = RideakTheme.typography.caps.copy(fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.sp),
        color = colors.onAccent,
        modifier =
            modifier
                .panel(colors, fill = fill, border = TAG_LINE)
                .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

private val BUBBLE_LINE = 3.dp
private val BUBBLE_RADIUS = 26.dp
private val TAIL_REACH = 18.dp
private val TAIL_BASE = 18.dp
private const val TAIL_AT = 0.22f
private val CARTOUCHE_LINE = 2.5.dp
private val TAG_LINE = 2.dp
private const val MARKER_TOP = 0.55f
private const val MARKER_HEIGHT = 0.32f
private const val MARKER_TILT = -1.5f
private val MARKER_BLEED = 4.dp
private val FIT_MIN = 8.sp
private val FIT_STEP = 0.5.sp
