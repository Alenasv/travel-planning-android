package com.example.travel_planning.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.travel_planning.db.entities.InteractionEventEntity

@Dao
interface InteractionEventDao {
    @Insert
    suspend fun insert(event: InteractionEventEntity)

    @Query("SELECT * FROM interaction_event ORDER BY occurredAt, id LIMIT :limit")
    suspend fun pending(limit: Int): List<InteractionEventEntity>

    @Query("DELETE FROM interaction_event WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}
