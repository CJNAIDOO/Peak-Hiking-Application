package com.example.peak_poe_pt2

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.peak_poe_pt2.network.RetrofitClient
import com.example.peak_poe_pt2.network.TokenManager
import com.example.peak_poe_pt2.network.toHikeRequest
import java.io.IOException

// Code Attribution
// This CoroutineWorker implementation was adapted from the official Android Developer documentation
// Link: https://developer.android.com/develop/background-work/background-tasks/persistent/threading/coroutineworker
// Google / Android Open Source Project
/**
 * Uploads the logged-in user's finished-but-unsynced hikes to POST /api/hikes.
 *
 * Offline-first flow (Part 3):
 *  1. A hike finishes -> saved in Room as COMPLETED + PENDING (works with no signal).
 *  2. SyncScheduler queues this worker with a "network connected" constraint, so Android
 *     only runs it once the phone is online, even if the app has been closed.
 *  3. Each successful upload marks the trip SYNCED. Uploads are idempotent on the server
 *     (keyed by remoteId), so retrying after a dropped connection never creates duplicates.
 */
class HikeSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        private const val TAG = "HikeSyncWorker"

        // After this many failed attempts for unexpected errors, stop retrying until the next trigger
        private const val MAX_ATTEMPTS = 5

        // A hike uploaded more than this long after it finished was waiting for a connection
        private const val OFFLINE_THRESHOLD_MS = 60_000L
    }

    override suspend fun doWork(): Result {
        val tokenManager = TokenManager(applicationContext)
        val userId = tokenManager.getUserId()

        // Signed out: nothing can be uploaded. The next login/app launch queues a new sync.
        if (userId.isNullOrBlank() || tokenManager.getToken() == null) {
            Log.d(TAG, "No logged-in user — skipping sync")
            return Result.success()
        }

        val dao = PeakDatabase.getInstance(applicationContext).trackDao()
        val pending = dao.getPendingTrips(userId)
        Log.d(TAG, "Sync started (attempt ${runAttemptCount + 1}) — ${pending.size} pending trip(s) for user $userId")

        if (pending.isEmpty()) return Result.success()

        var syncedCount = 0
        var retryNeeded = false
        // Hikes that had to wait for a connection, i.e. were recorded offline (Part 3 notification)
        var waitedCount = 0

        for (trip in pending) {
            val body = trip.toHikeRequest()
            if (body == null) {
                Log.w(TAG, "Trip ${trip.id} has no endTime — skipped")
                continue
            }

            try {
                val response = RetrofitClient.hikesApi.createHike(body)
                when {
                    response.isSuccessful -> {
                        dao.markSynced(trip.id)
                        syncedCount++
                        val finishedAt = trip.endTime ?: 0L
                        if (System.currentTimeMillis() - finishedAt > OFFLINE_THRESHOLD_MS) waitedCount++
                        Log.d(TAG, "Trip ${trip.id} synced (HTTP ${response.code()}, created=${response.body()?.created})")
                    }

                    response.code() == 401 -> {
                        // Token expired/invalid: retrying won't help until the user logs in again,
                        // which re-queues the sync. Trips stay PENDING, so nothing is lost.
                        Log.w(TAG, "HTTP 401 — token rejected, stopping sync until next login")
                        return Result.failure()
                    }

                    response.code() in 400..499 -> {
                        // The API rejected this trip's data. Retrying the same data won't fix it,
                        // so skip it (it stays PENDING) and carry on with the others.
                        Log.e(TAG, "Trip ${trip.id} rejected (HTTP ${response.code()}): ${response.errorBody()?.string()}")
                    }

                    else -> {
                        // 5xx: server problem, worth trying again later
                        Log.w(TAG, "Trip ${trip.id} failed with HTTP ${response.code()} — will retry")
                        retryNeeded = true
                    }
                }
            } catch (e: IOException) {
                // Connection dropped mid-sync (e.g. signal lost on the trail). Stop here;
                // WorkManager retries with backoff once the network is back.
                Log.w(TAG, "Network error while syncing trip ${trip.id} — will retry", e)
                retryNeeded = true
                break
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error while syncing trip ${trip.id}", e)
                retryNeeded = true
                break
            }
        }

        Log.d(TAG, "Sync finished — $syncedCount of ${pending.size} uploaded, retry=$retryNeeded")

        // Real-time notification: the API pushes "hike saved" through FCM for every new hike
        // (PeakMessagingService). Only if this phone isn't registered for push yet do we fall back
        // to a local notification for hikes that had to wait for a connection.
        if (!PushTokenRegistrar.isRegistered(applicationContext)) {
            PeakNotifier.showSyncComplete(applicationContext, waitedCount)
        }

        return when {
            !retryNeeded -> Result.success()
            runAttemptCount + 1 >= MAX_ATTEMPTS -> {
                Log.w(TAG, "Giving up after $MAX_ATTEMPTS attempts; trips stay PENDING for the next trigger")
                Result.failure()
            }
            else -> Result.retry()
        }
    }
}