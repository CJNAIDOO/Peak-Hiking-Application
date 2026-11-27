package com.example.peak_poe_pt2

import android.app.Dialog
import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import com.example.peak_poe_pt2.databinding.DialogTripSummaryBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import androidx.navigation.fragment.findNavController

// Code Attribution
// This MaterialAlertDialogBuilder pattern was adapted from Stack Overflow
// https://stackoverflow.com/questions/66156295/how-to-set-margin-for-buttons-materialalertdialog-in-android
// Alberto Sáez Vela
// https://stackoverflow.com/users/7668053/alberto-s%C3%A1ez-vela
class TripSummaryDialogFragment : DialogFragment() {

    private var _binding: DialogTripSummaryBinding? = null
    private val binding get() = _binding!!

    companion object {
        private const val ARG_DISTANCE = "arg_distance"
        private const val ARG_ELEVATION = "arg_elevation"
        private const val ARG_DURATION = "arg_duration"
        private const val ARG_PACE = "arg_pace"
        private const val ARG_TRIP_ID = "arg_trip_id"

        fun newInstance(
            distanceText: String,
            elevationText: String,
            durationText: String,
            paceText: String,
            tripId: Long
        ): TripSummaryDialogFragment = TripSummaryDialogFragment().apply {
            arguments = bundleOf(
                ARG_DISTANCE to distanceText,
                ARG_ELEVATION to elevationText,
                ARG_DURATION to durationText,
                ARG_PACE to paceText,
                ARG_TRIP_ID to tripId
            )
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogTripSummaryBinding.inflate(layoutInflater)

        val args = requireArguments()
        binding.summaryDistance.text = args.getString(ARG_DISTANCE)
        binding.summaryElevation.text = args.getString(ARG_ELEVATION)
        binding.summaryDuration.text = args.getString(ARG_DURATION)
        binding.summaryPace.text = args.getString(ARG_PACE)

        binding.buttonClose.setOnClickListener { dismiss() }

        // Part 3: show whether this hike has reached the user's account yet. Observing the trip
        // means the label switches from "pending" to "synced" by itself when the worker finishes.
        binding.summarySyncStatus.setText(R.string.sync_status_pending)
        val tripId = args.getLong(ARG_TRIP_ID, -1L)
        if (tripId != -1L) {
            val dao = PeakDatabase.getInstance(requireContext()).trackDao()
            lifecycleScope.launch {
                dao.observeTrip(tripId).collect { trip ->
                    val synced = trip?.syncStatus == SyncStatus.SYNCED
                    _binding?.summarySyncStatus?.setText(
                        if (synced) R.string.sync_status_synced else R.string.sync_status_pending
                    )
                }
            }
        }

        // Hike Recap: straight from the summary to adding a photo, rating and notes.
        // The dialog lives inside TrackFragment, so TrackFragment's NavController is used.
        binding.buttonAddRecap.setOnClickListener {
            val id = requireArguments().getLong(ARG_TRIP_ID, -1L)
            if (id != -1L) {
                requireParentFragment().findNavController().navigate(
                    R.id.hikeRecapFragment,
                    bundleOf(HikeRecapFragment.ARG_TRIP_ID to id)
                )
            }
            dismiss()
        }

        return MaterialAlertDialogBuilder(requireContext())
            .setView(binding.root)
            .create()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}