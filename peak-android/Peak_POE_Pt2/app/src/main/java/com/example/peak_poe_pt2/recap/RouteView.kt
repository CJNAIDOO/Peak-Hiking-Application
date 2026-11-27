package com.example.peak_poe_pt2

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

// Code Attribution
// Custom drawing was adapted from the official Android Developer documentation
// Link: https://developer.android.com/develop/ui/views/layout/custom-views/custom-drawing
// Google / Android Open Source Project
/**
 * Draws a hike's recorded route as a line, with a dot at the start and the finish.
 * Works offline: it only needs the track points already stored in Room.
 */
class RouteView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private var route: List<Pair<Double, Double>> = emptyList()

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.peak_orange)
        style = Paint.Style.STROKE
        strokeWidth = 4f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val startPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.peak_orange)
        style = Paint.Style.FILL
    }

    private val finishPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.peak_text_primary)
        style = Paint.Style.FILL
    }

    /** points are (latitude, longitude), in the order they were recorded. */
    fun setRoute(points: List<Pair<Double, Double>>) {
        route = points
        invalidate()
    }

    fun hasRoute(): Boolean = route.size >= 2

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!hasRoute()) return

        val projected = RouteProjection.project(route, width.toFloat(), height.toFloat(), 16f * density)
        if (projected.size < 2) return

        val path = Path().apply {
            moveTo(projected.first().first, projected.first().second)
            for (i in 1 until projected.size) lineTo(projected[i].first, projected[i].second)
        }
        canvas.drawPath(path, linePaint)

        val radius = 6f * density
        canvas.drawCircle(projected.first().first, projected.first().second, radius, startPaint)
        canvas.drawCircle(projected.last().first, projected.last().second, radius, finishPaint)
    }
}