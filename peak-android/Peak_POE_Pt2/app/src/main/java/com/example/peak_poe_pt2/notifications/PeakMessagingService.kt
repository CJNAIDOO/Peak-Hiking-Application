package com.example.peak_poe_pt2

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

// Code Attribution
// Receiving messages was adapted from the official Firebase documentation
// Link: https://firebase.google.com/docs/cloud-messaging/android/receive-messages
// Google / Firebase
/**
 * Part 3 real-time push notifications (Firebase Cloud Messaging).
 *
 * The PEAK API sends a DATA message ("type" = "hike_saved") when a hike reaches the cloud
 * database. Data messages always arrive here, in the foreground or background, so the app builds
 * the notification itself: in the user's language, in their units, and only if they allow it
 * in Settings.
 */
class PeakMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "PeakMessagingService"

        // Must match PUSH_TYPES in peak-api/utils/pushMessages.js
        const val TYPE_HIKE_SAVED = "hike_saved"
    }

    override fun onNewToken(token: String) {
        Log.i(TAG, "New FCM token issued")
        PushTokenRegistrar.onNewToken(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val type = message.data["type"]
        Log.i(TAG, "Push received (type=$type, id=${message.messageId})")

        when (type) {
            TYPE_HIKE_SAVED -> {
                val meters = message.data["distanceMeters"]?.toDoubleOrNull() ?: 0.0
                PeakNotifier.showHikeSaved(applicationContext, meters)
            }
            else -> {
                // A plain notification message (e.g. Firebase console) received while PEAK is open.
                // In the background Android shows those itself using the manifest's default channel.
                message.notification?.let {
                    PeakNotifier.showPushMessage(applicationContext, it.title, it.body)
                }
            }
        }
    }
}
