package com.example.travel_planning.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.travel_planning.db.dao.InteractionEventDao
import com.example.travel_planning.db.dao.PlaceDao
import com.example.travel_planning.db.dao.TripDao
import com.example.travel_planning.db.entities.PlaceEntity
import com.example.travel_planning.db.entities.InteractionEventEntity
import com.example.travel_planning.db.entities.TripEntity
import com.example.travel_planning.db.entities.TripPlaceCrossRef

@Database(
    entities = [PlaceEntity::class, TripEntity::class, TripPlaceCrossRef::class, InteractionEventEntity::class],
    version = 4,
    exportSchema = false
)
@TypeConverters(TagConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun placeDao(): PlaceDao
    abstract fun tripDao(): TripDao
    abstract fun interactionEventDao(): InteractionEventDao
}
