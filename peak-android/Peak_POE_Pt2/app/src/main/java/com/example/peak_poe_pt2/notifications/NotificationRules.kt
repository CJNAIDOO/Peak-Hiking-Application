package com.example.peak_poe_pt2

import kotlin.math.floor

/** The kinds of notification PEAK sends. Each has its own switch in Settings and its own channel. */
enum class NotificationCategory {
    MILESTONES,
    RECAP_REMINDERS,
    SYNC_UPDATES
}

/**
 * Pure rules behind real-time notifications.
 * Every rule here is covered by NotificationRulesTest and runs in CI.
 */
object NotificationRules {

    const val METERS_PER_KM = 1000.0
    const val METERS_PER_MILE = 1609.344

    /** Milestones follow the units chosen in Settings: every kilometre, or every mile. */
    fun milestoneUnitMeters(system: UnitSystem): Double =
        if (system == UnitSystem.IMPERIAL) METERS_PER_MILE else METERS_PER_KM

    /** Whole kilometres (or miles) completed so far. */
    fun milestonesCompleted(distanceMeters: Double, unitMeters: Double): Int {
        if (distanceMeters <= 0.0 || unitMeters <= 0.0 || distanceMeters.isNaN()) return 0
        return floor(distanceMeters / unitMeters).toInt()
    }

    /** The master switch hides everything; each category switch only hides its own category. */
    fun shouldShow(
        category: NotificationCategory,
        masterEnabled: Boolean,
        milestonesEnabled: Boolean,
        recapRemindersEnabled: Boolean,
        syncUpdatesEnabled: Boolean
    ): Boolean {
        if (!masterEnabled) return false
        return when (category) {
            NotificationCategory.MILESTONES -> milestonesEnabled
            NotificationCategory.RECAP_REMINDERS -> recapRemindersEnabled
            NotificationCategory.SYNC_UPDATES -> syncUpdatesEnabled
        }
    }
}