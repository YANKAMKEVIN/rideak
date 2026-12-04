package com.rideak.shared.designsystem

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.rideak.shared.designsystem.components.AdventureButton
import com.rideak.shared.designsystem.manga.CapsText
import com.rideak.shared.designsystem.manga.NarrationBox
import com.rideak.shared.designsystem.manga.PageTitle
import com.rideak.shared.designsystem.manga.SpeechBubble
import com.rideak.shared.designsystem.manga.StatPanel
import com.rideak.shared.designsystem.manga.Tag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The page's building blocks: what they show, what they say to a screen reader, what they let a finger do. */
@OptIn(ExperimentalTestApi::class)
class MangaComponentsUiTest {
    @Test
    fun goShoutIsDecorAndTheButtonIsReadByItsLabel() =
        runComposeUiTest {
            var clicked = false
            setContent { RideakTheme { AdventureButton("PARTIR", onClick = { clicked = true }, shout = "GO !") } }
            onNodeWithText("PARTIR").assertHasClickAction().assertHeightIsAtLeast(48.dp).performClick()
            assertTrue(clicked)
            onAllNodesWithText("GO !").assertCountEquals(0)
            onAllNodesWithText("GO !", useUnmergedTree = true).assertCountEquals(0)
        }

    @Test
    fun disabledAdventureButtonIgnoresTaps() =
        runComposeUiTest {
            var clicked = false
            setContent { RideakTheme { AdventureButton("PARTIR", onClick = { clicked = true }, enabled = false, shout = "GO !") } }
            onNodeWithText("PARTIR").performClick()
            assertTrue(!clicked)
        }

    @Test
    fun capsTextShowsCapitalsButReadsTheWords() =
        runComposeUiTest {
            setContent { RideakTheme { CapsText("km parcourus") } }
            onNodeWithText("km parcourus").assertIsDisplayed()
            onAllNodesWithText("KM PARCOURUS").assertCountEquals(0)
        }

    @Test
    fun statPanelIsOneSpokenNumber() =
        runComposeUiTest {
            setContent { RideakTheme { StatPanel("6", "spots", "6 spots favoris", fill = RideakTheme.colors.action) } }
            onNodeWithContentDescription("6 spots favoris").assertIsDisplayed()
            onAllNodesWithText("spots").assertCountEquals(0)
        }

    @Test
    fun pageTitleIsTheScreenHeading() =
        runComposeUiTest {
            setContent { RideakTheme { PageTitle("Profil") } }
            onNode(isHeading() and hasText("Profil")).assertIsDisplayed()
        }

    @Test
    fun speechBubbleNarrationAndTagKeepTheirWords() =
        runComposeUiTest {
            setContent {
                RideakTheme {
                    androidx.compose.foundation.layout.Column {
                        SpeechBubble { Text("Yo !") }
                        NarrationBox("Épisode 3")
                        Tag("+6 zones")
                    }
                }
            }
            onNodeWithText("Yo !").assertIsDisplayed()
            onNodeWithText("Épisode 3").assertIsDisplayed()
            onNodeWithText("+6 zones").assertIsDisplayed()
        }

    @Test
    fun nightSheetSwitchesRideModeToChalkOnNight() =
        runComposeUiTest {
            var paperOutside: Boolean? = null
            var paperInside: Boolean? = null
            setContent {
                RideakTheme {
                    paperOutside = RideakTheme.colors.paper
                    NightSheet { paperInside = RideakTheme.colors.paper }
                }
            }
            waitForIdle()
            assertEquals(true, paperOutside)
            assertEquals(false, paperInside)
        }
}
