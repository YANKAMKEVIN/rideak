package com.rideak.shared.feature.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideak.data.RideRepository
import com.rideak.exploration.Badge
import com.rideak.exploration.ExplorationHistory
import com.rideak.exploration.GeoPoint
import com.rideak.exploration.anchor
import com.rideak.exploration.distanceTo
import com.rideak.exploration.Place
import com.rideak.exploration.Progression
import com.rideak.exploration.RideExploration
import com.rideak.exploration.RideId
import com.rideak.exploration.TrackPoint
import com.rideak.ride.ProfilePoint
import com.rideak.ride.RideMetrics
import com.rideak.ride.RideMetricsCalculator
import com.rideak.ride.RideSummary
import com.rideak.ride.Spot
import com.rideak.ride.elevationProfile
import com.rideak.shared.exploration.ExploredRides
import com.rideak.shared.exploration.history
import com.rideak.shared.feature.progress.playerStats
import com.rideak.shared.feature.territory.RegionSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RideSummaryUiState(
    val loading: Boolean = true,
    val ride: RideSummary? = null,
    /** Replayed from the stored points: also gives values not stored in the summary (descent). */
    val metrics: RideMetrics = RideMetrics(),
    val segments: List<List<TrackPoint>> = emptyList(),
    val spots: List<Spot> = emptyList(),
    val profile: List<ProfilePoint> = emptyList(),
    val cellsTraversed: Int = 0,
    /** Cells this ride touched that no earlier ride had: the "world revealing itself". */
    val cellsRevealed: Int = 0,
    /** Real places (parks, rivers, monuments…) this ride discovered for the first time. */
    val newPlaces: List<Place> = emptyList(),
    /** XP this ride earned, and badges it unlocked, compared with the rides before it. */
    val xpGained: Int = 0,
    val newBadges: List<Badge> = emptyList(),
    /** Closest known place to each spot (same order as [spots]), null when none is near. */
    val spotPlaces: List<Place?> = emptyList(),
)

/** The known place closest to [point], if one is within [maxMeters] of its pin. */
internal fun nearestPlace(point: GeoPoint, places: List<Place>, maxMeters: Double = 300.0): Place? =
    places.map { it to point.distanceTo(it.anchor) }
        .filter { (_, meters) -> meters <= maxMeters }
        .minByOrNull { (_, meters) -> meters }
        ?.first

class RideSummaryViewModel(
    rideId: String,
    repository: RideRepository,
    regions: RegionSource,
    explored: ExploredRides,
) : ViewModel() {
    private val _state = MutableStateFlow(RideSummaryUiState())
    val state: StateFlow<RideSummaryUiState> = _state

    init {
        viewModelScope.launch {
            val id = RideId(rideId)
            val ride = repository.ride(id)
            val track = repository.track(id)
            val spots = repository.spots(id)
            val packs = regions.packs()
            val places = packs.flatMap { it.places }
            val earlierRides = ride?.let { r -> repository.observeFinishedRides().first().filter { it.startedAtEpochMillis < r.startedAtEpochMillis } }.orEmpty()
            val before = explored.of(earlierRides)
            _state.value = withContext(Dispatchers.Default) {
                val regionList = packs.map { it.region }
                val history = before.history()
                // This ride itself is replayed here, not remembered: the summary may show a ride that just ended.
                val own = RideExploration.of(track, places)
                val after = ExplorationHistory(history.rides + own)
                val statsBefore = playerStats(earlierRides, history, regionList, places)
                val statsAfter = playerStats(earlierRides + listOfNotNull(ride), after, regionList, places)
                RideSummaryUiState(
                    loading = false,
                    ride = ride,
                    metrics = RideMetricsCalculator().compute(track).metrics,
                    segments = track,
                    spots = spots,
                    profile = elevationProfile(track),
                    cellsTraversed = own.cells.size,
                    cellsRevealed = own.cells.count { it !in history.cells },
                    newPlaces = places.filter { it.id in own.discovered && it.id !in history.discovered },
                    xpGained = Progression.xp(statsAfter) - Progression.xp(statsBefore),
                    newBadges = Badge.newlyUnlocked(statsBefore, statsAfter),
                    spotPlaces = spots.map { nearestPlace(it.position, places) },
                )
            }
        }
    }
}
