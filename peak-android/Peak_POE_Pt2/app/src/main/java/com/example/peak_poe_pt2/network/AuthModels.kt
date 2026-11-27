package com.example.peak_poe_pt2.network


// Request body for POST /api/auth/google
data class GoogleAuthRequest(
    val idToken: String,
    val displayName: String? = null
)

// Request body for POST /api/auth/register
data class EmailRegisterRequest(
    val email: String,
    val password: String,
    val displayName: String
)

// Shape of the user object nested in the API's response
data class ApiUser(
    val userId: String,
    val email: String,
    val displayName: String
)

// Full response shape from BOTH /api/auth/google and /api/auth/register
data class AuthResponse(
    val message: String,
    val token: String,
    val user: ApiUser
)

// Shape of peak API's generic error responses
data class ApiErrorResponse(
    val error: String? = null,
    // Stable error code added in Part 3 (e.g. "INVALID_CREDENTIALS"); see ApiErrorMapper
    val code: String? = null
)

// Request body for POST /api/auth/login
data class EmailLoginRequest(
    val email: String,
    val password: String
)