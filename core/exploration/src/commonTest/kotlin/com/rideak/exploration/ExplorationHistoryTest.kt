package com.rideak.exploration

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ExplorationHistoryTest {
    // ~73 m per 0.001° of longitude at 49° N.
    private fun at(eastMeters: Double) = GeoPoint(49.0364, 2.07 + eastMeters / 73.0 * 0.001)

    private fun ride(fromMeters: Int, toMeters: Int, start: Long = 0) =
        listOf((fromMeters..toMeters step 20).mapIndexed { i, m -> TrackPoint(at(m.toDouble()), start + i * 4_000L) })

    private fun monument(id: String, eastMeters: Double) =
        Place(PlaceId(id), id, PlaceCategory.MONUMENT, PlaceGeometry.Point(at(eastMeters)))

    private val engine = ExplorationEngine.standard()
    private val places = listOf(monument("near", 200.0), monument("far", 1_200.0), monument("never", 5_000.0))

    @Test
    fun theUnionOfEachRideIsTheWholeHistory() {
        val tracks = listOf(ride(0, 400), ride(300, 1_500, start = 10_000_000), ride(0, 1_500, start = 20_000_000))
        val history = ExplorationHistory(tracks.map { RideExploration.of(it, places, engine) })

        val all = tracks.flatten()
        assertEquals(engine.cellsForSegments(all), history.cells)
        assertEquals(PlaceDiscoverer().discovered(places, engine.pathsFor(all)), history.discovered)
    }

    @Test
    fun eachRideCountsOnlyTheGroundNoEarlierRideTouched() {
        val tracks = listOf(ride(0, 600), ride(0, 1_400, start = 10_000_000), ride(0, 600, start = 20_000_000))
        val history = ExplorationHistory(tracks.map { RideExploration.of(it, places, engine) })

        val counts = history.revealedCounts()
        assertEquals(engine.cellsForSegments(tracks[0]).size, counts[0])
        assertEquals(engine.revealedBy(tracks[1], tracks[0]).size, counts[1])
        assertEquals(0, counts[2], "same streets as the first ride")
    }

    @Test
    fun aPlaceBelongsToTheFirstRideThatReachedIt() {
        val tracks = listOf(ride(0, 400), ride(0, 1_500, start = 10_000_000), ride(0, 1_500, start = 20_000_000))
        val history = ExplorationHistory(tracks.map { RideExploration.of(it, places, engine) })

        assertEquals(mapOf(PlaceId("near") to 0, PlaceId("far") to 1), history.firstDiscoveries())
        assertEquals(setOf(PlaceId("near")), history.before(1).discovered)
        assertTrue(history.before(0).cells.isEmpty())
    }

    @Test
    fun anEmptyRideExploresNothing() {
        assertSame(RideExploration.EMPTY, RideExploration.of(listOf(emptyList()), places, engine))
        assertSame(RideExploration.EMPTY, RideExploration.of(emptyList(), places, engine))
    }

    @Test
    fun theMemoComputesEachRideOnceAndForgetsDeletedOnes() {
        val memo = ExplorationMemo(engine)
        val a = RideId("a")
        val b = RideId("b")
        assertNull(memo.cached(a, places))

        val first = memo.explore(a, ride(0, 400), places)
        assertSame(first, memo.explore(a, ride(0, 4_000), places), "a finished ride is never recomputed")
        assertSame(first, memo.cached(a, places))
        memo.explore(b, ride(0, 1_500), places)
        assertEquals(2, memo.size)

        memo.retainOnly(listOf(b))
        assertNull(memo.cached(a, places))
        assertEquals(1, memo.size)
    }

    @Test
    fun newPlacesInvalidateTheMemo() {
        val memo = ExplorationMemo(engine)
        val a = RideId("a")
        memo.explore(a, ride(0, 400), places)

        val morePlaces = places + monument("extra", 300.0)
        assertNull(memo.cached(a, morePlaces), "the ride may reach the new place")
        assertEquals(
            setOf(PlaceId("near"), PlaceId("extra")),
            memo.explore(a, ride(0, 400), morePlaces).discovered,
        )
    }
}
