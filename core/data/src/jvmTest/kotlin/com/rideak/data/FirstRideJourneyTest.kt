package com.rideak.data

import androidx.room.Room
import com.rideak.data.db.RideakDatabase
import com.rideak.data.db.buildRideakDatabase
import com.rideak.data.location.SimulatedLocationSource
import com.rideak.data.recorder.RecorderState
import com.rideak.data.recorder.RideRecorder
import com.rideak.exploration.Badge
import com.rideak.exploration.ExplorationHistory
import com.rideak.exploration.LiveDiscovery
import com.rideak.exploration.PlayerStats
import com.rideak.exploration.Progression
import com.rideak.exploration.RegionPackCodec
import com.rideak.exploration.RideExploration
import com.rideak.ride.RideStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The whole first ride of a new rider, end to end below the UI, with the real Cergy pack and a
 * database file on disk: start, ride the simulated loop, pause, drop a ❤️, the process is killed
 * mid-ride, the app comes back, the ride is recovered, resumed and finished. Then everything the
 * screens show is derived from what was stored: world map, region progress, places, XP, badges.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirstRideJourneyTest {
    private val file = File.createTempFile("rideak-journey", ".db").also { it.delete() }
    private val cergy = RegionPackCodec.decode(File("../../shared/src/commonMain/composeResources/files/regions/cergy.region").readText())
    private var ids = 0

    @AfterTest
    fun cleanUp() {
        listOf("", "-wal", "-shm", "-journal").forEach { File(file.path + it).delete() }
    }

    private fun openDatabase(): RideakDatabase = Room.databaseBuilder<RideakDatabase>(file.path).buildRideakDatabase()

    private fun TestScope.recorder(repository: RideRepository, job: Job) = RideRecorder(
        repository = repository,
        locationSource = { SimulatedLocationSource(clock = { testScheduler.currentTime }) },
        // Its own job, cancelled to simulate the process being killed.
        scope = CoroutineScope(backgroundScope.coroutineContext + job),
        clock = { testScheduler.currentTime },
        newId = { "ride-${ids++}" },
    )

    @Test
    fun aFirstRideRevealsCergyAndEarnsItsRewards() = runTest {
        // First launch: ride 5 min, pause, ride 5 more, drop a ❤️… and the process dies.
        val firstLaunch = Job()
        var database = openDatabase()
        var repository: RideRepository = RoomRideRepository(database.rideDao())
        val before = repository.finishedSegments()
        val live = LiveDiscovery(before, cergy.places)
        var recorder = recorder(repository, firstLaunch)
        val rideId = recorder.start()
        runCurrent()
        advanceTimeBy(300_000)
        recorder.pause()
        advanceTimeBy(120_000)
        recorder.resume()
        runCurrent()
        advanceTimeBy(300_000)
        assertNotNull(recorder.dropSpot())
        val liveWhileRiding = assertIs<RecorderState.Active>(recorder.state.value)
        val announced = live.update(listOf(liveWhileRiding.track))
        assertTrue(announced.revealedCells > 0, "riding reveals ground live")
        advanceTimeBy(20_000)
        firstLaunch.cancelAndJoin()
        database.close()

        // Next launch: the ride comes back paused, the rider resumes and finishes it.
        val secondLaunch = Job()
        database = openDatabase()
        repository = RoomRideRepository(database.rideDao())
        recorder = recorder(repository, secondLaunch)
        recorder.recoverUnfinished()
        val recovered = assertIs<RecorderState.Active>(recorder.state.value)
        assertEquals(rideId, recovered.rideId)
        assertEquals(RideStatus.PAUSED, recovered.status)
        assertTrue(recovered.recovered)
        recorder.resume()
        runCurrent()
        advanceTimeBy(240_000)
        assertEquals(rideId, recorder.stop())
        secondLaunch.cancelAndJoin()

        // What the screens derive from the stored ride.
        val ride = assertNotNull(repository.ride(rideId))
        assertEquals(RideStatus.FINISHED, ride.status)
        assertEquals(1, ride.spotCount)
        val track = repository.track(rideId)
        assertTrue(track.size >= 3, "two pauses (one by the rider, one by the crash): ${track.size} segments")
        // 6 m/s for ~14 min of riding; the fixes buffered when the process died are lost.
        assertTrue(ride.distanceMeters in 2_000.0..5_300.0, "distance ${ride.distanceMeters}")

        val exploration = RideExploration.of(track, cergy.places)
        val history = ExplorationHistory(listOf(exploration))
        val progress = cergy.region.progress(history.cells)
        assertTrue(progress.exploredRideableCells > 0, "the loop lies in Cergy")
        assertTrue(progress.exploredRideableCells < progress.totalRideableCells)
        assertTrue(announced.revealedCells <= history.cells.size, "live counts never exceed the final one")

        val stats = PlayerStats(
            rides = 1,
            distanceMeters = ride.distanceMeters,
            exploredCells = history.cells.size,
            discoveredPlaces = cergy.places.filter { it.id in history.discovered }.groupingBy { it.category }.eachCount(),
            exploredRegions = 1,
        )
        assertTrue(Badge.FIRST_RIDE in Badge.newlyUnlocked(PlayerStats(), stats))
        assertTrue(Progression.xp(stats) > 0)
        assertEquals(listOf(ride), repository.observeFinishedRides().first())
        database.close()
    }
}
