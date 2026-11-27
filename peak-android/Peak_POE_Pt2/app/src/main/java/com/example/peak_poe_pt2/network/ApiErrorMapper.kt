package com.example.peak_poe_pt2.network

import android.util.Log
import androidx.annotation.StringRes
import com.example.peak_poe_pt2.R
import com.example.peak_poe_pt2.UiText
import com.google.gson.Gson

/**
 * Turns an API error into a message in the user's language (Part 3, multi-language).
 *
 * The API returns { "error": "<English text>", "code": "<STABLE_CODE>" }. The English text is
 * for developers (logs, curl); the app shows its own translated string for the code, so
 * login and registration errors appear in English, isiZulu or isiXhosa.
 */
object ApiErrorMapper {

    private const val TAG = "ApiErrorMapper"
    private val gson = Gson()

    /** Reads the "code" field from an error body, or null if there isn't one. */
    fun codeFrom(errorBody: String?): String? {
        if (errorBody.isNullOrBlank()) return null
        return try {
            gson.fromJson(errorBody, ApiErrorResponse::class.java)?.code?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            Log.w(TAG, "Unparseable error body")
            null
        }
    }

    /** The string resource for an API error code, falling back to the HTTP status. */
    @StringRes
    fun messageFor(code: String?, httpStatus: Int): Int = when (code) {
        "INVALID_CREDENTIALS" -> R.string.error_invalid_credentials
        "USER_EXISTS" -> R.string.error_user_exists
        "PASSWORD_WEAK" -> R.string.error_password_weak
        "INVALID_EMAIL" -> R.string.error_invalid_email
        "MISSING_FIELDS", "INVALID_FIELD_TYPE" -> R.string.error_missing_fields
        "NO_TOKEN", "TOKEN_INVALID", "USER_NOT_FOUND" -> R.string.error_session_expired
        "GOOGLE_TOKEN_INVALID", "GOOGLE_NO_EMAIL" -> R.string.error_google_token
        "TRAIL_NOT_FOUND" -> R.string.error_trail_not_found
        "RATE_LIMITED" -> R.string.error_rate_limited
        "SERVER_ERROR" -> R.string.error_server
        else -> when (httpStatus) {
            401 -> R.string.error_session_expired
            429 -> R.string.error_rate_limited
            in 500..599 -> R.string.error_server
            else -> R.string.error_generic
        }
    }

    fun fromResponse(errorBody: String?, httpStatus: Int): UiText {
        val code = codeFrom(errorBody)
        Log.d(TAG, "API error HTTP $httpStatus, code=$code")
        return UiText(messageFor(code, httpStatus))
    }
}
