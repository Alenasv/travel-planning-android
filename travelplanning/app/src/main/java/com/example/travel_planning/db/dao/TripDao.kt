package com.example.travel_planning.db.dao

import androidx.room.*
import com.example.travel_planning.db.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrip(trip: TripEntity): Long

    @Update
    suspend fun updateTrip(trip: TripEntity)

    @Query("SELECT * FROM trip")
    fun getAllTrips(): Flow<List<TripEntity>>

    @Delete
    suspend fun deleteTrip(trip: TripEntity)

    @Transaction
    @Query("SELECT * FROM trip WHERE id_ = :tripId")
    suspend fun getTripWithPlaces(tripId: Long): TripWithPlaces?

    @Query("DELETE FROM trip_place_cross_ref WHERE tripId = :tripId")
    suspend fun deleteAllCrossRefs(tripId: Long)

    @Query("SELECT place.* FROM place INNER JOIN trip_place_cross_ref AS ref ON place.id_ = ref.placeId WHERE ref.tripId = :tripId ORDER BY ref.position, ref.placeId")
    suspend fun getOrderedPlaces(tripId: Long): List<PlaceEntity>

    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM trip_place_cross_ref AS ref
            JOIN trip ON trip.id_ = ref.tripId
            JOIN place ON place.id_ = ref.placeId
            WHERE place.place_id = :placeId
        )
    """)
    suspend fun isPlaceInSavedTrip(placeId: String): Boolean

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM trip_place_cross_ref WHERE tripId = :tripId")
    suspend fun nextPosition(tripId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRef(crossRef: TripPlaceCrossRef)

    @Query("DELETE FROM trip_place_cross_ref WHERE tripId = :tripId AND placeId = :placeId")
    suspend fun deleteCrossRef(tripId: Long, placeId: Long)
}
