package com.example.peak_poe_pt2.network

import com.example.peak_poe_pt2.TripEntity

// Request body for POST /api/hikes.
// Field names must match what hikesController.js validates.
data class HikeRequest(
    val remoteId: String,
    val startTime: Long,
    val endTime: Long,
    val movingTimeMs: Long,
    val distanceMeters: Double,
    val elevationGainMeters: Double
)

// One hike as stored in Firestore and returned by the API
data class Hike(
    val hikeId: String,
    val userId: String,
    val remoteId: String,
    val startTime: Long,
    val endTime: Long,
    val movingTimeMs: Long,
    val distanceMeters: Double,
    val elevationGainMeters: Double,
    val createdAt: String,
    val updatedAt: String
)

// Response from POST /api/hikes. created = false means the hike was already on the
// server and was overwritten (a retried upload), which still counts as a successful sync.
data class CreateHikeResponse(
    val message: String,
    val created: Boolean,
    val hike: Hike
)

// Response from GET /api/hikes
data class HikesListResponse(
    val hikes: List<Hike>
)

/**
 * Converts a local Room trip into the body the API expects.
 * Returns null for trips that aren't finished (no endTime): those must never be uploaded.
 * The owner isn't sent: the API takes it from the JWT, so it can't be spoofed.
 */
fun TripEntity.toHikeRequest(): HikeRequest? {
    val finishedAt = endTime ?: return null
    return HikeRequest(
        remoteId = remoteId,
        startTime = startTime,
        endTime = finishedAt,
        movingTimeMs = movingTimeMs,
        distanceMeters = distanceMeters,
        elevationGainMeters = elevationGainMeters
    )
}