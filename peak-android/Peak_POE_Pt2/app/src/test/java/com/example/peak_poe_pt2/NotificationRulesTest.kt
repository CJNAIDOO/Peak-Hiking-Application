package com.example.peak_poe_pt2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationRulesTest {

    @Test
    fun milestoneUnit_followsTheChosenUnits() {
        assertEquals(1000.0, NotificationRules.milestoneUnitMeters(UnitSystem.METRIC), 0.0)
        assertEquals(1609.344, NotificationRules.milestoneUnitMeters(UnitSystem.IMPERIAL), 0.0)
    }

    @Test
    fun milestonesCompleted_countsWholeKilometres() {
        assertEquals(0, NotificationRules.milestonesCompleted(999.9, 1000.0))
        assertEquals(1, NotificationRules.milestonesCompleted(1000.0, 1000.0))
        assertEquals(3, NotificationRules.milestonesCompleted(3_750.0, 1000.0))
    }

    @Test
    fun milestonesCompleted_countsWholeMiles() {
        assertEquals(0, NotificationRules.milestonesCompleted(1_600.0, NotificationRules.METERS_PER_MILE))
        assertEquals(2, NotificationRules.milestonesCompleted(3_300.0, NotificationRules.METERS_PER_MILE))
    }

    @Test
    fun milestonesCompleted_isZeroForBadInput() {
        assertEquals(0, NotificationRules.milestonesCompleted(0.0, 1000.0))
        assertEquals(0, NotificationRules.milestonesCompleted(-50.0, 1000.0))
        assertEquals(0, NotificationRules.milestonesCompleted(Double.NaN, 1000.0))
        assertEquals(0, NotificationRules.milestonesCompleted(5_000.0, 0.0))
    }

    @Test
    fun masterSwitchOff_hidesEveryCategory() {
        NotificationCategory.entries.forEach { category ->
            assertFalse(NotificationRules.shouldShow(category, false, true, true, true))
        }
    }

    @Test
    fun categorySwitch_onlyHidesItsOwnCategory() {
        // Milestones off, the other two on
        assertFalse(NotificationRules.shouldShow(NotificationCategory.MILESTONES, true, false, true, true))
        assertTrue(NotificationRules.shouldShow(NotificationCategory.RECAP_REMINDERS, true, false, true, true))
        assertTrue(NotificationRules.shouldShow(NotificationCategory.SYNC_UPDATES, true, false, true, true))
    }

    @Test
    fun everythingOn_showsEveryCategory() {
        NotificationCategory.entries.forEach { category ->
            assertTrue(NotificationRules.shouldShow(category, true, true, true, true))
        }
    }
}