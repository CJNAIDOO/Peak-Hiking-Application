package com.example.peak_poe_pt2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapRulesTest {

    @Test
    fun clean_trimsAndLimitsText() {
        val result = RecapRules.clean("  Lion's Head  ", "x".repeat(600), 4)
        assertEquals("Lion's Head", result.title)
        assertEquals(RecapRules.MAX_NOTES_LENGTH, result.notes.length)
        assertEquals(4, result.rating)
    }

    @Test
    fun clean_keepsRatingBetweenZeroAndFive() {
        assertEquals(5, RecapRules.clean("a", "b", 9).rating)
        assertEquals(0, RecapRules.clean("a", "b", -2).rating)
    }

    @Test
    fun clean_limitsTitleLength() {
        assertEquals(RecapRules.MAX_TITLE_LENGTH, RecapRules.clean("t".repeat(80), "", 0).title.length)
    }

    @Test
    fun pace_isSecondsPerKmOverMovingTime() {
        // 5 km in 50 minutes = 600 s/km (10:00 per km)
        assertEquals(600.0, RecapRules.paceSecondsPerKm(5_000.0, 50 * 60 * 1000L)!!, 0.001)
    }

    @Test
    fun pace_isNullForTinyOrTimelessHikes() {
        assertNull(RecapRules.paceSecondsPerKm(5.0, 60_000L))
        assertNull(RecapRules.paceSecondsPerKm(2_000.0, 0L))
    }

    @Test
    fun projection_putsNorthAtTheTop() {
        // Walking due north: the second point must be drawn higher (smaller y) than the first
        val points = listOf(-33.96 to 18.40, -33.95 to 18.40)
        val projected = RouteProjection.project(points, 400f, 200f, 10f)
        assertTrue(projected[1].second < projected[0].second)
    }

    @Test
    fun projection_staysInsideThePadding() {
        val points = listOf(-33.96 to 18.40, -33.95 to 18.42, -33.97 to 18.45, -33.94 to 18.41)
        val padding = 16f
        RouteProjection.project(points, 300f, 180f, padding).forEach { (x, y) ->
            assertTrue("x=$x", x >= padding - 0.01f && x <= 300f - padding + 0.01f)
            assertTrue("y=$y", y >= padding - 0.01f && y <= 180f - padding + 0.01f)
        }
    }

    @Test
    fun projection_drawsAStationaryHikeInTheMiddle() {
        val projected = RouteProjection.project(listOf(-33.9 to 18.4, -33.9 to 18.4), 200f, 100f, 10f)
        projected.forEach { (x, y) ->
            assertEquals(100f, x, 0.01f)
            assertEquals(50f, y, 0.01f)
        }
    }

    @Test
    fun projection_isEmptyWhenThereIsNothingToDraw() {
        assertTrue(RouteProjection.project(emptyList(), 200f, 100f, 10f).isEmpty())
        assertTrue(RouteProjection.project(listOf(-33.9 to 18.4), 10f, 10f, 10f).isEmpty())
    }
}