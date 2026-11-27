package com.example.peak_poe_pt2

import android.content.Context
import kotlin.math.roundToInt

object UnitFormatter {

    fun formatDistance(km: Double, system: UnitSystem): String {
        return if (system == UnitSystem.IMPERIAL) {
            val miles = km * 0.621371
            "%.1f mi".format(miles)
        } else {
            "%.1f km".format(km)
        }
    }

    /** e.g. "120 m gain"; the word "gain" comes from strings.xml so it is translated (Part 3). */
    fun formatElevation(context: Context, meters: Double, system: UnitSystem): String {
        return if (system == UnitSystem.IMPERIAL) {
            context.getString(R.string.elevation_gain_ft, (meters * 3.28084).toInt())
        } else {
            context.getString(R.string.elevation_gain_m, meters.toInt())
        }
    }

    // ===== Part 3: profile stats =====

    /** A plain distance in metres/feet, e.g. total elevation gain on the stats card. */
    fun formatMeters(meters: Double, system: UnitSystem): String {
        return if (system == UnitSystem.IMPERIAL) {
            "${(meters * 3.28084).roundToInt()} ft"
        } else {
            "${meters.roundToInt()} m"
        }
    }

    /**
     * Average pace as minutes'seconds" per km or per mile, e.g. 12'30"/km.
     * Null pace (no hike long enough) shows as --'--".
     */
    fun formatPace(secondsPerKm: Double?, system: UnitSystem): String {
        val suffix = if (system == UnitSystem.IMPERIAL) "/mi" else "/km"
        if (secondsPerKm == null || secondsPerKm <= 0.0 || secondsPerKm.isNaN()) return "--'--\"$suffix"

        val secondsPerUnit = if (system == UnitSystem.IMPERIAL) secondsPerKm * 1.609344 else secondsPerKm
        val total = secondsPerUnit.roundToInt()
        return "${total / 60}'${(total % 60).toString().padStart(2, '0')}\"$suffix"
    }

    /** Moving time as 1h 05m, or 12m 30s when under an hour. */
    fun formatDuration(ms: Long): String {
        val totalSeconds = (ms / 1000).coerceAtLeast(0)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) "%dh %02dm".format(hours, minutes) else "%dm %02ds".format(minutes, seconds)
    }
}