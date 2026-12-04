package com.rideak.shared.exploration

import com.rideak.data.RideRepository
import com.rideak.exploration.ExplorationEngine
import com.rideak.exploration.ExplorationHistory
import com.rideak.exploration.ExplorationMemo
import com.rideak.exploration.PlaceDiscoverer
import com.rideak.exploration.RideExploration
import com.rideak.ride.RideSummary
import com.rideak.shared.feature.territory.RegionSource
import com.rideak.shared.feature.territory.places
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** One finished ride with what it explored on its own. */
data class ExploredRide(val ride: RideSummary, val exploration: RideExploration)

/** The [ExplorationHistory] of these rides, in the same order. */
fun List<ExploredRide>.history(): ExplorationHistory = ExplorationHistory(map { it.exploration })

/**
 * The exploration of every finished ride, shared by all screens. Each ride is replayed once, the
 * first time a screen needs it, then remembered: a finished ride never changes. Before this, Home,
 * Map, Places, Profile and "Mes sorties" each replayed every stored point of the whole history
 * whenever a ride ended — a cost growing with every ride.
 */
class ExploredRides(
    private val repository: RideRepository,
    private val regions: RegionSource,
    engine: ExplorationEngine = ExplorationEngine.standard(),
    discoverer: PlaceDiscoverer = PlaceDiscoverer(),
) {
    private val mutex = Mutex()
    private val memo = ExplorationMemo(engine, discoverer)

    /** Every finished ride, oldest first, with its exploration; follows rides ending and deletions. */
    fun observe(): Flow<List<ExploredRide>> = repository.observeFinishedRides().map { rides ->
        of(rides).also { explored -> mutex.withLock { memo.retainOnly(explored.map { it.ride.id }) } }
    }

    /** [rides], oldest first, each with its exploration. */
    suspend fun of(rides: List<RideSummary>): List<ExploredRide> {
        val places = regions.places()
        return mutex.withLock {
            withContext(Dispatchers.Default) {
                rides.sortedBy { it.startedAtEpochMillis }.map { ride ->
                    val exploration = memo.cached(ride.id, places) ?: memo.explore(ride.id, repository.track(ride.id), places)
                    ExploredRide(ride, exploration)
                }
            }
        }
    }
}
