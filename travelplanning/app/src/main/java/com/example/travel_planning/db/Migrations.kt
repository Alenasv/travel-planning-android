package com.example.travel_planning.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE trip_place_cross_ref ADD COLUMN position INTEGER NOT NULL DEFAULT 0")
        db.execSQL("""
            UPDATE trip_place_cross_ref SET position = (
                SELECT COUNT(*) FROM trip_place_cross_ref AS preceding
                WHERE preceding.tripId = trip_place_cross_ref.tripId
                AND preceding.placeId < trip_place_cross_ref.placeId
            )
        """.trimIndent())
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE interaction_event (
                id TEXT NOT NULL PRIMARY KEY,
                installationId TEXT NOT NULL,
                type TEXT NOT NULL,
                category TEXT NOT NULL,
                placeId TEXT,
                occurredAt INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX index_interaction_event_occurredAt ON interaction_event (occurredAt)")
    }
}
