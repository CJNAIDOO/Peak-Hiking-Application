package com.example.peak_poe_pt2

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

//code attribution
//this method was taken from
//Android Dev Docs
//https://developer.android.com/training/data-storage/room
@Database(
    entities = [TripEntity::class, TrackPointEntity::class, HikeRecapEntity::class],
    version = 3,
    exportSchema = false
)
// Code Attribution
// This method was adapted from Stack Overflow
// https://stackoverflow.com/questions/44608980/android-room-kotlin-pattern
// Ahasan
// https://stackoverflow.com/users/2328444/ahasan
abstract class PeakDatabase : RoomDatabase() {

    abstract fun trackDao(): TrackDao

    abstract fun hikeRecapDao(): HikeRecapDao

    companion object {
        private const val TAG = "PeakDatabase"

        @Volatile
        private var INSTANCE: PeakDatabase? = null

        // Code Attribution
        // This migration pattern was adapted from the official Android Developer documentation
        // Link: https://developer.android.com/training/data-storage/room/migrating-db-versions
        // Google / Android Open Source Project
        /**
         * Version 1 -> 2 (Part 3): adds per-user ownership, a server identity, moving time
         * and a sync flag to the trips table, without losing hikes recorded in Part 2.
         *
         * Existing trips get userId = '' (no owner). They are not shown to any account and
         * are never uploaded, because every query filters on the logged-in user's id.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Log.d(TAG, "Running migration 1 -> 2 on trips table")

                db.execSQL("ALTER TABLE trips ADD COLUMN userId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE trips ADD COLUMN remoteId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE trips ADD COLUMN movingTimeMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'PENDING'")

                // Give every old trip its own unique server id (32 random hex characters).
                db.execSQL("UPDATE trips SET remoteId = lower(hex(randomblob(16))) WHERE remoteId = ''")

                // Best available estimate of moving time for old completed trips: their full duration.
                db.execSQL(
                    "UPDATE trips SET movingTimeMs = endTime - startTime " +
                            "WHERE endTime IS NOT NULL AND endTime > startTime"
                )

                // Must match the index declared on TripEntity, or Room's schema check fails on open.
                db.execSQL("CREATE INDEX IF NOT EXISTS index_trips_userId ON trips(userId)")
            }
        }

        /**
         * Version 2 -> 3 (Hike Recap): adds the hike_recaps table. Existing trips and
         * points are untouched. The SQL matches what Room generates for HikeRecapEntity.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Log.d(TAG, "Running migration 2 -> 3: creating hike_recaps table")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `hike_recaps` (" +
                            "`tripId` INTEGER NOT NULL, " +
                            "`title` TEXT NOT NULL, " +
                            "`notes` TEXT NOT NULL, " +
                            "`rating` INTEGER NOT NULL, " +
                            "`photoPath` TEXT, " +
                            "`updatedAt` INTEGER NOT NULL, " +
                            "PRIMARY KEY(`tripId`))"
                )
            }
        }

        fun getInstance(context: Context): PeakDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PeakDatabase::class.java,
                    "peak_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}