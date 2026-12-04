package com.rideak.shared.designsystem.manga

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rideak.shared.designsystem.RideakColors
import com.rideak.shared.designsystem.RideakTheme

/** Ink readable on [fill]: the page's text colour on a plain panel, Night on any palette fill. */
fun RideakColors.inkOn(fill: Color): Color = if (fill == surface || fill == background) textPrimary else onAccent

/** Dots of a screentone that stay behind text: light enough for ink lettering to keep its contrast. */
val RideakColors.tone: Color get() = line.copy(alpha = TONE_ALPHA)

/**
 * One number of the page: the value in Bangers, its label in Inter 800 capitals, inside a panel.
 * [fill] gives a flat palette fill, [toned] lays a screentone; the value shrinks rather than being cut
 * on a narrow screen. Read as [spoken].
 */
@Composable
fun StatPanel(
    value: String,
    label: String,
    spoken: String,
    modifier: Modifier = Modifier,
    fill: Color = RideakTheme.colors.surface,
    toned: Boolean = false,
    icon: ImageVector? = null,
) {
    val colors = RideakTheme.colors
    val ink = colors.inkOn(fill)
    Column(
        modifier
            .panel(colors, fill = fill)
            .then(if (toned) Modifier.screentone(colors.tone) else Modifier)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .clearAndSetSemantics { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            value,
            style = RideakTheme.typography.impact.copy(fontSize = VALUE_MAX.sp, lineHeight = VALUE_LINE.sp, color = ink, textAlign = TextAlign.Center),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(VALUE_MIN.sp, VALUE_MAX.sp, 1.sp),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            CapsText(label, color = ink, fit = true, modifier = Modifier.weight(1f, fill = false))
            if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(14.dp))
        }
    }
}

private const val TONE_ALPHA = 0.2f
private const val VALUE_MAX = 34
private const val VALUE_MIN = 18
private const val VALUE_LINE = 36
