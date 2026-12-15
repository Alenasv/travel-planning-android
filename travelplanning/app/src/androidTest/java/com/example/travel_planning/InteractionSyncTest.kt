package com.example.travel_planning

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.travel_planning.db.AppDatabase
import com.example.travel_planning.db.entities.InteractionEventEntity
import com.example.travel_planning.network.InteractionBatch
import com.example.travel_planning.network.InteractionBatchResponse
import com.example.travel_planning.network.RejectedInteraction
import com.example.travel_planning.sync.InteractionSync
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class InteractionSyncTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun appliesPartialAcknowledgmentsByIdAndRejectionsByBatchIndex() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = db.interactionEventDao()
            for (id in listOf("first", "invalid", "remaining")) dao.insert(event(id))
            val sync = InteractionSync(dao) { batch ->
                assertEquals(listOf("first", "invalid", "remaining"), batch.events.map { it.id })
                Response.success(InteractionBatchResponse(listOf("first", "other"), listOf(
                    RejectedInteraction(1, null, "invalid_event")
                )))
            }
            assertTrue(sync.needsRetry())
            assertEquals(listOf("remaining"), dao.pending(100).map { it.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun resendsIdenticalPayloadAfterLostResponse() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = db.interactionEventDao()
            dao.insert(event("first"))
            val sent = mutableListOf<InteractionBatch>()
            val sync = InteractionSync(dao) { batch ->
                sent.add(batch)
                if (sent.size == 1) throw IOException("Response lost")
                Response.success(InteractionBatchResponse(listOf("first"), emptyList()))
            }
            assertTrue(sync.needsRetry())
            assertFalse(sync.needsRetry())
            assertEquals(sent[0], sent[1])
            assertTrue(dao.pending(100).isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun removalWaitsForServerSupportAndRetriesWithOriginalPayload() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = db.interactionEventDao()
            repeat(101) { index ->
                dao.insert(event("removed-$index").copy(type = "place_removed", placeId = "museum-$index"))
            }
            dao.insert(event("supported").copy(occurredAt = Long.MAX_VALUE))
            assertFalse(InteractionSync(dao, listOf("category_opened")) { batch ->
                assertEquals(listOf("supported"), batch.events.map { it.id })
                Response.success(InteractionBatchResponse(listOf("supported"), emptyList()))
            }.needsRetry())
            assertEquals(101, dao.pending(200).size)

            val sent = mutableListOf<InteractionBatch>()
            val sync = InteractionSync(dao, listOf("place_removed")) { batch ->
                sent.add(batch)
                if (sent.size == 1) throw IOException("Response lost")
                Response.success(InteractionBatchResponse(batch.events.map { it.id }, emptyList()))
            }
            assertTrue(sync.needsRetry())
            assertEquals(101, dao.pending(200).size)
            assertFalse(sync.needsRetry())
            assertEquals(sent[0], sent[1])
            assertTrue(dao.pending(200).isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun reducesBatchSizeAfter413() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = db.interactionEventDao()
            dao.insert(event("first"))
            dao.insert(event("second"))
            val sizes = mutableListOf<Int>()
            val sync = InteractionSync(dao) { batch ->
                sizes.add(batch.events.size)
                if (batch.events.size > 1) Response.error(413, "".toResponseBody())
                else Response.success(InteractionBatchResponse(batch.events.map { it.id }, emptyList()))
            }
            assertFalse(sync.needsRetry())
            assertEquals(listOf(2, 1, 1), sizes)
            assertTrue(dao.pending(100).isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun unsupportedEventsDoNotFillUploadBatch() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = db.interactionEventDao()
            repeat(101) { index ->
                dao.insert(event("unsupported-$index").copy(type = "unsupported_event", occurredAt = 0))
            }
            val excluded = event("excluded").copy(type = "recommendation_excluded", placeId = "museum-1")
            dao.insert(excluded)
            var requests = 0
            val sync = InteractionSync(dao) { batch ->
                requests++
                val payload = batch.events.single()
                assertEquals(excluded.id, payload.id)
                assertEquals(excluded.type, payload.type)
                assertEquals(excluded.placeId, payload.placeId)
                assertEquals(excluded.occurredAt, payload.occurredAt)
                Response.success(InteractionBatchResponse(listOf(excluded.id), emptyList()))
            }
            assertFalse(sync.needsRetry())
            assertEquals(1, requests)
            assertEquals(101, dao.pending(200).size)
            assertTrue(dao.pending(200).none { it.id == excluded.id })
        } finally {
            db.close()
        }
    }

    private fun event(id: String) = InteractionEventEntity(
        id = id,
        installationId = "installation",
        type = "category_opened",
        category = "Музеи",
        placeId = null,
        occurredAt = 1764583200000
    )
}
