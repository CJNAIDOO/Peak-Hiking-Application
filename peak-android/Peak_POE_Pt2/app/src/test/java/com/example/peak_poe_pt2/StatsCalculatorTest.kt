package com.example.peak_poe_pt2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit tests for profile stats (Feature 4). Runs on every push via GitHub Actions
 * (./gradlew testDebugUnitTest). The same cases are tested on the API side in
 * peak-api/tests/statsCalculator.test.js, so phone and server stats agree.
 */
class StatsCalculatorTest {

    private fun trip(
        distanceMeters: Double,
        movingTimeMs: Long,
        elevation: Double = 0.0,
        endTime: Long? = 1_000L,
        status: TripStatus = TripStatus.COMPLETED
    ) = TripEntity(
        userId = "user-a",
        startTime = 0L,
        endTime = endTime,
        distanceMeters = distanceMeters,
        elevationGainMeters = elevation,
        movingTimeMs = movingTimeMs,
        status = status
    )

    @Test
    fun noHikes_givesZerosAndNoPace() {
        val stats = StatsCalculator.calculate(emptyList())
        assertEquals(0, stats.totalHikes)
        assertEquals(0.0, stats.totalDistanceMeters, 0.001)
        assertNull(stats.averagePaceSecondsPerKm)
        assertNull(stats.lastHikeAt)
    }

    @Test
    fun oneHike_oneKmInTenMinutes_is600SecondsPerKm() {
        val stats = StatsCalculator.calculate(listOf(trip(1000.0, 600_000)))
        assertEquals(1, stats.totalHikes)
        assertEquals(600.0, stats.averagePaceSecondsPerKm!!, 0.001)
        assertEquals(1000.0, stats.longestHikeMeters, 0.001)
    }

    @Test
    fun pace_isWeightedByDistance_notAveragedPerHike() {
        // 1 km in 10 min + 3 km in 18 min = 4 km in 28 min = 420 s/km (a naive mean would give 480)
        val stats = StatsCalculator.calculate(listOf(trip(1000.0, 600_000), trip(3000.0, 1_080_000)))
        assertEquals(420.0, stats.averagePaceSecondsPerKm!!, 0.001)
        assertEquals(2000.0, stats.averageDistanceMeters, 0.001)
    }

    @Test
    fun hikesUnder10m_areIgnoredForPace_butStillCounted() {
        val stats = StatsCalculator.calculate(listOf(trip(1000.0, 600_000), trip(0.0, 300_000)))
        assertEquals(2, stats.totalHikes)
        assertEquals(600.0, stats.averagePaceSecondsPerKm!!, 0.001)
        assertEquals(900_000L, stats.totalMovingTimeMs)
    }

    @Test
    fun inProgressTrip_isNotCounted() {
        val stats = StatsCalculator.calculate(
            listOf(trip(1000.0, 600_000), trip(5000.0, 900_000, endTime = null, status = TripStatus.IN_PROGRESS))
        )
        assertEquals(1, stats.totalHikes)
        assertEquals(1000.0, stats.totalDistanceMeters, 0.001)
    }

    @Test
    fun totals_longestAndLatestHike() {
        val stats = StatsCalculator.calculate(
            listOf(
                trip(500.0, 300_000, elevation = 20.0, endTime = 2_000L),
                trip(2500.0, 900_000, elevation = 80.0, endTime = 5_000L)
            )
        )
        assertEquals(3000.0, stats.totalDistanceMeters, 0.001)
        assertEquals(100.0, stats.totalElevationGainMeters, 0.001)
        assertEquals(2500.0, stats.longestHikeMeters, 0.001)
        assertEquals(5_000L, stats.lastHikeAt)
    }
}