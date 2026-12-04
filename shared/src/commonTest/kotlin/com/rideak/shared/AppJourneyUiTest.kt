package com.rideak.shared

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import com.rideak.data.PrivacyZoneRepository
import com.rideak.data.RideRepository
import com.rideak.data.location.LocationSource
import com.rideak.data.location.LocationSourceSelector
import com.rideak.data.recorder.RideRecorder
import com.rideak.exploration.ExplorationRegion
import com.rideak.exploration.GeoPoint
import com.rideak.exploration.Place
import com.rideak.exploration.PlaceCategory
import com.rideak.exploration.PlaceGeometry
import com.rideak.exploration.PlaceId
import com.rideak.exploration.RegionId
import com.rideak.exploration.RegionPackCodec
import com.rideak.exploration.RideId
import com.rideak.exploration.TrackPoint
import com.rideak.ride.RideStatus
import com.rideak.ride.RideSummary
import com.rideak.shared.di.AppInfo
import com.rideak.shared.di.uiStateModule
import com.rideak.shared.feature.home.HomeViewModel
import com.rideak.shared.feature.map.OfflineMapStore
import com.rideak.shared.feature.map.OfflineMapViewModel
import com.rideak.shared.feature.places.PlacesViewModel
import com.rideak.shared.feature.profile.ProfileViewModel
import com.rideak.shared.feature.rides.RidesViewModel
import com.rideak.shared.feature.territory.RegionSource
import com.rideak.shared.navigation.RideakApp
import com.rideak.shared.settings.AppSettings
import com.rideak.shared.settings.InMemorySettingsStorage
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.emptyFlow
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * A returning rider's tour of the whole app, through the real navigation and view models: one ride
 * stored (Cergy, through a park), and every tab must tell the same story — home counters, the ride
 * in "Mes sorties", the park in "Lieux", the first badge in the profile, then the legal pages.
 * The map tab is left out: MapLibre needs a real device.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyUiTest {
    // ~73 m per 0.001° of longitude at 49° N.
    private fun at(eastMeters: Double) = GeoPoint(49.0364, 2.0761 + eastMeters / 73.0 * 0.001)

    private val park = Place(PlaceId("way/1"), "Parc des Essais", PlaceCategory.PARK, PlaceGeometry.Point(at(300.0)))
    private val river = Place(PlaceId("way/2"), "L'Oise", PlaceCategory.RIVER, PlaceGeometry.Point(at(5_000.0)))
    private val cergy = ExplorationRegion(
        RegionId("cergy"), "Cergy",
        listOf(PlaceGeometry.Polygon(listOf(GeoPoint(49.0, 2.0), GeoPoint(49.0, 2.2), GeoPoint(49.1, 2.2)))),
        "tile17", emptySet(),
    )

    // Noon UTC, 11 October 2026: 600 m east, one fix every 20 m and 4 s.
    private val october = 1_791_720_000_000L
    private val ride = RideSummary(RideId("r1"), october, october + 120_000, RideStatus.FINISHED, 120_000, 600.0, 120_000, 5.0, 0.0)
    private val track = listOf((0..600 step 20).mapIndexed { i, m -> TrackPoint(at(m.toDouble()), october + i * 4_000L, 5f) })

    @BeforeTest
    fun startDi() {
        val rides = FakeRideRepository().apply { seedFinishedRide(ride, track) }
        startKoin {
            modules(
                uiStateModule,
                module {
                    val noGps = LocationSource { emptyFlow() }
                    single<RideRepository> { rides }
                    single<PrivacyZoneRepository> { FakePrivacyZoneRepository() }
                    single { LocationSourceSelector(noGps, noGps) }
                    single { RideRecorder(get(), { noGps }, MainScope(), { 0L }, { "id" }) }
                    single { AppInfo(isDebug = false) }
                    single { AppSettings(InMemorySettingsStorage(mapOf(AppSettings.ONBOARDING_DONE to true))) }
                    single<RegionSource> { RegionSource { listOf(RegionPackCodec.Pack(cergy, "OSM", listOf(park, river))) } }
                    single<OfflineMapStore> { FakeOfflineMapStore() }
                    viewModelOf(::OfflineMapViewModel)
                    viewModelOf(::HomeViewModel)
                    viewModelOf(::RidesViewModel)
                    viewModelOf(::PlacesViewModel)
                    viewModelOf(::ProfileViewModel)
                },
            )
        }
    }

    @AfterTest
    fun stopDi() = stopKoin()

    /** Exploration is computed off the main thread: wait for the screen to show it. */
    private fun ComposeUiTest.awaitNode(matcher: SemanticsMatcher) {
        waitUntil(timeoutMillis = 10_000) { onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun SemanticsNodeInteractionsProvider.tab(label: String) = onNodeWithText(label).performClick()

    @Test
    fun everyTabTellsTheStoryOfTheStoredRide() = runComposeUiTest {
        setContent { RideakApp() }

        // Home: the park on the route is found, the river 5 km away is not.
        awaitNode(hasContentDescription("Parcs : 1 sur 1 découverts"))
        awaitNode(hasContentDescription("Rivières : 0 sur 1 découverts"))

        // "Mes sorties": the ride, under its month.
        tab("Sorties")
        awaitNode(hasText("Octobre 2026"))

        // "Lieux": the park by name, the river still hidden.
        tab("Lieux")
        awaitNode(hasContentDescription("Parc des Essais", substring = true))
        awaitNode(hasText("1 lieu encore caché"))

        // Profile: the first ride's badge, then the legal pages with the publisher filled in.
        tab("Profil")
        awaitNode(hasContentDescription("Badge 1re sortie, débloqué"))
        onNodeWithText("Politique de confidentialité").performScrollTo().performClick()
        awaitNode(hasText("Éditeur : Kevin Hermann", substring = true))
    }
}
