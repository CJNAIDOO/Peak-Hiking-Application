package com.example.peak_poe_pt2

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

// Code Attribution
// Channels and notifications were adapted from the official Android Developer documentation
// Link: https://developer.android.com/develop/ui/views/notifications/build-notification
// Link: https://developer.android.com/develop/ui/views/notifications/channels
// Google / Android Open Source Project
/**
 * Real-time notifications. Milestones and recap reminders are generated on the phone, so they
 * work with no signal on a trail. Sync updates are PUSH notifications: the PEAK API sends them
 * through Firebase Cloud Messaging the moment a hike is saved in the cloud (PeakMessagingService).
 *
 *  MILESTONES       : each kilometre (or mile) completed while a hike is recording
 *  RECAP_REMINDERS  : a nudge to add a photo and notes after a hike (RecapReminderWorker)
 *  SYNC_UPDATES     : FCM push "hike saved to the cloud" from the API; falls back to a local
 *                     "hikes synced" notification if this phone isn't registered for push yet
 */
object PeakNotifier {

    private const val TAG = "PeakNotifier"

    const val CHANNEL_MILESTONES = "hike_milestones"
    const val CHANNEL_RECAPS = "hike_recaps"
    const val CHANNEL_SYNC = "hike_sync_updates"

    /** Extra on the launch intent: open the recap screen for this trip id. */
    const val EXTRA_OPEN_RECAP_TRIP_ID = "open_recap_trip_id"

    // Milestones and sync replace their previous notification; each hike gets its own recap reminder.
    private const val ID_MILESTONE = 2001
    private const val ID_SYNC = 2002
    private const val ID_PUSH_MESSAGE = 2003
    private const val ID_RECAP_BASE = 3000

    /**
     * Creates (or renames, after a language change) the three channels. Called on every launch
     * from PeakApplication; creating a channel that already exists only updates its name.
     */
    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val res = LocaleHelper.localizedContext(context)
        val manager = context.getSystemService(NotificationManager::class.java)

        manager.createNotificationChannels(
            listOf(
                NotificationChannel(
                    CHANNEL_MILESTONES,
                    res.getString(R.string.channel_milestones_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = res.getString(R.string.channel_milestones_desc) },

                NotificationChannel(
                    CHANNEL_RECAPS,
                    res.getString(R.string.channel_recaps_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = res.getString(R.string.channel_recaps_desc) },

                NotificationChannel(
                    CHANNEL_SYNC,
                    res.getString(R.string.channel_sync_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = res.getString(R.string.channel_sync_desc) }
            )
        )
        // The first version created the sync channel as low importance (no pop-up).
        // A channel's importance can't be changed once created, so the old one is removed.
        manager.deleteNotificationChannel("hike_sync")
        Log.d(TAG, "Notification channels ready")
    }

    /** "3 km done!" while recording. Tapping it opens the app on the live hike. */
    fun showMilestone(context: Context, completed: Int, system: UnitSystem, movingTimeMs: Long) {
        if (!canNotify(context, NotificationCategory.MILESTONES)) return
        val res = LocaleHelper.localizedContext(context)

        val title = res.getString(
            if (system == UnitSystem.IMPERIAL) R.string.notif_milestone_title_mi else R.string.notif_milestone_title_km,
            completed
        )
        val text = res.getString(R.string.notif_milestone_text, UnitFormatter.formatDuration(movingTimeMs))

        post(context, ID_MILESTONE, CHANNEL_MILESTONES, title, text, openRecapTripId = null)
        Log.i(TAG, "Milestone notification: $completed ${system.name}")
    }

    /** "How was your hike?" Tapping it opens that hike's recap screen. */
    fun showRecapReminder(context: Context, tripId: Long, distanceText: String) {
        if (!canNotify(context, NotificationCategory.RECAP_REMINDERS)) return
        val res = LocaleHelper.localizedContext(context)

        post(
            context,
            id = ID_RECAP_BASE + (tripId % 1000).toInt(),
            channel = CHANNEL_RECAPS,
            title = res.getString(R.string.notif_recap_title),
            text = res.getString(R.string.notif_recap_text, distanceText),
            openRecapTripId = tripId
        )
        Log.i(TAG, "Recap reminder shown for trip $tripId")
    }

    /** "2 hikes synced" after hikes recorded offline reach the user's account. */
    fun showSyncComplete(context: Context, count: Int) {
        if (count <= 0 || !canNotify(context, NotificationCategory.SYNC_UPDATES)) return
        val res = LocaleHelper.localizedContext(context)

        post(
            context,
            id = ID_SYNC,
            channel = CHANNEL_SYNC,
            title = res.resources.getQuantityString(R.plurals.notif_sync_title, count, count),
            text = res.getString(R.string.notif_sync_text),
            openRecapTripId = null
        )
        Log.i(TAG, "Sync notification: $count hike(s)")
    }

    /**
     * FCM push from the API: a hike is now stored in the user's cloud account. The text is built
     * here rather than on the server, so it follows the app's language and unit settings.
     */
    fun showHikeSaved(context: Context, distanceMeters: Double) {
        if (!canNotify(context, NotificationCategory.SYNC_UPDATES)) return
        val res = LocaleHelper.localizedContext(context)
        val distance = UnitFormatter.formatDistance(distanceMeters / 1000.0, SettingsManager(context).getUnitSystem())

        post(
            context,
            id = ID_SYNC,
            channel = CHANNEL_SYNC,
            title = res.getString(R.string.notif_push_hike_saved_title),
            text = res.getString(R.string.notif_push_hike_saved_text, distance),
            openRecapTripId = null
        )
        Log.i(TAG, "Push notification shown: hike saved ($distance)")
    }

    /** Any other push with a title and text, e.g. a test message sent from the Firebase console while PEAK is open. */
    fun showPushMessage(context: Context, title: String?, body: String?) {
        if (body.isNullOrBlank() || !canNotify(context, NotificationCategory.SYNC_UPDATES)) return
        val res = LocaleHelper.localizedContext(context)
        post(
            context,
            id = ID_PUSH_MESSAGE,
            channel = CHANNEL_SYNC,
            title = title ?: res.getString(R.string.app_name),
            text = body,
            openRecapTripId = null
        )
        Log.i(TAG, "Push notification shown: $title")
    }

    /** User's switches in Settings, the Android 13+ permission, and the phone's own block for the app. */
    private fun canNotify(context: Context, category: NotificationCategory): Boolean {
        val settings = SettingsManager(context)
        val allowedByUser = NotificationRules.shouldShow(
            category,
            settings.areNotificationsEnabled(),
            settings.areMilestoneNotificationsEnabled(),
            settings.areRecapRemindersEnabled(),
            settings.areSyncNotificationsEnabled()
        )
        if (!allowedByUser) {
            Log.d(TAG, "$category hidden by the user's notification settings")
            return false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "$category skipped: notification permission not granted")
            return false
        }

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            Log.w(TAG, "$category skipped: notifications blocked for PEAK in the phone's settings")
            return false
        }
        return true
    }

    // Permission is checked in canNotify(), which every caller runs first.
    @SuppressLint("MissingPermission")
    private fun post(
        context: Context,
        id: Int,
        channel: String,
        title: String,
        text: String,
        openRecapTripId: Long?
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openRecapTripId != null) putExtra(EXTRA_OPEN_RECAP_TRIP_ID, openRecapTripId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.peak_orange))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(
                if (channel == CHANNEL_MILESTONES) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .build()

        NotificationManagerCompat.from(context).notify(id, notification)
    }
}

/**
 * Hands a notification tap over to the screen that can act on it. MainActivity captures the
 * trip id from the launch intent; HomeFragment consumes it once the user is past login/lock.
 */
object DeepLinks {

    @Volatile
    private var pendingRecapTripId: Long? = null

    fun captureFrom(intent: Intent?) {
        val tripId = intent?.getLongExtra(PeakNotifier.EXTRA_OPEN_RECAP_TRIP_ID, -1L) ?: -1L
        if (tripId > 0) {
            pendingRecapTripId = tripId
            // Removed so a later recreate (e.g. a theme change) doesn't reopen the recap
            intent?.removeExtra(PeakNotifier.EXTRA_OPEN_RECAP_TRIP_ID)
        }
    }

    fun consumeRecapTripId(): Long? = pendingRecapTripId.also { pendingRecapTripId = null }
}