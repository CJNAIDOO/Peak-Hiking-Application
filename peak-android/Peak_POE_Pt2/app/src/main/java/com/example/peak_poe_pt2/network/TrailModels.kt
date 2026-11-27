package com.example.peak_poe_pt2.network

data class Trail(
    val trailId: String,
    val name: String,
    val region: String,
    val difficulty: String,
    val distanceKm: Double,
    val elevationGainM: Double,
    val latitude: Double,
    val longitude: Double,
    val popularity: Int,
    val isBookmarked: Boolean,
    val distanceFromUserKm: Double? = null
)

data class TrailsResponse(
    val trails: List<Trail>
)

data class BookmarkToggleResponse(
    val bookmarked: Boolean
)