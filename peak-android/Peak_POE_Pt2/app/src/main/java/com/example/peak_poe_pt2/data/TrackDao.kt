package com.example.peak_poe_pt2

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data access for trips and their GPS points.
 *
 * Every trip query is scoped to a userId (Part 3). The caller always passes the id of the
 * logged-in user from TokenManager, so one account can never read or sync another's hikes.
 * Track points don't need their own userId: they are only ever loaded through a tripId,
 * and trips are already user-scoped.
 */
@Dao
interface TrackDao {

    // ---------- Trips: writes ----------

    @Insert
    suspend fun insertTrip(trip: TripEntity): Long

    @Update
    suspend fun updateTrip(trip: TripEntity)

    // ---------- Trips: reads ----------

    @Query("SELECT * FROM trips WHERE id = :tripId")
    suspend fun getTrip(tripId: Long): TripEntity?

    /** The user's unfinished hike, if the app was killed mid-recording. */
    @Query("SELECT * FROM trips WHERE status = :status AND userId = :userId LIMIT 1")
    suspend fun getTripByStatus(status: TripStatus, userId: String): TripEntity?

    /** One trip, live: lets the trip summary flip from "pending" to "synced" on its own. */
    @Query("SELECT * FROM trips WHERE id = :tripId")
    fun observeTrip(tripId: Long): Flow<TripEntity?>

    @Query("SELECT * FROM trips WHERE userId = :userId ORDER BY startTime DESC")
    fun observeAllTrips(userId: String): Flow<List<TripEntity>>

    /** Finished hikes for this user; the input for local profile stats (Phase 4). */
    @Query("SELECT * FROM trips WHERE userId = :userId AND status = 'COMPLETED' ORDER BY startTime DESC")
    suspend fun getCompletedTrips(userId: String): List<TripEntity>

    /** Same as getCompletedTrips but live, so the Profile screen updates when a hike finishes or syncs. */
    @Query("SELECT * FROM trips WHERE userId = :userId AND status = 'COMPLETED' ORDER BY startTime DESC")
    fun observeCompletedTrips(userId: String): Flow<List<TripEntity>>

    // ---------- Sync (used by the offline sync worker, Phase 3) ----------

    /** Finished hikes that haven't reached the API yet, oldest first. */
    @Query(
        "SELECT * FROM trips WHERE userId = :userId AND status = 'COMPLETED' " +
                "AND syncStatus = 'PENDING' ORDER BY startTime ASC"
    )
    suspend fun getPendingTrips(userId: String): List<TripEntity>

    @Query("UPDATE trips SET syncStatus = 'SYNCED' WHERE id = :tripId")
    suspend fun markSynced(tripId: Long)

    // ---------- Track points ----------

    @Insert
    suspend fun insertTrackPoint(point: TrackPointEntity)

    @Query("SELECT * FROM track_points WHERE tripId = :tripId ORDER BY timestamp ASC")
    suspend fun getTrackPointsForTrip(tripId: Long): List<TrackPointEntity>

    @Query("SELECT * FROM track_points WHERE tripId = :tripId ORDER BY timestamp ASC")
    fun observeTrackPointsForTrip(tripId: Long): Flow<List<TrackPointEntity>>

    @Query("SELECT * FROM track_points WHERE tripId = :tripId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestTrackPoint(tripId: Long): TrackPointEntity?
}