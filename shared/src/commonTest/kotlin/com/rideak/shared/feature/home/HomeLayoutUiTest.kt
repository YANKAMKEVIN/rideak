package com.rideak.shared.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rideak.shared.designsystem.RideakTheme
import com.rideak.shared.feature.map.Counter
import com.rideak.shared.feature.territory.TerritoryProgress
import kotlin.test.Test
import kotlin.test.assertTrue

/** The home page on the narrowest phone we support and on a lying phone: nothing cut, every target reachable. */
@OptIn(ExperimentalTestApi::class)
class HomeLayoutUiTest {
    private val state =
        HomeUiState(
            totalDistanceMeters = 123_400.0,
            rideCount = 42,
            spotCount = 128,
            exploredCells = 1_234,
            territory = TerritoryProgress("Cergy-Pontoise", 347, 391),
            categories =
                mapOf(
                    HomeCategory.PARKS to Counter(17, 17),
                    HomeCategory.RIVERS to Counter(6, 6),
                    HomeCategory.CITIES to Counter(13, 13),
                    HomeCategory.HILLS to Counter(4, 4),
                ),
        )

    private fun ComposeUiTest.showHome(
        width: Dp,
        height: Dp,
        onRide: () -> Unit,
        onCategory: (HomeCategory) -> Unit = {},
    ) {
        setContent {
            RideakTheme {
                Box(Modifier.size(width, height)) { HomeContent(state, onRide = onRide, onOpenCategory = onCategory) }
            }
        }
    }

    private fun ComposeUiTest.assertInside(
        description: String,
        width: Dp,
    ) {
        val bounds = onNodeWithContentDescription(description).performScrollTo().assertIsDisplayed().getBoundsInRoot()
        assertTrue(bounds.right <= width, "$description overflows to ${bounds.right}")
        assertTrue(bounds.left >= 0.dp, "$description starts at ${bounds.left}")
    }

    @Test
    fun homeFitsA320DpPhoneWithLargeNumbers() =
        runComposeUiTest {
            var rides = 0
            var opened: HomeCategory? = null
            showHome(320.dp, 640.dp, onRide = { rides++ }, onCategory = { opened = it })
            onNode(isHeading() and hasText("Yo !", substring = true)).assertIsDisplayed()
            onNodeWithText("Voir ma carte").performScrollTo().assertHasClickAction()
            assertInside("Parcs : 17 sur 17 découverts", 320.dp)
            assertInside("Collines : 4 sur 4 découverts", 320.dp)
            onNodeWithContentDescription("Collines : 4 sur 4 découverts").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
            assertTrue(opened == HomeCategory.HILLS)
            assertInside("Mon territoire, Cergy-Pontoise explorée à 88 %, 347 / 391 zones praticables", 320.dp)
            assertInside("128 spots favoris", 320.dp)
            onNodeWithText("PARTIR\nÀ L'AVENTURE").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()
            assertTrue(rides == 1)
        }

    @Test
    fun homeLaysOutOnALyingPhone() =
        runComposeUiTest {
            var rides = 0
            showHome(800.dp, 360.dp, onRide = { rides++ })
            onNode(isHeading() and hasText("Yo !", substring = true)).assertIsDisplayed()
            onNodeWithText("Épisode 43").assertIsDisplayed()
            // The page keeps a readable width in the middle of a wide screen.
            val button = onNodeWithText("PARTIR\nÀ L'AVENTURE").performScrollTo().assertIsDisplayed().getBoundsInRoot()
            assertTrue(button.right - button.left <= 560.dp, "the button stretches to ${button.right - button.left}")
            assertInside("42 sorties", 800.dp)
            onNodeWithText("PARTIR\nÀ L'AVENTURE").performClick()
            assertTrue(rides == 1)
        }
}
