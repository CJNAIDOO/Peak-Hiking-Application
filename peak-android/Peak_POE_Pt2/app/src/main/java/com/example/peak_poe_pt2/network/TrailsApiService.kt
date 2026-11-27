package com.example.peak_poe_pt2.network

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface TrailsApiService {

    @GET("api/trails")
    suspend fun getTrails(
        @Query("difficulty") difficulty: String? = null,
        @Query("sortBy") sortBy: String? = null,
        @Query("search") search: String? = null,
        @Query("lat") lat: Double? = null,
        @Query("lng") lng: Double? = null
    ): Response<TrailsResponse>

    @GET("api/trails/bookmarks")
    suspend fun getMyBookmarks(): Response<TrailsResponse>

    @POST("api/trails/{trailId}/bookmark")
    suspend fun toggleBookmark(@Path("trailId") trailId: String): Response<BookmarkToggleResponse>
}