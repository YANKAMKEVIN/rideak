package com.rideak.shared.feature.progress

import com.rideak.exploration.Badge
import com.rideak.exploration.CellId
import com.rideak.exploration.ExplorationHistory
import com.rideak.exploration.ExplorationRegion
import com.rideak.exploration.Place
import com.rideak.exploration.PlaceId
import com.rideak.exploration.PlayerStats
import com.rideak.ride.RideSummary
import com.rideak.shared.exploration.ExploredRide
import com.rideak.shared.exploration.history

/**
 * Player stats for a set of finished rides, from what each of them explored. Pure: the Profile
 * computes it for every ride, the ride summary for the rides before a ride and up to it.
 */
fun playerStats(
    rides: List<RideSummary>,
    history: ExplorationHistory,
    regions: List<ExplorationRegion>,
    places: List<Place>,
): PlayerStats {
    val explored = history.cells
    val found = history.discovered
    return PlayerStats(
        rides = rides.size,
        distanceMeters = rides.sumOf { it.distanceMeters },
        exploredCells = explored.size,
        discoveredPlaces = places.filter { it.id in found }.groupingBy { it.category }.eachCount(),
        exploredRegions = regions.count { it.progress(explored).exploredRideableCells > 0 },
    )
}

/** [playerStats] of explored rides. */
fun playerStats(rides: List<ExploredRide>, regions: List<ExplorationRegion>, places: List<Place>): PlayerStats =
    playerStats(rides.map { it.ride }, rides.history(), regions, places)

/**
 * When each badge was earned: the end of the ride after which it became unlocked, replaying
 * [rides] from the oldest. Same stats as [playerStats], accumulated ride by ride. Badges not
 * earned yet are absent.
 */
fun badgeUnlockDates(
    rides: List<ExploredRide>,
    regions: List<ExplorationRegion>,
    places: List<Place>,
): Map<Badge, Long> {
    val explored = HashSet<CellId>()
    val found = HashSet<PlaceId>()
    var distance = 0.0
    val dates = mutableMapOf<Badge, Long>()
    rides.sortedBy { it.ride.startedAtEpochMillis }.forEachIndexed { index, (ride, exploration) ->
        distance += ride.distanceMeters
        explored += exploration.cells
        found += exploration.discovered
        val stats = PlayerStats(
            rides = index + 1,
            distanceMeters = distance,
            exploredCells = explored.size,
            discoveredPlaces = places.filter { it.id in found }.groupingBy { it.category }.eachCount(),
            exploredRegions = regions.count { it.progress(explored).exploredRideableCells > 0 },
        )
        Badge.entries.filter { it !in dates && it.unlocked(stats) }
            .forEach { dates[it] = ride.endedAtEpochMillis ?: ride.startedAtEpochMillis }
    }
    return dates
}
