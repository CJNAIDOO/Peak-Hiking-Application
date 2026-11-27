package com.example.peak_poe_pt2.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApiService {

    @POST("api/auth/google")
    suspend fun authenticateWithGoogle(@Body request: GoogleAuthRequest): Response<AuthResponse>

    @POST("api/auth/register")
    suspend fun registerWithEmail(@Body request: EmailRegisterRequest): Response<AuthResponse>

    @POST("api/auth/login")
    suspend fun loginWithEmail(@Body request: EmailLoginRequest): Response<AuthResponse>
}