package com.example.peak_poe_pt2.network

import com.example.peak_poe_pt2.ProfileStats

// Response from GET /api/users/me/stats
data class StatsResponse(
    val stats: ProfileStats
)