package com.example.peak_poe_pt2

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One GPS fix captured during a hike. Rows accumulate continuously while a
 * trip is being recorded — this table is the source of truth the Polyline
 * on the map is drawn from, and what "distance"/"elevation gain" are
 * calculated from once a trip ends.
 */

@Entity(tableName = "track_points")
data class TrackPointEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val tripId: Long,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double,
    val timestamp: Long
)