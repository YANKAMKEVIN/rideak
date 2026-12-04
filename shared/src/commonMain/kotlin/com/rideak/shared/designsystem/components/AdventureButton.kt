package com.rideak.shared.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rideak.shared.designsystem.RideakTheme
import com.rideak.shared.designsystem.manga.inkFrame
import com.rideak.shared.designsystem.manga.tilted
import com.rideak.shared.platform.rememberReducedMotion
import kotlinx.coroutines.delay

/**
 * The one primary call to action of a screen ("PARTIR À L'AVENTURE"): a red manga panel slanted by a
 * couple of degrees, thick ink border, hard ink shadow. Pressing sinks it into its shadow.
 *
 * With a [shout] ("GO !") the button yells it in white Bangers before its label; the shout beats gently
 * and holds still when the system asks for less motion. The shout is decor: the button is read and
 * found by its [text] only. The slant is drawn: bounds and touch target stay straight.
 */
@Composable
fun AdventureButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    minHeight: Dp = 72.dp,
    shout: String? = null,
) {
    val colors = RideakTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed) 1f else 0f, tween(PRESS_MS))
    val fill = if (enabled) colors.action else colors.surfaceSunken
    val ink = if (enabled) colors.onAccent else colors.textSecondary
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .tilted(TILT)
            .drawBehind {
                val drop = SHADOW.toPx()
                val travel = Offset(drop * sink, drop * sink)
                drawRect(colors.shadow, topLeft = Offset(drop, drop), size = size)
                drawRect(fill, topLeft = travel, size = size)
                inkFrame(colors.shadow, BORDER.toPx(), topLeft = travel)
            }.clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .graphicsLayer {
                translationX = SHADOW.toPx() * sink
                translationY = SHADOW.toPx() * sink
            }.padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
    ) {
        when {
            shout != null -> Shout(shout, beating = enabled)
            icon != null -> Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(36.dp))
        }
        // Night on Action Red: 5.6:1, AA at any size.
        Text(text = text, style = RideakTheme.typography.action, color = ink, textAlign = TextAlign.Center)
    }
}

/** "GO !" in white Bangers with a hard ink shadow; one short beat every second and a half. */
@Composable
private fun Shout(
    shout: String,
    beating: Boolean,
) {
    val colors = RideakTheme.colors
    val still = rememberReducedMotion() || !beating
    val beat = remember { Animatable(1f) }
    if (!still) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(BEAT_PAUSE_MS)
                beat.animateTo(BEAT_SCALE, tween(BEAT_UP_MS))
                beat.animateTo(1f, tween(BEAT_DOWN_MS))
            }
        }
    }
    Text(
        shout,
        style =
            RideakTheme.typography.impact.copy(
                fontSize = 34.sp,
                lineHeight = 36.sp,
                shadow = Shadow(colors.shadow, Offset(SHOUT_DROP, SHOUT_DROP), blurRadius = 0f),
            ),
        color = Color.White,
        modifier =
            Modifier
                .graphicsLayer {
                    scaleX = beat.value
                    scaleY = beat.value
                }.clearAndSetSemantics {},
    )
}

private const val TILT = -2f
private val BORDER = 3.dp
private val SHADOW = 5.dp
private const val PRESS_MS = 70
private const val SHOUT_DROP = 5f
private const val BEAT_PAUSE_MS = 1_400L
private const val BEAT_UP_MS = 110
private const val BEAT_DOWN_MS = 220
private const val BEAT_SCALE = 1.12f
