package com.rideak.exploration

/**
 * Follows a ride while it is being recorded: the cells and places it reveals for the first time,
 * compared with every ride [before] it (same rules as the end-of-ride summary). Fed with the
 * growing track, it reports only what is new since the previous [update].
 *
 * Incremental: the filters still see the whole track (they look at neighbours), but cells and
 * places are only computed along the samples that arrived since the last update, so an update
 * costs the same at minute 1 and at hour 3 of a ride.
 */
class LiveDiscovery(
    before: List<List<TrackPoint>>,
    places: List<Place>,
    private val engine: ExplorationEngine = ExplorationEngine.standard(),
    private val discoverer: PlaceDiscoverer = PlaceDiscoverer(),
) {
    /** What one [update] found, and the totals of the ride so far. */
    data class Update(val newCells: Int, val newPlaces: List<Place>, val revealedCells: Int, val discoveredPlaces: Int)

    private val known: Set<CellId> = engine.cellsForSegments(before)
    private val hidden: MutableList<Place> = discoverer.discovered(places, engine.pathsFor(before))
        .let { found -> places.filterNot { it.id in found } }.toMutableList()
    private val revealed = HashSet<CellId>()
    private var discovered = 0

    /** Time of the latest sample already processed: only later ones are new. */
    private var processedUntil = Long.MIN_VALUE

    fun update(ride: List<List<TrackPoint>>): Update {
        val fresh = engine.stretchesFor(ride).mapNotNull { stretch -> freshPart(stretch)?.map { it.position } }
        val latest = ride.mapNotNull { segment -> segment.maxOfOrNull { it.timestampEpochMillis } }.maxOrNull()
        if (latest != null) processedUntil = maxOf(processedUntil, latest)

        val cells = HashSet<CellId>()
        fresh.forEach { engine.cellsAlong(it, cells) }
        val before = revealed.size
        cells.filterNotTo(revealed) { it in known }
        val found = if (hidden.isEmpty() || fresh.isEmpty()) emptySet() else discoverer.discovered(hidden, fresh)
        val newPlaces = hidden.filter { it.id in found }
        hidden.removeAll(newPlaces)
        discovered += newPlaces.size
        return Update(revealed.size - before, newPlaces, revealed.size, discovered)
    }

    /**
     * The samples of [stretch] that arrived since the last update, preceded by the last one already
     * processed, so the line joining them is explored too. Null when nothing is new.
     */
    private fun freshPart(stretch: List<TrackPoint>): List<TrackPoint>? {
        val firstNew = stretch.indexOfFirst { it.timestampEpochMillis > processedUntil }
        if (firstNew < 0) return null
        return stretch.subList(maxOf(0, firstNew - 1), stretch.size)
    }
}
