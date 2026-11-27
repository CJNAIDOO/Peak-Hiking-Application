package com.example.peak_poe_pt2

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.peak_poe_pt2.network.TokenManager
import java.util.concurrent.TimeUnit

// Code Attribution
// Delayed one-time work was adapted from the official Android Developer documentation
// Link: https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work
// Google / Android Open Source Project
/**
 * Shown a short while after a hike ends: "How was your hike?". Skipped if the user has
 * already written a recap, signed out, or switched recap reminders off. Runs even if the
 * app has been closed, because WorkManager schedules it with the system.
 */
class RecapReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        private const val TAG = "RecapReminderWorker"
        private const val KEY_TRIP_ID = "trip_id"

        // Short so it can be shown in the demo video. In a real release this would be ~30 minutes.
        const val DELAY_MINUTES = 1L

        fun schedule(context: Context, tripId: Long) {
            val request = OneTimeWorkRequestBuilder<RecapReminderWorker>()
                .setInitialDelay(DELAY_MINUTES, TimeUnit.MINUTES)
                .setInputData(workDataOf(KEY_TRIP_ID to tripId))
                .addTag("recap_reminder")
                .build()

            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork("recap_reminder_$tripId", ExistingWorkPolicy.REPLACE, request)
            Log.d(TAG, "Recap reminder for trip $tripId scheduled in $DELAY_MINUTES min")
        }
    }

    override suspend fun doWork(): Result {
        val tripId = inputData.getLong(KEY_TRIP_ID, -1L)
        val userId = TokenManager(applicationContext).getUserId()
        if (tripId <= 0 || userId.isNullOrBlank()) return Result.success()

        val database = PeakDatabase.getInstance(applicationContext)
        val trip = database.trackDao().getTrip(tripId)

        // Only remind the hike's owner about a finished hike
        if (trip == null || trip.userId != userId || trip.status != TripStatus.COMPLETED) {
            Log.d(TAG, "Trip $tripId not eligible for a reminder — skipped")
            return Result.success()
        }

        if (database.hikeRecapDao().getRecap(tripId) != null) {
            Log.d(TAG, "Trip $tripId already has a recap — no reminder needed")
            return Result.success()
        }

        val units = SettingsManager(applicationContext).getUnitSystem()
        val distanceText = UnitFormatter.formatDistance(trip.distanceMeters / 1000.0, units)
        PeakNotifier.showRecapReminder(applicationContext, tripId, distanceText)
        return Result.success()
    }
}