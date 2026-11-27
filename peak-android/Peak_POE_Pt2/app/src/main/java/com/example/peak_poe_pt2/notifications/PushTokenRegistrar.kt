package com.example.peak_poe_pt2

import android.content.Context
import android.util.Log
import com.example.peak_poe_pt2.network.PushTokenRequest
import com.example.peak_poe_pt2.network.RetrofitClient
import com.example.peak_poe_pt2.network.TokenManager
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.IOException

// Code Attribution
// Retrieving and refreshing the registration token was adapted from the official Firebase documentation
// Link: https://firebase.google.com/docs/cloud-messaging/android/client#retrieve-the-current-registration-token
// Link: https://firebase.google.com/docs/cloud-messaging/manage-tokens
// Google / Firebase
/**
 * Part 3 push notifications: tells the PEAK API which phone belongs to the logged-in user, so the
 * API can send it Firebase Cloud Messaging pushes (POST /api/users/me/fcm-token).
 *
 * Runs after every login, on every app launch while logged in, and whenever FCM issues a new
 * token. If the phone is offline the call simply fails and is repeated on the next launch.
 */
object PushTokenRegistrar {

    private const val TAG = "PushTokenRegistrar"
    private const val PREFS = "peak_push"
    private const val KEY_REGISTERED_TOKEN = "registered_token"

    // App-wide scope: registration must finish even if the screen that started it closes
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Gets this phone's current FCM token and registers it with the API. */
    fun syncToken(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            try {
                val token = FirebaseMessaging.getInstance().token.await()
                // Handy for sending a test message from the Firebase console (Messaging > test on device)
                Log.d(TAG, "FCM token: $token")
                register(appContext, token)
            } catch (e: Exception) {
                Log.w(TAG, "Could not get an FCM token (Google Play services missing or offline)", e)
            }
        }
    }

    /** Called by PeakMessagingService when FCM rotates the token. */
    fun onNewToken(context: Context, token: String) {
        val appContext = context.applicationContext
        scope.launch { register(appContext, token) }
    }

    /** True once the API has accepted this phone's token, i.e. it will receive push notifications. */
    fun isRegistered(context: Context): Boolean =
        prefs(context).getString(KEY_REGISTERED_TOKEN, null) != null

    /**
     * On sign-out: forget that this phone is registered, so the next login registers it again
     * for the new account.
     *
     * The FCM token itself is NOT deleted. Deleting it runs in the background, so if the user
     * signed straight back in, the login could register the old token just before it was
     * deleted, leaving the phone registered with a dead token and no notifications.
     */
    fun unregister(context: Context) {
        prefs(context.applicationContext).edit().remove(KEY_REGISTERED_TOKEN).apply()
        Log.i(TAG, "Push registration cleared on sign-out")
    }

    private suspend fun register(context: Context, token: String) {
        if (!TokenManager(context).isLoggedIn()) {
            Log.d(TAG, "Not logged in, token will be registered after login")
            return
        }
        try {
            val response = RetrofitClient.hikesApi.registerPushToken(PushTokenRequest(token))
            if (response.isSuccessful) {
                prefs(context).edit().putString(KEY_REGISTERED_TOKEN, token).apply()
                Log.i(TAG, "Phone registered for push notifications")
            } else {
                Log.w(TAG, "API refused the push token (HTTP ${response.code()})")
            }
        } catch (e: IOException) {
            Log.w(TAG, "Offline, push token will be registered on the next launch")
        }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
