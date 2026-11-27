package com.example.peak_poe_pt2

import kotlin.math.cos
import kotlin.math.min

/** Pure rules for the Hike Recap feature, unit tested in RecapRulesTest. */
object RecapRules {

    const val MAX_TITLE_LENGTH = 60
    const val MAX_NOTES_LENGTH = 500

    data class CleanRecap(val title: String, val notes: String, val rating: Int)

    /** Trims text, enforces the length limits and keeps the rating between 0 and 5 stars. */
    fun clean(title: String, notes: String, rating: Int): CleanRecap = CleanRecap(
        title = title.trim().take(MAX_TITLE_LENGTH),
        notes = notes.trim().take(MAX_NOTES_LENGTH),
        rating = rating.coerceIn(0, 5)
    )

    /** Seconds per km over moving time, or null when the hike is too short for a meaningful pace. */
    fun paceSecondsPerKm(distanceMeters: Double, movingTimeMs: Long): Double? {
        if (distanceMeters < 10.0 || movingTimeMs <= 0L) return null
        return (movingTimeMs / 1000.0) / (distanceMeters / 1000.0)
    }
}

/**
 * Turns GPS points into screen coordinates so the recap can draw the route with no map tiles,
 * no Maps API key and no signal. North is up, and the route keeps its true shape
 * (longitude is scaled by cos(latitude) so east-west distances aren't stretched).
 */
object RouteProjection {

    /** points are (latitude, longitude). Returns (x, y) pixel pairs inside width x height minus padding. */
    fun project(
        points: List<Pair<Double, Double>>,
        width: Float,
        height: Float,
        padding: Float
    ): List<Pair<Float, Float>> {
        if (points.isEmpty() || width <= 2 * padding || height <= 2 * padding) return emptyList()

        val midLat = points.map { it.first }.average()
        val lngScale = cos(Math.toRadians(midLat))
        val xs = points.map { it.second * lngScale }
        val ys = points.map { it.first }

        val minX = xs.min()
        val maxX = xs.max()
        val minY = ys.min()
        val maxY = ys.max()
        val spanX = maxX - minX
        val spanY = maxY - minY

        // Standing still: every point is the same spot, so draw it in the middle
        if (spanX < 1e-9 && spanY < 1e-9) {
            return points.map { Pair(width / 2f, height / 2f) }
        }

        val drawW = width - 2 * padding
        val drawH = height - 2 * padding
        val scale = min(
            if (spanX < 1e-9) Double.MAX_VALUE else drawW / spanX,
            if (spanY < 1e-9) Double.MAX_VALUE else drawH / spanY
        )
        val offsetX = (width - spanX * scale) / 2.0
        val offsetY = (height - spanY * scale) / 2.0

        return points.indices.map { i ->
            Pair(
                (offsetX + (xs[i] - minX) * scale).toFloat(),
                // Screen y grows downwards, latitude grows northwards: flip so north is up
                (offsetY + (maxY - ys[i]) * scale).toFloat()
            )
        }
    }
}