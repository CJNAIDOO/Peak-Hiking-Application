package com.example.peak_poe_pt2.network

import android.content.Context
import android.content.SharedPreferences

class TokenManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("peak_auth", Context.MODE_PRIVATE)

    // Saves the token AND the user's basic info together
    // so a cold app launch can restore a meaningful UI state without needing to call
    // the API again just to know who's logged in.
    fun saveSession(token: String, userId: String, email: String, displayName: String) {
        prefs.edit()
            .putString("jwt_token", token)
            .putString("user_id", userId)
            .putString("user_email", email)
            .putString("user_display_name", displayName)
            .apply()
    }

    fun getToken(): String? = prefs.getString("jwt_token", null)
    fun getUserId(): String? = prefs.getString("user_id", null)
    fun getUserEmail(): String? = prefs.getString("user_email", null)
    fun getUserDisplayName(): String? = prefs.getString("user_display_name", null)
    // Part 3: user_id is cleared too, so nothing (e.g. a new trip) can be saved under
    // the previous account after sign-out. It is written again by saveSession() on login.
    fun clearToken() {
        prefs.edit()
            .remove("jwt_token")
            .remove("user_id")
            .apply()
    }

    fun isLoggedIn(): Boolean = getToken() != null
}