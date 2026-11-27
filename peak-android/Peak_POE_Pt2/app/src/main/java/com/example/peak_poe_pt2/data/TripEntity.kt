package com.example.peak_poe_pt2

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

enum class TripStatus {
    IN_PROGRESS,
    COMPLETED
}

/**
 * Tracks whether a completed trip has been uploaded to the Peak API.
 * PENDING  - saved locally only (e.g. finished while offline), waiting for the sync worker.
 * SYNCED   - the API has confirmed it stored this trip.
 */
enum class SyncStatus {
    PENDING,
    SYNCED
}

/**
 * One recorded hike. Created when the user taps Start, updated continuously
 * with live stats while recording, and finalized when they tap Stop.
 *
 * Part 3 additions:
 *  - userId        : the owner of the trip (from TokenManager). Every query is filtered by it,
 *                    so two accounts on the same phone never see each other's hikes or stats.
 *  - remoteId      : a UUID generated on the device. It is the trip's identity on the server,
 *                    which makes uploads idempotent (re-sending the same trip overwrites, never duplicates).
 *  - movingTimeMs  : time actually spent moving, excluding paused periods, so pace is accurate.
 *  - syncStatus    : offline-first sync flag used by the sync worker.
 */
@Entity(
    tableName = "trips",
    indices = [Index(value = ["userId"])]
)
data class TripEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String,
    val remoteId: String = UUID.randomUUID().toString(),
    val startTime: Long,
    val endTime: Long? = null,
    val distanceMeters: Double = 0.0,
    val elevationGainMeters: Double = 0.0,
    val movingTimeMs: Long = 0L,
    val status: TripStatus = TripStatus.IN_PROGRESS,
    val syncStatus: SyncStatus = SyncStatus.PENDING
)