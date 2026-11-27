package com.example.peak_poe_pt2

/**
 * A user's profile stats (Feature 4). All values are in base units (metres, milliseconds);
 * UnitFormatter turns them into km/mi for display.
 *
 * The same shape is returned by GET /api/users/me/stats, so Gson can parse the API response
 * straight into this class, and local (offline) and server (online) stats are interchangeable.
 */
data class ProfileStats(
    val totalHikes: Int = 0,
    val totalDistanceMeters: Double = 0.0,
    val totalElevationGainMeters: Double = 0.0,
    val totalMovingTimeMs: Long = 0L,
    val averageDistanceMeters: Double = 0.0,
    /** Null when there's no hike long enough to give a meaningful pace. */
    val averagePaceSecondsPerKm: Double? = null,
    val longestHikeMeters: Double = 0.0,
    /** End time of the most recent hike, or null if there are none. */
    val lastHikeAt: Long? = null
)

/**
 * Calculates profile stats from the hikes stored on this phone.
 *
 * Mirrors peak-api/utils/statsCalculator.js exactly, so the numbers shown offline match the
 * numbers the API returns once everything has synced. Pure Kotlin with no Android calls,
 * which makes it unit-testable (see StatsCalculatorTest).
 */
object StatsCalculator {

    /** Hikes shorter than this are treated as GPS noise for pace (e.g. Start then Stop without moving). */
    const val MIN_DISTANCE_FOR_PACE_METERS = 10.0

    fun calculate(trips: List<TripEntity>): ProfileStats {
        // Only finished hikes count; an in-progress recording isn't part of the profile yet
        val completed = trips.filter { it.status == TripStatus.COMPLETED }
        if (completed.isEmpty()) return ProfileStats()

        val totalDistance = completed.sumOf { it.distanceMeters }
        val totalElevation = completed.sumOf { it.elevationGainMeters }
        val totalMovingTime = completed.sumOf { it.movingTimeMs }

        // Pace only uses hikes that actually covered ground, so standing still doesn't skew it
        val paceTrips = completed.filter {
            it.distanceMeters >= MIN_DISTANCE_FOR_PACE_METERS && it.movingTimeMs > 0
        }
        val paceDistance = paceTrips.sumOf { it.distanceMeters }
        val paceTimeMs = paceTrips.sumOf { it.movingTimeMs }

        return ProfileStats(
            totalHikes = completed.size,
            totalDistanceMeters = totalDistance,
            totalElevationGainMeters = totalElevation,
            totalMovingTimeMs = totalMovingTime,
            averageDistanceMeters = totalDistance / completed.size,
            // Weighted average: total time / total distance (not the mean of each hike's pace)
            averagePaceSecondsPerKm = if (paceDistance > 0) {
                (paceTimeMs / 1000.0) / (paceDistance / 1000.0)
            } else null,
            longestHikeMeters = completed.maxOf { it.distanceMeters },
            lastHikeAt = completed.mapNotNull { it.endTime }.maxOrNull()
        )
    }
}