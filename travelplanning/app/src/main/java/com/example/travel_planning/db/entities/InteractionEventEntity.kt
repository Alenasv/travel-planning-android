package com.example.travel_planning.db.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "interaction_event", indices = [Index("occurredAt")])
data class InteractionEventEntity(
    @PrimaryKey val id: String,
    val installationId: String,
    val type: String,
    val category: String,
    val placeId: String?,
    val occurredAt: Long
)
