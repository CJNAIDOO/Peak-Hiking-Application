package com.example.peak_poe_pt2

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Live state of the current recording, shared between TrackingService and TrackFragment.
 *
 * Moving time (Part 3) is held as two parts so the UI can show a ticking clock without the
 * service pushing an update every second:
 *  - movingTimeMs      : moving time banked from earlier segments (before the last pause)
 *  - segmentStartTime  : when the current moving segment began; null while paused or stopped
 */
data class TrackingUiState(
    val isTracking: Boolean = false,
    val isPaused: Boolean = false,
    val tripId: Long? = null,
    val startTime: Long? = null,
    val distanceMeters: Double = 0.0,
    val elevationGainMeters: Double = 0.0,
    val movingTimeMs: Long = 0L,
    val segmentStartTime: Long? = null
) {
    /** Total moving time up to [now], excluding every paused period. */
    fun currentMovingTimeMs(now: Long = System.currentTimeMillis()): Long =
        movingTimeMs + (segmentStartTime?.let { (now - it).coerceAtLeast(0L) } ?: 0L)
}

// Code Attribution
// This StateFlow pattern was adapted from Stack Overflow
// https://stackoverflow.com/questions/69693392/can-i-pass-a-mutablestateflow-object-to-a-stateflow-variable-directly
// Tenfour04
// https://stackoverflow.com/users/506796/tenfour04
object TrackingStateHolder {
    private val _state = MutableStateFlow(TrackingUiState())
    val state: StateFlow<TrackingUiState> = _state.asStateFlow()

    fun update(transform: (TrackingUiState) -> TrackingUiState) {
        _state.value = transform(_state.value)
    }

    fun reset() {
        _state.value = TrackingUiState()
    }
}