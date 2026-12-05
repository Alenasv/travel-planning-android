package com.example.travel_planning.repository

import android.util.Log
import com.example.travel_planning.db.dao.InteractionEventDao
import com.example.travel_planning.db.entities.InteractionEventEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

class InteractionQueue @Inject constructor(
    private val events: InteractionEventDao,
    private val installationId: InstallationIdStore
) {
    suspend fun recordCategoryOpened(category: String) {
        recordCategoryEvent("category_opened", category)
    }

    suspend fun recordCategoryFiltered(category: String) {
        recordCategoryEvent("category_filtered", category)
    }

    private suspend fun recordCategoryEvent(type: String, category: String) {
        try {
            enqueue(type, category)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("InteractionQueue", "Could not record category interaction", error)
        }
    }

    suspend fun enqueue(type: String, category: String, placeId: String? = null) {
        val occurredAt = System.currentTimeMillis()
        val profileId = withContext(Dispatchers.IO) { installationId.getOrCreate() }
        events.insert(
            InteractionEventEntity(
                id = UUID.randomUUID().toString(),
                installationId = profileId,
                type = type,
                category = category,
                placeId = placeId,
                occurredAt = occurredAt
            )
        )
    }
}
