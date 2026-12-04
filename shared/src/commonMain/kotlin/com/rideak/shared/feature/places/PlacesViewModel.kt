package com.rideak.shared.feature.places

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideak.exploration.ExplorationHistory
import com.rideak.exploration.Place
import com.rideak.exploration.PlaceCategory
import com.rideak.exploration.PlaceId
import com.rideak.shared.exploration.ExploredRide
import com.rideak.shared.exploration.ExploredRides
import com.rideak.shared.exploration.history
import com.rideak.shared.feature.territory.RegionSource
import com.rideak.shared.feature.territory.places
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

data class PlaceSection(
    val category: PlaceCategory,
    val discovered: List<Place>,
    val hidden: Int,
    /** Start of the first ride that discovered each place. */
    val discoveredAt: Map<PlaceId, Long> = emptyMap(),
) {
    val total: Int get() = discovered.size + hidden
}

data class PlacesUiState(
    val loading: Boolean = true,
    val sections: List<PlaceSection> = emptyList(),
) {
    val discovered: Int get() = sections.sumOf { it.discovered.size }
    val total: Int get() = sections.sumOf { it.total }
}

/** Every known place, split into discovered (derived from all finished rides) and still hidden. */
class PlacesViewModel(explored: ExploredRides, regions: RegionSource) : ViewModel() {
    val state: StateFlow<PlacesUiState> = explored.observe().map { rides ->
        val places = regions.places()
        withContext(Dispatchers.Default) {
            val found = discoveryDates(rides)
            PlacesUiState(
                loading = false,
                sections = places.groupBy { it.category }.entries.sortedBy { it.key }.map { (category, list) ->
                    PlaceSection(
                        category,
                        list.filter { place -> place.id in found },
                        list.count { place -> place.id !in found },
                        discoveredAt = list.mapNotNull { place -> found[place.id]?.let { place.id to it } }.toMap(),
                    )
                },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlacesUiState())
}

/**
 * When each place was discovered: the start of the first ride (oldest first, see
 * [ExplorationHistory.firstDiscoveries]) whose own track discovers it. A place is discovered by
 * the history iff one ride touches it, so this finds the same places as replaying every ride together.
 */
internal fun discoveryDates(rides: List<ExploredRide>): Map<PlaceId, Long> =
    rides.history().firstDiscoveries().mapValues { (_, index) -> rides[index].ride.startedAtEpochMillis }
