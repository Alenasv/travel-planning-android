package com.example.travel_planning

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.example.travel_planning.db.AppDatabase
import com.example.travel_planning.db.MIGRATION_2_3
import com.example.travel_planning.db.MIGRATION_3_4
import com.example.travel_planning.db.entities.PlaceEntity
import com.example.travel_planning.repository.DraftStore
import com.example.travel_planning.repository.InstallationIdStore
import com.example.travel_planning.repository.InteractionQueue
import com.example.travel_planning.repository.TripDraft
import com.example.travel_planning.repository.TripRepository
import com.example.travel_planning.ui.Trip
import com.example.travel_planning.utils.AtomicFiles
import com.example.travel_planning.utils.Place
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.UUID

class PersistenceTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun tripRepository(db: AppDatabase) = TripRepository(
        db,
        db.tripDao(),
        db.placeDao(),
        InteractionQueue(db.interactionEventDao(), InstallationIdStore(context))
    )
    private fun place(id: String) = PlaceEntity(place_id = id, name = id, category = "Test",
        address = "", work_time = null, description = null, imageFilename = null, tags = null)

    @Test
    fun sharedPlaceSurvivesDeletionAndOrderSurvivesReopen() = runBlocking {
        val name = "test-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
        try {
            var repo = tripRepository(db)
            val first = repo.saveTrip(0, "First", "", "", listOf(place("b"), place("a")))
            val second = repo.saveTrip(0, "Second", "", "", listOf(place("a")))
            repo.deleteTripById(second)
            db.close()
            db = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
            repo = tripRepository(db)
            assertEquals(listOf("b", "a"), repo.getTripForUI(first)!!.places.map { it.id })
            assertNotNull(repo.getPlaceForUI("a"))
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun failedSaveRollsBackTripAndPlaces() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val repo = tripRepository(db)
            val existing = repo.saveTrip(0, "Original", "", "", listOf(place("old")))
            db.openHelper.writableDatabase.execSQL("""
                CREATE TRIGGER reject_place BEFORE INSERT ON place
                WHEN NEW.place_id = 'broken' BEGIN SELECT RAISE(ABORT, 'test failure'); END
            """.trimIndent())
            for (id in listOf(0L, existing)) {
                var failed = false
                try {
                    repo.saveTrip(id, "Changed", "", "", listOf(place("new"), place("broken")))
                } catch (e: Exception) {
                    failed = true
                }
                assertTrue(failed)
            }
            assertEquals("Original", repo.getTripForUI(existing)!!.title)
            assertEquals(listOf("old"), repo.getTripForUI(existing)!!.places.map { it.id })
            assertNull(repo.getPlaceForUI("new"))
            assertEquals(1, db.tripDao().getTripWithPlaces(existing)!!.places.size)
            db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM trip").use {
                assertTrue(it.moveToFirst())
                assertEquals(1, it.getInt(0))
            }
        } finally { db.close() }
    }

    @Test
    fun recordsOnlyPlacesNewlySavedInATrip() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val repo = tripRepository(db)
            val events = db.interactionEventDao()
            val tripId = repo.saveTrip(0, "Trip", "", "", listOf(place("old")))
            val first = events.pending(10).single()
            assertEquals("old", first.placeId)

            repo.saveTrip(tripId, "Trip", "", "Updated notes", listOf(place("old")))
            assertEquals(listOf(first), events.pending(10))

            repo.saveTrip(tripId, "Trip", "", "", listOf(place("new"), place("new"), place("old")))
            repo.saveTrip(tripId, "Trip", "", "", listOf(place("new")))
            val saved = events.pending(10).filter { it.type == "place_added" }
            assertEquals(2, saved.size)
            assertEquals(setOf("old", "new"), saved.map { it.placeId }.toSet())
            assertTrue(saved.all { it.type == "place_added" && it.category == "Test" })
        } finally {
            db.close()
        }
    }

    @Test
    fun failedPlaceEventRollsBackTripAndQueue() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val repo = tripRepository(db)
            val tripId = repo.saveTrip(0, "Original", "", "", listOf(place("old")))
            val events = db.interactionEventDao()
            val originalEvents = events.pending(10)
            db.openHelper.writableDatabase.execSQL("""
                CREATE TRIGGER reject_interaction BEFORE INSERT ON interaction_event
                WHEN NEW.placeId = 'broken' BEGIN SELECT RAISE(ABORT, 'test failure'); END
            """.trimIndent())

            val result = runCatching {
                repo.saveTrip(tripId, "Changed", "", "", listOf(place("new"), place("broken")))
            }
            assertTrue(result.isFailure)
            assertEquals("Original", repo.getTripForUI(tripId)!!.title)
            assertEquals(listOf("old"), repo.getTripForUI(tripId)!!.places.map { it.id })
            assertEquals(originalEvents, events.pending(10))
        } finally {
            db.close()
        }
    }

    @Test
    fun migrationPreservesVersionTwoData() = runBlocking {
        val name = "migration-${UUID.randomUUID()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE trip (id_ INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, date TEXT, notes TEXT)")
                        db.execSQL("CREATE TABLE place (id_ INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, place_id TEXT NOT NULL, name TEXT NOT NULL, category TEXT NOT NULL, address TEXT NOT NULL, work_time TEXT, description TEXT, imageFilename TEXT, tags TEXT)")
                        db.execSQL("CREATE TABLE trip_place_cross_ref (tripId INTEGER NOT NULL, placeId INTEGER NOT NULL, PRIMARY KEY(tripId, placeId))")
                        db.execSQL("INSERT INTO trip VALUES (1, 'Saved', NULL, NULL)")
                        db.execSQL("INSERT INTO place VALUES (1, 'a', 'A', 'Test', '', NULL, NULL, NULL, NULL)")
                        db.execSQL("INSERT INTO place VALUES (2, 'b', 'B', 'Test', '', NULL, NULL, NULL, NULL)")
                        db.execSQL("INSERT INTO trip_place_cross_ref VALUES (1, 2), (1, 1)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                }).build())
        helper.writableDatabase
        helper.close()
        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4).build()
        try {
            val repo = tripRepository(db)
            assertEquals("Saved", repo.getTripForUI(1)!!.title)
            assertEquals(listOf("a", "b"), repo.getTripForUI(1)!!.places.map { it.id })
            assertTrue(db.interactionEventDao().pending(10).isEmpty())
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun interactionQueueSurvivesReopeningDatabase() = runBlocking {
        val name = "interaction-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
        try {
            InteractionQueue(db.interactionEventDao(), InstallationIdStore(context))
                .enqueue("category_opened", "Музеи")
            db.close()
            db = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
            val dao = db.interactionEventDao()
            InteractionQueue(dao, InstallationIdStore(context))
                .enqueue("place_added", "Музеи", "museum-1")

            val events = dao.pending(10)
            assertEquals(2, events.size)
            assertEquals(2, events.map { UUID.fromString(it.id) }.distinct().size)
            assertEquals(1, events.map { UUID.fromString(it.installationId) }.distinct().size)
            assertTrue(events.all { it.occurredAt > 0 })
            assertNull(events.single { it.type == "category_opened" }.placeId)
            val addedPlace = events.single { it.type == "place_added" }
            assertEquals("museum-1", addedPlace.placeId)

            dao.deleteByIds(listOf(addedPlace.id))
            assertEquals("category_opened", dao.pending(10).single().type)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun recordsOnlyExcludedRecommendationsOnFirstSave() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val repo = tripRepository(db)
            val recommendations = mapOf("kept" to "Test", "excluded" to "Museum")
            val id = repo.saveTrip(0, "AI trip", "", "", listOf(place("kept")), recommendations)
            repo.saveTrip(id, "AI trip", "", "Note", listOf(place("kept")), recommendations)
            val events = db.interactionEventDao().pending(10)
            assertEquals(listOf("kept"), events.filter { it.type == "place_added" }.map { it.placeId })
            val excluded = events.single { it.type == "recommendation_excluded" }
            assertEquals("excluded", excluded.placeId)
            assertEquals("Museum", excluded.category)
        } finally {
            db.close()
        }
    }

    @Test
    fun failedRecommendationEventRollsBackNewTripAndEvents() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            db.openHelper.writableDatabase.execSQL("""
                CREATE TRIGGER reject_exclusion BEFORE INSERT ON interaction_event
                WHEN NEW.type = 'recommendation_excluded' BEGIN SELECT RAISE(ABORT, 'test failure'); END
            """.trimIndent())
            val result = runCatching {
                tripRepository(db).saveTrip(0, "AI trip", "", "", listOf(place("kept")), mapOf("excluded" to "Museum"))
            }
            assertTrue(result.isFailure)
            assertNull(db.placeDao().getByPlaceId("kept"))
            assertTrue(db.interactionEventDao().pending(10).isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun recordsRemovalOnlyAfterLastSavedTripLosesPlace() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val repo = tripRepository(db)
            val dao = db.interactionEventDao()
            val museum = place("museum").copy(category = "Музеи")
            val first = repo.saveTrip(0, "First", "", "", listOf(museum))
            val second = repo.saveTrip(0, "Second", "", "", listOf(museum))
            repo.saveTrip(first, "First", "", "Note", listOf(museum))
            repo.saveTrip(first, "First", "", "", emptyList())
            assertTrue(dao.pending(20).none { it.type == "place_removed" })

            repo.saveTrip(second, "Second", "", "", emptyList())
            repo.saveTrip(second, "Second", "", "", emptyList())
            val removed = dao.pending(20).single { it.type == "place_removed" }
            assertEquals("museum", removed.placeId)
            assertEquals("Музеи", removed.category)
            val before = dao.pending(20).count { it.type == "place_added" }
            repo.saveTrip(first, "First", "", "", listOf(museum))
            assertEquals(before + 1, dao.pending(20).count { it.type == "place_added" })
        } finally {
            db.close()
        }
    }

    @Test
    fun deletingTripRecordsOnlyPlacesAbsentFromOtherTrips() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val repo = tripRepository(db)
            val shared = place("shared")
            val unique = place("unique")
            val tripId = repo.saveTrip(0, "Trip", "", "", listOf(shared, unique, unique))
            repo.saveTrip(0, "Other", "", "", listOf(shared))
            repo.deleteTripById(tripId)
            repo.deleteTripById(tripId)
            val removed = db.interactionEventDao().pending(20).filter { it.type == "place_removed" }
            assertEquals(listOf("unique"), removed.map { it.placeId })
        } finally {
            db.close()
        }
    }

    @Test
    fun failedRemovalEventRollsBackEditingAndDeletion() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val repo = tripRepository(db)
            val dao = db.interactionEventDao()
            val tripId = repo.saveTrip(0, "Original", "", "", listOf(place("museum")))
            val originalEvents = dao.pending(20)
            db.openHelper.writableDatabase.execSQL("""
                CREATE TRIGGER reject_removed BEFORE INSERT ON interaction_event
                WHEN NEW.type = 'place_removed' BEGIN SELECT RAISE(ABORT, 'test failure'); END
            """.trimIndent())

            assertTrue(runCatching {
                repo.saveTrip(tripId, "Changed", "", "", emptyList())
            }.isFailure)
            assertTrue(runCatching { repo.deleteTripById(tripId) }.isFailure)
            val persisted = requireNotNull(repo.getTripForUI(tripId))
            assertEquals("Original", persisted.title)
            assertEquals(listOf("museum"), persisted.places.map { it.id })
            assertEquals(originalEvents, dao.pending(20))
        } finally {
            db.close()
        }
    }

    @Test
    fun draftCanBeReadByNewStoreWithoutCatalog() {
        val store = DraftStore(context)
        val id = store.newId()
        val place = Place("outside", "Outside catalog", "", null, "Test", null, null, emptyList())
        val draft = TripDraft(
            Trip(id = 0, title = "Draft", date = "Date", notes = "Notes", places = listOf(place)),
            recommendedCategoriesByPlaceId = mapOf(place.id to place.category, "excluded" to "Museum")
        )
        try {
            store.write(id, draft)
            assertEquals(draft, DraftStore(context).read(id))
        } finally {
            File(context.filesDir, "drafts/$id.json").delete()
        }
    }

    @Test
    fun atomicReadRecoversPreviousFileAfterInterruptedWrite() {
        val file = File(context.cacheDir, "atomic-${UUID.randomUUID()}.json")
        try {
            AtomicFiles.write(file, "[1]")
            assertTrue(file.renameTo(File(file.path + ".bak")))
            file.writeText("[")
            assertEquals("[1]", AtomicFiles.read(file))
        } finally {
            file.delete()
            File(file.path + ".bak").delete()
        }
    }
}
