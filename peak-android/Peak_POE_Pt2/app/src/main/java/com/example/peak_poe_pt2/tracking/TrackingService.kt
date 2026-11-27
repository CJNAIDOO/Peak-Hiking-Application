package com.example.peak_poe_pt2

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.example.peak_poe_pt2.network.TokenManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TrackingService : Service() {

    companion object {
        private const val TAG = "TrackingService"
        private const val CHANNEL_ID = "tracking_channel"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.example.peak_poe_pt2.action.START_TRACKING"
        const val ACTION_PAUSE = "com.example.peak_poe_pt2.action.PAUSE_TRACKING"
        const val ACTION_RESUME = "com.example.peak_poe_pt2.action.RESUME_TRACKING"
        const val ACTION_STOP = "com.example.peak_poe_pt2.action.STOP_TRACKING"

        fun startIntent(context: Context): Intent =
            Intent(context, TrackingService::class.java).apply { action = ACTION_START }

        fun pauseIntent(context: Context): Intent =
            Intent(context, TrackingService::class.java).apply { action = ACTION_PAUSE }

        fun resumeIntent(context: Context): Intent =
            Intent(context, TrackingService::class.java).apply { action = ACTION_RESUME }

        fun stopIntent(context: Context): Intent =
            Intent(context, TrackingService::class.java).apply { action = ACTION_STOP }
    }

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var database: PeakDatabase

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    private var currentTripId: Long? = null
    private var isPaused: Boolean = false
    private var lastLocation: Location? = null
    private var totalDistanceMeters: Double = 0.0
    private var totalElevationGainMeters: Double = 0.0

    // Part 3: moving time excludes paused periods so average pace (and profile stats) are accurate.
    // movingTimeMs holds completed segments; segmentStartMs marks the start of the current one.
    private var movingTimeMs: Long = 0L
    private var segmentStartMs: Long? = null

    // Owner of the trip being recorded, read from TokenManager when tracking starts.
    private var currentUserId: String? = null

    // Part 3 real-time notifications: distance milestones (every km, or every mile in imperial)
    private var milestoneUnits: UnitSystem = UnitSystem.METRIC
    private var milestoneUnitMeters: Double = NotificationRules.METERS_PER_KM
    private var lastMilestone: Int = 0

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            for (location in result.locations) {
                handleNewLocation(location)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        database = PeakDatabase.getInstance(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTracking()
            ACTION_PAUSE -> pauseTracking()
            ACTION_RESUME -> resumeTracking()
            ACTION_STOP -> stopTracking()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        fusedLocationClient.removeLocationUpdates(locationCallback)
        serviceJob.cancel()
    }

    private fun startTracking() {
        if (currentTripId != null) {
            Log.w(TAG, "startTracking() ignored — trip $currentTripId already active in memory")
            return
        }

        // startForeground must run first: a service launched with startForegroundService()
        // that stops without calling it is killed by the system, crashing the app.
        startForeground(NOTIFICATION_ID, buildNotification(paused = false))

        // Every trip must belong to a user. Without one there's nothing to attach it to,
        // so stop cleanly rather than create an ownerless trip.
        val userId = TokenManager(this).getUserId()
        if (userId.isNullOrBlank()) {
            Log.w(TAG, "startTracking() refused — no logged-in user id")
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        currentUserId = userId
        isPaused = false

        milestoneUnits = SettingsManager(this).getUnitSystem()
        milestoneUnitMeters = NotificationRules.milestoneUnitMeters(milestoneUnits)

        serviceScope.launch {
            // Only this user's unfinished trip may be resumed, never another account's.
            val existingTrip = database.trackDao().getTripByStatus(TripStatus.IN_PROGRESS, userId)

            if (existingTrip != null) {
                currentTripId = existingTrip.id
                totalDistanceMeters = existingTrip.distanceMeters
                totalElevationGainMeters = existingTrip.elevationGainMeters
                lastLocation = database.trackDao().getLatestTrackPoint(existingTrip.id)?.toLocation()

                // Time while the process was dead isn't counted: resume from the last saved value.
                movingTimeMs = existingTrip.movingTimeMs
                segmentStartMs = System.currentTimeMillis()

                // Don't re-announce milestones already passed before the process was killed
                lastMilestone = NotificationRules.milestonesCompleted(totalDistanceMeters, milestoneUnitMeters)

                Log.d(
                    TAG,
                    "Recovered in-progress trip ${existingTrip.id} for user $userId — " +
                            "distance so far: $totalDistanceMeters m, moving time: $movingTimeMs ms"
                )

                TrackingStateHolder.update {
                    it.copy(
                        isTracking = true,
                        isPaused = false,
                        tripId = existingTrip.id,
                        startTime = existingTrip.startTime,
                        distanceMeters = totalDistanceMeters,
                        elevationGainMeters = totalElevationGainMeters,
                        movingTimeMs = movingTimeMs,
                        segmentStartTime = segmentStartMs
                    )
                }
            } else {
                lastLocation = null
                totalDistanceMeters = 0.0
                totalElevationGainMeters = 0.0
                movingTimeMs = 0L
                lastMilestone = 0

                val trip = TripEntity(
                    userId = userId,
                    startTime = System.currentTimeMillis(),
                    status = TripStatus.IN_PROGRESS
                )
                segmentStartMs = trip.startTime
                currentTripId = database.trackDao().insertTrip(trip)
                Log.d(TAG, "Started new trip, id=$currentTripId, remoteId=${trip.remoteId}, user=$userId")

                TrackingStateHolder.update {
                    it.copy(
                        isTracking = true,
                        isPaused = false,
                        tripId = currentTripId,
                        startTime = trip.startTime,
                        distanceMeters = 0.0,
                        elevationGainMeters = 0.0,
                        movingTimeMs = 0L,
                        segmentStartTime = segmentStartMs
                    )
                }
            }

            requestLocationUpdates()
        }
    }

    private fun pauseTracking() {
        if (currentTripId == null || isPaused) return

        fusedLocationClient.removeLocationUpdates(locationCallback)
        isPaused = true

        // Bank the segment that just ended; nothing is counted while paused.
        closeMovingSegment()
        persistProgress()

        updateNotification(paused = true)

        TrackingStateHolder.update {
            it.copy(isPaused = true, movingTimeMs = movingTimeMs, segmentStartTime = null)
        }
        Log.d(TAG, "Paused trip $currentTripId — moving time so far: $movingTimeMs ms")
    }

    private fun resumeTracking() {
        if (currentTripId == null || !isPaused) return

        lastLocation = null
        isPaused = false
        segmentStartMs = System.currentTimeMillis()

        updateNotification(paused = false)
        requestLocationUpdates()

        TrackingStateHolder.update {
            it.copy(isPaused = false, movingTimeMs = movingTimeMs, segmentStartTime = segmentStartMs)
        }
        Log.d(TAG, "Resumed trip $currentTripId")
    }

    private fun stopTracking() {
        fusedLocationClient.removeLocationUpdates(locationCallback)

        TrackingStateHolder.reset()

        // Close the final segment (no-op if the user stopped while paused).
        closeMovingSegment()
        val finalMovingTimeMs = movingTimeMs

        val tripId = currentTripId
        if (tripId != null) {
            serviceScope.launch {
                withContext(NonCancellable) {
                    val trip = database.trackDao().getTrip(tripId)
                    if (trip != null) {
                        database.trackDao().updateTrip(
                            trip.copy(
                                endTime = System.currentTimeMillis(),
                                distanceMeters = totalDistanceMeters,
                                elevationGainMeters = totalElevationGainMeters,
                                movingTimeMs = finalMovingTimeMs,
                                status = TripStatus.COMPLETED,
                                // Stays PENDING until the sync worker (Phase 3) uploads it.
                                syncStatus = SyncStatus.PENDING
                            )
                        )
                        Log.d(
                            TAG,
                            "Finished trip $tripId (user=${trip.userId}) — distance=${totalDistanceMeters}m, " +
                                    "gain=${totalElevationGainMeters}m, movingTime=${finalMovingTimeMs}ms, sync=PENDING"
                        )

                        // Queue the upload. If the phone is offline, WorkManager holds it
                        // until a connection is back, even if the app is closed by then.
                        SyncScheduler.enqueue(applicationContext)

                        // "How was your hike?" a minute later, unless a recap is written first
                        RecapReminderWorker.schedule(applicationContext, tripId)
                    }
                    currentTripId = null
                    currentUserId = null
                    isPaused = false
                    movingTimeMs = 0L
                    segmentStartMs = null
                }
            }
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun handleNewLocation(location: Location) {
        val tripId = currentTripId ?: return
        if (isPaused) return

        val previous = lastLocation
        if (previous != null) {
            val segmentDistance = previous.distanceTo(location)
            totalDistanceMeters += segmentDistance

            val altitudeDelta = location.altitude - previous.altitude
            if (altitudeDelta > 0) {
                totalElevationGainMeters += altitudeDelta
            }
        }
        lastLocation = location

        // Part 3: real-time milestone notification as each km (or mile) is completed
        val completed = NotificationRules.milestonesCompleted(totalDistanceMeters, milestoneUnitMeters)
        if (completed > lastMilestone) {
            lastMilestone = completed
            PeakNotifier.showMilestone(this, completed, milestoneUnits, currentMovingTimeMs())
        }

        Log.d(
            TAG,
            "Point recorded: lat=${location.latitude}, lng=${location.longitude}, " +
                    "totalDistance=${"%.1f".format(totalDistanceMeters)}m, totalGain=${"%.1f".format(totalElevationGainMeters)}m"
        )

        serviceScope.launch {
            database.trackDao().insertTrackPoint(
                TrackPointEntity(
                    tripId = tripId,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    altitude = location.altitude,
                    timestamp = location.time
                )
            )

            val trip = database.trackDao().getTrip(tripId)
            if (trip != null) {
                database.trackDao().updateTrip(
                    trip.copy(
                        distanceMeters = totalDistanceMeters,
                        elevationGainMeters = totalElevationGainMeters,
                        // Saved on every fix so a recovered trip resumes with the right moving time.
                        movingTimeMs = currentMovingTimeMs()
                    )
                )
            }

            TrackingStateHolder.update {
                it.copy(
                    distanceMeters = totalDistanceMeters,
                    elevationGainMeters = totalElevationGainMeters
                )
            }
        }
    }

    /** Moving time including the segment in progress. */
    private fun currentMovingTimeMs(): Long =
        movingTimeMs + (segmentStartMs?.let { (System.currentTimeMillis() - it).coerceAtLeast(0L) } ?: 0L)

    /** Adds the current segment to the banked total and ends it. Safe to call when already closed. */
    private fun closeMovingSegment() {
        val start = segmentStartMs ?: return
        movingTimeMs += (System.currentTimeMillis() - start).coerceAtLeast(0L)
        segmentStartMs = null
    }

    /** Writes the banked moving time to Room, e.g. on pause, so a killed process doesn't lose it. */
    private fun persistProgress() {
        val tripId = currentTripId ?: return
        val banked = movingTimeMs
        serviceScope.launch {
            database.trackDao().getTrip(tripId)?.let { trip ->
                database.trackDao().updateTrip(trip.copy(movingTimeMs = banked))
            }
        }
    }

    // Code Attribution
    // This method was taken from the official Android Developer documentation
    // Link: https://developer.android.com/training/location/request-updates
    // Google / Android Open Source Project
    @Suppress("MissingPermission")
    private fun requestLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback) // defensive: clear any stale registration first

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L)
            .setMinUpdateIntervalMillis(3_000L)
            .build()

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )
    }


    // Code Attribution
    // This LocationRequest.Builder implementation was adapted from Stack Overflow
    // https://stackoverflow.com/questions/70874702/android-locationrequest-is-private
    // Anatol Bivol
    // https://stackoverflow.com/users/2470346/anatol-bivol
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                localized().getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = localized().getString(R.string.notif_channel_desc)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(paused: Boolean) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(paused))
    }

    private fun buildNotification(paused: Boolean): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, openAppIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(localized().getString(if (paused) R.string.notif_paused_title else R.string.notif_tracking_title))
            .setContentText(localized().getString(if (paused) R.string.notif_paused_text else R.string.notif_tracking_text))
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    /** Resources in the language chosen in Settings (a Service ignores it on Android 12 and below). */
    private fun localized() = LocaleHelper.localizedContext(this)

    private fun TrackPointEntity.toLocation(): Location =
        Location("recovered").apply {
            latitude = this@toLocation.latitude
            longitude = this@toLocation.longitude
            altitude = this@toLocation.altitude
            time = this@toLocation.timestamp
        }
}