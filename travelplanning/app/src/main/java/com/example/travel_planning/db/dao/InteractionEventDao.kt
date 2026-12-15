package com.example.travel_planning.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.travel_planning.db.entities.InteractionEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InteractionEventDao {
    @Insert
    suspend fun insert(event: InteractionEventEntity)

    @Query("SELECT * FROM interaction_event ORDER BY occurredAt, id LIMIT :limit")
    suspend fun pending(limit: Int): List<InteractionEventEntity>

    @Query("SELECT * FROM interaction_event WHERE type IN (:types) ORDER BY occurredAt, id LIMIT :limit")
    suspend fun pendingForUpload(types: List<String>, limit: Int): List<InteractionEventEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM interaction_event WHERE type IN (:types))")
    suspend fun hasPendingForUpload(types: List<String>): Boolean

    @Query("SELECT id FROM interaction_event WHERE type IN (:types) ORDER BY rowid DESC LIMIT 1")
    fun newestUploadableEventId(types: List<String>): Flow<String?>

    @Query("DELETE FROM interaction_event WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}
