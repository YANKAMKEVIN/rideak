package com.rideak.data.db

import androidx.room.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.rideak.data.RoomPrivacyZoneRepository
import com.rideak.data.RoomRideRepository
import com.rideak.exploration.GeoPoint
import com.rideak.exploration.RideId
import com.rideak.ride.RideStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The rider's rides are the only copy of their world map: an app update must never lose them.
 * Each test builds a database exactly as an older version of the app left it (from the schemas
 * Room exports to core/data/schemas), then opens it with the current code.
 */
class DatabaseMigrationTest {
    private val schemas = File("schemas/com.rideak.data.db.RideakDatabase")
    private val file = File.createTempFile("rideak-migration", ".db").also { it.delete() }

    @AfterTest
    fun cleanUp() {
        listOf("", "-wal", "-shm", "-journal").forEach { File(file.path + it).delete() }
    }

    private fun schema(version: Int): JsonObject =
        Json.parseToJsonElement(File(schemas, "$version.json").readText()).jsonObject["database"]!!.jsonObject

    /** Creates the tables of schema [version] the way Room did, and marks the file with that version. */
    private fun createDatabase(version: Int, fill: SQLiteConnection.() -> Unit) {
        val database = schema(version)
        val connection = BundledSQLiteDriver().open(file.path)
        try {
            database["entities"]!!.jsonArray.forEach { element ->
                val entity = element.jsonObject
                val table = entity["tableName"]!!.jsonPrimitive.content
                connection.execSQL(entity["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                entity["indices"]?.jsonArray?.forEach {
                    connection.execSQL(it.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                }
            }
            database["setupQueries"]!!.jsonArray.forEach { connection.execSQL(it.jsonPrimitive.content) }
            connection.execSQL("PRAGMA user_version = ${database["version"]!!.jsonPrimitive.int}")
            connection.fill()
        } finally {
            connection.close()
        }
    }

    private fun openCurrent(): RideakDatabase = Room.databaseBuilder<RideakDatabase>(file.path).buildRideakDatabase()

    @Test
    fun ridesRecordedWithTheFirstVersionSurviveTheUpdate() = runTest {
        createDatabase(version = 1) {
            execSQL(
                "INSERT INTO rides VALUES ('r1', 1000, 61000, 'FINISHED', 60000, 300.0, 55000, 6.5, 12.0)",
            )
            execSQL(
                "INSERT INTO track_points (rideId, segment, timestamp, latitude, longitude, accuracy, altitude, speed) " +
                    "VALUES ('r1', 0, 1000, 49.0364, 2.0761, 5.0, 40.0, 5.0), ('r1', 0, 2000, 49.0365, 2.0762, NULL, NULL, NULL)",
            )
            execSQL("INSERT INTO spots VALUES ('s1', 'r1', 49.0364, 2.0761, 1500)")
        }

        val database = openCurrent()
        try {
            val rides = RoomRideRepository(database.rideDao())
            val ride = rides.observeFinishedRides().first().single()
            assertEquals(RideId("r1"), ride.id)
            assertEquals(RideStatus.FINISHED, ride.status)
            assertEquals(300.0, ride.distanceMeters)
            assertEquals(1, ride.spotCount)
            val track = rides.track(RideId("r1"))
            assertEquals(listOf(2), track.map { it.size })
            assertEquals(5f, track[0][0].horizontalAccuracyMeters)

            // The table added by version 2 works on the migrated file.
            val zones = RoomPrivacyZoneRepository(database.privacyZoneDao(), clock = { 0L }, newId = { "z1" })
            zones.protect("Maison", GeoPoint(49.0364, 2.0761), 400.0)
            assertEquals(listOf("Maison"), zones.observeZones().first().map { it.label })
        } finally {
            database.close()
        }
    }

    @Test
    fun aRideInterruptedBeforeTheUpdateIsStillFoundForRecovery() = runTest {
        createDatabase(version = 1) {
            execSQL("INSERT INTO rides VALUES ('r2', 1000, NULL, 'RECORDING', 30000, 120.0, 30000, 5.0, 0.0)")
        }

        val database = openCurrent()
        try {
            assertEquals(RideId("r2"), RoomRideRepository(database.rideDao()).unfinishedRide()?.id)
        } finally {
            database.close()
        }
    }

    @Test
    fun everyDatabaseVersionHasItsExportedSchema() = runTest {
        // The version the current code migrates to, read back from the file it opened.
        createDatabase(version = 1) {}
        openCurrent().also { RoomRideRepository(it.rideDao()).unfinishedRide() }.close()
        val connection = BundledSQLiteDriver().open(file.path)
        val current = try {
            connection.prepare("PRAGMA user_version").use { it.step(); it.getLong(0).toInt() }
        } finally {
            connection.close()
        }

        val exported = schemas.listFiles().orEmpty().mapNotNull { it.nameWithoutExtension.toIntOrNull() }.sorted()
        assertEquals((1..current).toList(), exported, "bump the version only with its schema exported (Room exportSchema)")
        assertTrue(exported.all { schema(it)["version"]!!.jsonPrimitive.int == it })
    }
}
