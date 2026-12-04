package com.rideak.exploration

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LiveDiscoveryTest {
    // ~73 m per 0.001° of longitude at 49° N.
    private val origin = GeoPoint(49.0364, 2.0700)
    private fun at(eastMeters: Double) = GeoPoint(origin.latitude, origin.longitude + eastMeters / 73.0 * 0.001)

    /** Riding due east from [fromMeters] to [toMeters], one fix every 20 m and 4 s. */
    private fun ride(fromMeters: Int, toMeters: Int, startMillis: Long = 0) =
        (fromMeters..toMeters step 20).mapIndexed { i, m -> TrackPoint(at(m.toDouble()), startMillis + i * 4_000L) }

    private val monument = Place(PlaceId("node/1"), "Tour", PlaceCategory.MONUMENT, PlaceGeometry.Point(at(900.0)))

    @Test
    fun reportsOnlyWhatIsNewSinceTheLastUpdate() {
        val live = LiveDiscovery(before = emptyList(), places = listOf(monument))
        val track = ride(0, 1_400)

        val first = live.update(listOf(track.take(20)))
        assertTrue(first.newCells > 0)
        assertTrue(first.newPlaces.isEmpty(), "the monument is 900 m away")

        val second = live.update(listOf(track))
        assertEquals(listOf(monument), second.newPlaces)
        assertEquals(second.revealedCells - first.revealedCells, second.newCells)
        assertEquals(1, second.discoveredPlaces)

        val again = live.update(listOf(track))
        assertEquals(0, again.newCells)
        assertTrue(again.newPlaces.isEmpty())
    }

    @Test
    fun groundAndPlacesKnownFromEarlierRidesAreNotAnnounced() {
        val earlier = ride(0, 1_400)
        val live = LiveDiscovery(before = listOf(earlier), places = listOf(monument))

        val update = live.update(listOf(ride(0, 1_400, startMillis = 10_000_000)))

        assertEquals(0, update.revealedCells)
        assertTrue(update.newPlaces.isEmpty())
    }

    @Test
    fun matchesTheEndOfRideCount() {
        val engine = ExplorationEngine.standard()
        val earlier = ride(0, 600)
        val today = ride(0, 1_400, startMillis = 10_000_000)
        val live = LiveDiscovery(before = listOf(earlier), places = emptyList(), engine = engine)

        assertEquals(engine.revealedBy(listOf(today), listOf(earlier)).size, live.update(listOf(today)).revealedCells)
    }

    /** A wandering ride with pauses, a stop with GPS drift, an inaccurate fix and a car stretch. */
    private fun wanderingRide(start: Long): List<List<TrackPoint>> {
        val random = kotlin.random.Random(42)
        var lat = origin.latitude
        var lon = origin.longitude
        var heading = 0.0
        var time = start
        fun step(meters: Double, seconds: Int, accuracy: Float? = 8f): TrackPoint {
            heading += random.nextDouble(-0.4, 0.4)
            lat += meters / 111_195.0 * kotlin.math.cos(heading)
            lon += meters / 73_000.0 * kotlin.math.sin(heading)
            time += seconds * 1_000L
            return TrackPoint(GeoPoint(lat, lon), time, accuracy)
        }
        val first = List(300) { i ->
            when {
                i in 100..120 -> step(2.0, 1) // waiting at a light: drift only
                i == 150 -> step(20.0, 4, accuracy = 120f) // a fix far too imprecise to count
                i in 200..240 -> step(25.0, 1) // 90 km/h for 40 s: a car
                else -> step(20.0, 4)
            }
        }
        time += 600_000 // ten-minute pause: a second recording segment
        val second = List(200) { step(20.0, 4) }
        return listOf(first, second)
    }

    @Test
    fun incrementalUpdatesFindExactlyWhatTheWholeRideFinds() {
        val engine = ExplorationEngine.standard()
        val earlier = listOf(ride(0, 1_400))
        val today = wanderingRide(start = 10_000_000)
        val places = listOf(monument) + List(30) { i ->
            val point = today[i % 2][(i * 37) % today[i % 2].size].position
            Place(PlaceId("node/p$i"), "Lieu $i", PlaceCategory.VIEWPOINT, PlaceGeometry.Point(GeoPoint(point.latitude + 0.0002, point.longitude)))
        }
        val live = LiveDiscovery(before = earlier, places = places, engine = engine)

        // Fed like the ride screen does: the growing track, a few new fixes at a time.
        var newCells = 0
        val newPlaces = mutableListOf<Place>()
        var last: LiveDiscovery.Update? = null
        for (firstSize in 1..today[0].size step 3) {
            last = live.update(listOf(today[0].take(firstSize))).also { newCells += it.newCells; newPlaces += it.newPlaces }
        }
        for (secondSize in 1..today[1].size step 5) {
            last = live.update(listOf(today[0], today[1].take(secondSize))).also { newCells += it.newCells; newPlaces += it.newPlaces }
        }
        last = live.update(today).also { newCells += it.newCells; newPlaces += it.newPlaces }

        val expectedCells = engine.revealedBy(today, earlier)
        val expectedPlaces = PlaceDiscoverer().newlyDiscovered(places, engine.pathsFor(today), engine.pathsFor(earlier))
        assertEquals(expectedCells.size, last.revealedCells)
        assertEquals(expectedCells.size, newCells)
        assertTrue(expectedPlaces.isNotEmpty(), "the test ride must pass some places")
        assertEquals(expectedPlaces, newPlaces.map { it.id }.toSet())
        assertEquals(expectedPlaces.size, last.discoveredPlaces)
    }
}
