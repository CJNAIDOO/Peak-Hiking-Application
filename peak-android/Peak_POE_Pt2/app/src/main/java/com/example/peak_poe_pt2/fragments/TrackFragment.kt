package com.example.peak_poe_pt2

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.peak_poe_pt2.databinding.FragmentTrackBinding
import com.example.peak_poe_pt2.network.TokenManager
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.Polyline
import com.google.android.gms.maps.model.PolylineOptions
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class TrackFragment : Fragment() {

    private var _binding: FragmentTrackBinding? = null
    private val binding get() = _binding!!

    private lateinit var database: PeakDatabase
    private lateinit var settingsManager: SettingsManager
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var googleMap: GoogleMap? = null
    private var currentPolyline: Polyline? = null
    private var currentLocationMarker: Marker? = null

    private val permissionManager: LocationPermissionManager by lazy {
        LocationPermissionManager(this) { allGranted ->
            if (allGranted) {
                binding.permissionStatus.visibility = View.GONE
                ContextCompat.startForegroundService(requireContext(), TrackingService.startIntent(requireContext()))
            } else {
                binding.permissionStatus.visibility = View.VISIBLE
                binding.permissionStatus.text = getString(R.string.track_permissions_required)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTrackBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        database = PeakDatabase.getInstance(requireContext())
        settingsManager = SettingsManager(requireContext())
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireContext())

        val mapFragment = childFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync { map ->
            googleMap = map
            applyMapStyleAndInitialCamera(map)
        }

        binding.buttonStart.setOnClickListener {
            if (permissionManager.hasForegroundLocationPermission() && permissionManager.hasNotificationPermission()) {
                ContextCompat.startForegroundService(requireContext(), TrackingService.startIntent(requireContext()))
            } else {
                permissionManager.startTrackingPermissionFlow()
            }
        }

        binding.buttonPauseResume.setOnClickListener {
            val state = TrackingStateHolder.state.value
            if (state.isPaused) {
                requireContext().startService(TrackingService.resumeIntent(requireContext()))
            } else {
                requireContext().startService(TrackingService.pauseIntent(requireContext()))
            }
        }

        binding.buttonStop.setOnClickListener {
            val state = TrackingStateHolder.state.value
            val tripId = state.tripId ?: return@setOnClickListener // Nothing active to summarize

            val units = settingsManager.getUnitSystem()
            val distanceText = UnitFormatter.formatDistance(state.distanceMeters / 1000.0, units)
            val elevationText = UnitFormatter.formatElevation(requireContext(), state.elevationGainMeters, units)
            // Part 3: moving time (paused periods excluded), so the summary pace matches profile stats.
            val elapsedSeconds = state.currentMovingTimeMs() / 1000
            val durationText = formatDuration(elapsedSeconds)
            val paceText = formatPace(elapsedSeconds, state.distanceMeters, units)

            requireContext().startService(TrackingService.stopIntent(requireContext()))

            TripSummaryDialogFragment.newInstance(distanceText, elevationText, durationText, paceText, tripId)
                .show(childFragmentManager, "trip_summary")
        }

        // Reconnect to an in-progress trip left orphaned by a killed process
        viewLifecycleOwner.lifecycleScope.launch {
            if (!TrackingStateHolder.state.value.isTracking && permissionManager.hasForegroundLocationPermission()) {
                // Only resume a trip owned by the logged-in user.
                val userId = TokenManager(requireContext()).getUserId()
                val orphanedTrip = userId?.let {
                    database.trackDao().getTripByStatus(TripStatus.IN_PROGRESS, it)
                }
                if (orphanedTrip != null) {
                    ContextCompat.startForegroundService(requireContext(), TrackingService.startIntent(requireContext()))
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                var observedTripId: Long? = null
                var pointsJob: Job? = null

                while (true) {
                    val state = TrackingStateHolder.state.value
                    val units = settingsManager.getUnitSystem()

                    binding.buttonStart.visibility = if (!state.isTracking) View.VISIBLE else View.GONE
                    binding.recordingPill.visibility = if (state.isTracking) View.VISIBLE else View.GONE
                    binding.recordingLabel.text = getString(if (state.isPaused) R.string.track_paused else R.string.track_recording)
                    binding.buttonPauseResume.setImageResource(
                        if (state.isPaused) R.drawable.ic_track_play else R.drawable.ic_track_pause
                    )

                    binding.statDistance.text = UnitFormatter.formatDistance(state.distanceMeters / 1000.0, units)
                    binding.statElevation.text = UnitFormatter.formatElevation(requireContext(), state.elevationGainMeters, units)
                    binding.statPace.text = if (state.isTracking && state.startTime != null && !state.isPaused) {
                        val elapsedSeconds = state.currentMovingTimeMs() / 1000
                        formatPace(elapsedSeconds, state.distanceMeters, units)
                    } else {
                        formatPace(0, 0.0, units)
                    }

                    if (state.tripId != observedTripId) {
                        observedTripId = state.tripId
                        pointsJob?.cancel()
                        clearPolyline()

                        val tripId = state.tripId
                        if (tripId != null) {
                            pointsJob = launch {
                                database.trackDao().observeTrackPointsForTrip(tripId).collect { points ->
                                    drawPolyline(points)
                                }
                            }
                        }
                    }

                    delay(1000)
                }
            }
        }
    }


    @SuppressLint("MissingPermission")
    private fun applyMapStyleAndInitialCamera(map: GoogleMap) {
        val isDarkModeActive = when (settingsManager.getThemeOption()) {
            ThemeOption.DARK -> true
            ThemeOption.LIGHT -> false
            ThemeOption.SYSTEM -> {
                val nightModeFlags = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                nightModeFlags == Configuration.UI_MODE_NIGHT_YES
            }
        }

        if (isDarkModeActive) {
            val success = map.setMapStyle(
                MapStyleOptions.loadRawResourceStyle(requireContext(), R.raw.map_style_dark)
            )
            if (!success) {
                android.util.Log.e("TrackFragment", "Dark map style failed to parse")
            }
        }

        val defaultCenter = LatLng(-25.9906183, 28.1125133) // Pretoria, adjust to your area
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultCenter, 14f))

        if (permissionManager.hasForegroundLocationPermission()) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    // Real location available — re-center tighter, replacing
                    // the fallback above.
                    map.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(
                            LatLng(location.latitude, location.longitude),
                            17f
                        )
                    )
                }
            }
        }
    }

    // Code Attribution
    // This method was adapted from the official Google Maps SDK for Android documentation
    // Link: https://developers.google.com/maps/documentation/android-sdk/shapes
    // Google
    private fun drawPolyline(points: List<TrackPointEntity>) {
        val map = googleMap ?: return
        if (points.isEmpty()) return

        val latLngs = points.map { LatLng(it.latitude, it.longitude) }

        val polyline = currentPolyline
        if (polyline == null) {
            currentPolyline = map.addPolyline(
                PolylineOptions()
                    .addAll(latLngs)
                    .width(10f)
                    .color(Color.parseColor("#F5842B"))
            )
        } else {
            polyline.points = latLngs
        }

        val latest = latLngs.last()
        currentLocationMarker?.remove()
        currentLocationMarker = map.addMarker(MarkerOptions().position(latest).title("Current position"))

        map.animateCamera(CameraUpdateFactory.newLatLngZoom(latest, 17f))
    }

    private fun clearPolyline() {
        currentPolyline?.remove()
        currentPolyline = null
        currentLocationMarker?.remove()
        currentLocationMarker = null
    }

    private fun formatPace(elapsedSeconds: Long, distanceMeters: Double, units: UnitSystem): String {
        val suffix = if (units == UnitSystem.IMPERIAL) "/mi" else "/km"
        val distanceInUnit = if (units == UnitSystem.IMPERIAL) distanceMeters / 1609.34 else distanceMeters / 1000.0
        if (distanceInUnit <= 0.0 || elapsedSeconds <= 0) return "--'--\"$suffix"

        val paceSecondsPerUnit = (elapsedSeconds / distanceInUnit).roundToInt()
        val minutes = paceSecondsPerUnit / 60
        val seconds = paceSecondsPerUnit % 60
        return "$minutes'${seconds.toString().padStart(2, '0')}\"$suffix"
    }

    private fun formatDuration(totalSeconds: Long): String {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}