package com.example.peak_poe_pt2

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

// Code Attribution
// This unique-work and constraints pattern was adapted from the official Android Developer documentation
// Link: https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work
// Google / Android Open Source Project
/**
 * Single entry point for queuing a hike sync. Called when a hike stops and when the app opens.
 */
object SyncScheduler {

    private const val TAG = "SyncScheduler"
    const val WORK_NAME = "hike_sync"

    fun enqueue(context: Context) {
        val constraints = Constraints.Builder()
            // The key to offline mode: the work waits until the phone has a connection
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<HikeSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(WORK_NAME)
            .build()

        // APPEND_OR_REPLACE: if a sync is already running, this one runs straight after it,
        // so a hike finished mid-sync is still picked up. A failed previous sync is replaced.
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)

        Log.d(TAG, "Hike sync queued (runs when the network is available)")
    }
}