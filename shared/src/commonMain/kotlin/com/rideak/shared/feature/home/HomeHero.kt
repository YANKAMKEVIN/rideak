package com.rideak.shared.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rideak.shared.designsystem.RideakTheme
import com.rideak.shared.designsystem.manga.NarrationBox
import com.rideak.shared.designsystem.manga.SpeechBubble
import com.rideak.shared.designsystem.manga.panel
import com.rideak.shared.designsystem.manga.speedLines
import com.rideak.shared.resources.Res
import com.rideak.shared.resources.hero_home
import org.jetbrains.compose.resources.painterResource

/**
 * The opening panel of the page: the Home illustration in a thick ink frame, light speed lines rushing
 * toward the city, the rider's speech bubble ("Yo ! Prêt à explorer ?") and a yellow narration
 * cartouche numbering the next episode (the next ride).
 */
@Composable
internal fun HeroPanel(
    episode: Int,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = RideakTheme.colors
    Box(modifier.fillMaxWidth().height(height).panel(colors, shadow = true)) {
        // Illustration generated from the board's Home hero (prompt in docs/assets/hero_home.prompt.txt).
        Image(
            painter = painterResource(Res.drawable.hero_home),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            // Sky + city in the frame, the cyclist bottom-left (mockup framing).
            alignment = BiasAlignment(horizontalBias = 0f, verticalBias = 0.25f),
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(RideakTheme.spacing.panelBorder)
                    .clipToBounds()
                    .speedLines(colors.mangaWhite.copy(alpha = SPEED_ALPHA), focusX = 0.62f, focusY = 0.45f),
        )
        SpeechBubble(Modifier.padding(start = 14.dp, top = 14.dp).semantics(mergeDescendants = true) { heading() }) {
            Text("Yo !", style = RideakTheme.typography.impact.copy(fontSize = 40.sp, lineHeight = 40.sp), color = colors.night)
            Text("Prêt à explorer ?", style = RideakTheme.typography.impact.copy(fontSize = 22.sp, lineHeight = 24.sp), color = colors.night)
        }
        NarrationBox(
            "Épisode $episode",
            Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 14.dp),
            tilt = 1.5f,
        )
    }
}

private const val SPEED_ALPHA = 0.55f
