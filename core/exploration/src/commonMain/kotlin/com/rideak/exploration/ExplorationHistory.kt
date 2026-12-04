package com.rideak.exploration

/**
 * What one ride explored on its own: the cells it touched and the places it reached.
 *
 * Cells and places are derived per recording segment, never across rides, so the exploration of a
 * whole history is exactly the union of each ride's. A finished ride never changes, which lets
 * [ExplorationMemo] compute this once per ride instead of replaying every point at each screen.
 */
data class RideExploration(val cells: Set<CellId>, val discovered: Set<PlaceId>) {
    companion object {
        val EMPTY = RideExploration(emptySet(), emptySet())

        fun of(
            track: List<List<TrackPoint>>,
            places: List<Place>,
            engine: ExplorationEngine = ExplorationEngine.standard(),
            discoverer: PlaceDiscoverer = PlaceDiscoverer(),
        ): RideExploration {
            if (track.all { it.isEmpty() }) return EMPTY
            val paths = engine.pathsFor(track)
            return RideExploration(engine.cellsForSegments(track), discoverer.discovered(places, paths))
        }
    }
}

/**
 * A history of rides, oldest first, each with its own [RideExploration]. Everything the screens show
 * (totals, ground revealed by a ride, first discovery of a place) is derived from it.
 */
class ExplorationHistory(val rides: List<RideExploration>) {
    /** Every cell explored at least once. */
    val cells: Set<CellId> by lazy { rides.flatMapTo(HashSet()) { it.cells } }

    /** Every place discovered at least once. */
    val discovered: Set<PlaceId> by lazy { rides.flatMapTo(HashSet()) { it.discovered } }

    /** For each ride, the cells it touched that no ride before it had: the "+N zones" of that ride. */
    fun revealedCounts(): List<Int> {
        val known = HashSet<CellId>()
        return rides.map { ride ->
            val revealed = ride.cells.count { it !in known }
            known += ride.cells
            revealed
        }
    }

    /** For each discovered place, the index (in [rides]) of the first ride that reached it. */
    fun firstDiscoveries(): Map<PlaceId, Int> {
        val first = LinkedHashMap<PlaceId, Int>()
        rides.forEachIndexed { index, ride -> ride.discovered.forEach { if (it !in first) first[it] = index } }
        return first
    }

    /** The history up to, and excluding, the ride at [index]. */
    fun before(index: Int): ExplorationHistory = ExplorationHistory(rides.take(index))
}

/**
 * Remembers each ride's [RideExploration], keyed by ride. Valid as long as the rides are finished
 * (their points never change) and the known places stay the same: a different set of places, such
 * as a new region pack, starts over. Not thread-safe: callers serialise access.
 */
class ExplorationMemo(
    private val engine: ExplorationEngine = ExplorationEngine.standard(),
    private val discoverer: PlaceDiscoverer = PlaceDiscoverer(),
) {
    private val byRide = HashMap<RideId, RideExploration>()
    private var placeIds: Set<PlaceId> = emptySet()

    /** The remembered exploration of [ride], or null when it must be computed with [explore]. */
    fun cached(ride: RideId, places: List<Place>): RideExploration? {
        sync(places)
        return byRide[ride]
    }

    fun explore(ride: RideId, track: List<List<TrackPoint>>, places: List<Place>): RideExploration {
        sync(places)
        return byRide.getOrPut(ride) { RideExploration.of(track, places, engine, discoverer) }
    }

    /** Drops the rides that no longer exist (deleted), so the memo never outgrows the history. */
    fun retainOnly(rides: Collection<RideId>) {
        byRide.keys.retainAll(rides.toSet())
    }

    val size: Int get() = byRide.size

    private fun sync(places: List<Place>) {
        val ids = places.mapTo(HashSet()) { it.id }
        if (ids != placeIds) {
            byRide.clear()
            placeIds = ids
        }
    }
}
