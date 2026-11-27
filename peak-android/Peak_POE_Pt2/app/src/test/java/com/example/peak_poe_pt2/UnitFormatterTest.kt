package com.example.peak_poe_pt2

import org.junit.Assert.assertEquals
import org.junit.Test

/** Unit tests for the stats formatting added in Part 3. */
class UnitFormatterTest {

    @Test
    fun pace_metric() {
        assertEquals("10'00\"/km", UnitFormatter.formatPace(600.0, UnitSystem.METRIC))
        assertEquals("7'00\"/km", UnitFormatter.formatPace(420.0, UnitSystem.METRIC))
    }

    @Test
    fun pace_imperial_convertsPerMile() {
        // 600 s/km * 1.609344 = 965.6 s/mi = 16'06"
        assertEquals("16'06\"/mi", UnitFormatter.formatPace(600.0, UnitSystem.IMPERIAL))
    }

    @Test
    fun pace_missing_showsDashes() {
        assertEquals("--'--\"/km", UnitFormatter.formatPace(null, UnitSystem.METRIC))
    }

    @Test
    fun duration_underAndOverAnHour() {
        assertEquals("12m 30s", UnitFormatter.formatDuration(750_000))
        assertEquals("1h 05m", UnitFormatter.formatDuration(3_900_000))
    }

    @Test
    fun meters_metricAndImperial() {
        assertEquals("100 m", UnitFormatter.formatMeters(100.0, UnitSystem.METRIC))
        assertEquals("328 ft", UnitFormatter.formatMeters(100.0, UnitSystem.IMPERIAL))
    }
}