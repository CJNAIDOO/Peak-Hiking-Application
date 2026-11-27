package com.example.peak_poe_pt2.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/**
 * Hikes endpoints (Part 3). The JWT is attached automatically by RetrofitClient's
 * authInterceptor, and the API scopes every call to the user inside that token.
 */
interface HikesApiService {

    // Upload one finished hike. Safe to repeat: the server overwrites by remoteId.
    @POST("api/hikes")
    suspend fun createHike(@Body hike: HikeRequest): Response<CreateHikeResponse>

    // All of the logged-in user's hikes, newest first
    @GET("api/hikes")
    suspend fun getMyHikes(): Response<HikesListResponse>

    // Profile stats (Feature 4), calculated on the server from this user's synced hikes only
    @GET("api/users/me/stats")
    suspend fun getMyStats(): Response<StatsResponse>

    // Part 3: registers this phone's FCM token so the API can send it push notifications
    @POST("api/users/me/fcm-token")
    suspend fun registerPushToken(@Body body: PushTokenRequest): Response<Unit>
}

/** Body of POST /api/users/me/fcm-token. */
data class PushTokenRequest(val token: String)