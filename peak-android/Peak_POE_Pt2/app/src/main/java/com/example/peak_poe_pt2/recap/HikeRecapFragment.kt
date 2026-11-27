package com.example.peak_poe_pt2

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.example.peak_poe_pt2.databinding.FragmentHikeRecapBinding
import java.io.File
import java.text.DateFormat
import java.util.Date

/**
 * Hike Recap (Part 3 feature): after a hike, the user can see the route they walked and their
 * stats, then add a title, a star rating, notes and a photo, and share it. Saved on the phone.
 *
 * Opened from the trip summary ("Add recap"), from My hikes, or by tapping a recap reminder.
 */
class HikeRecapFragment : Fragment() {

    companion object {
        /** Must match the <argument> name in bottom_nav_graph.xml */
        const val ARG_TRIP_ID = "tripId"
    }

    private var _binding: FragmentHikeRecapBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HikeRecapViewModel by viewModels()
    private lateinit var settingsManager: SettingsManager

    // Only fill the form from the database once, so typing isn't overwritten by later updates
    private var formFilled = false

    // Code Attribution
    // The Photo Picker was adapted from the official Android Developer documentation
    // Link: https://developer.android.com/training/data-storage/shared/photopicker
    // Google / Android Open Source Project
    // No storage permission is needed: the user picks one photo and only that one is shared with the app.
    private val pickPhoto = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.onPhotoPicked(uri) { path -> showPhoto(path) }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHikeRecapBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        settingsManager = SettingsManager(requireContext())

        // Restored after rotation/language change: the views already hold what the user typed
        formFilled = savedInstanceState != null

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }

        binding.btnPhoto.setOnClickListener {
            pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        binding.btnSave.setOnClickListener {
            viewModel.save(
                title = binding.etTitle.text?.toString().orEmpty(),
                notes = binding.etNotes.text?.toString().orEmpty(),
                rating = binding.ratingBar.rating.toInt()
            )
        }

        binding.btnShare.setOnClickListener { shareRecap() }

        viewModel.state.observe(viewLifecycleOwner) { render(it) }

        viewModel.message.observe(viewLifecycleOwner) { messageRes ->
            if (messageRes != null) {
                Toast.makeText(requireContext(), messageRes, Toast.LENGTH_SHORT).show()
                viewModel.messageShown()
            }
        }
    }

    private fun render(state: RecapScreenState) {
        val b = _binding ?: return
        b.progress.visibility = if (state.loading) View.VISIBLE else View.GONE
        b.tvNotFound.visibility = if (state.notFound) View.VISIBLE else View.GONE
        b.content.visibility = if (state.trip != null) View.VISIBLE else View.GONE

        val trip = state.trip ?: return
        val units = settingsManager.getUnitSystem()

        b.tvDate.text = formatDate(trip.startTime)
        b.tvDistance.text = UnitFormatter.formatDistance(trip.distanceMeters / 1000.0, units)
        b.tvElevation.text = UnitFormatter.formatMeters(trip.elevationGainMeters, units)
        b.tvMovingTime.text = UnitFormatter.formatDuration(trip.movingTimeMs)
        b.tvPace.text = UnitFormatter.formatPace(
            RecapRules.paceSecondsPerKm(trip.distanceMeters, trip.movingTimeMs), units
        )

        b.routeView.setRoute(state.route)
        b.tvRouteEmpty.visibility = if (b.routeView.hasRoute()) View.GONE else View.VISIBLE

        if (!formFilled) {
            formFilled = true
            state.savedRecap?.let { recap ->
                b.etTitle.setText(recap.title)
                b.etNotes.setText(recap.notes)
                b.ratingBar.rating = recap.rating.toFloat()
            }
        }
        // Shown in the empty title box: what the hike is called if the user leaves it blank
        b.tilTitle.placeholderText = defaultTitle(trip)

        val photo = viewModel.currentPhotoPath()
        if (photo != null) showPhoto(photo) else showNoPhoto()
    }

    private fun showPhoto(path: String) {
        val b = _binding ?: return
        b.ivPhoto.visibility = View.VISIBLE
        Glide.with(this).load(File(path)).centerCrop().into(b.ivPhoto)
        b.btnPhoto.setText(R.string.recap_photo_change)
    }

    private fun showNoPhoto() {
        val b = _binding ?: return
        b.ivPhoto.visibility = View.GONE
        b.btnPhoto.setText(R.string.recap_photo_add)
    }

    /** "Hike on 5 Nov 2026", in the app's language, used when the user leaves the title blank. */
    private fun defaultTitle(trip: TripEntity): String =
        getString(R.string.recap_default_title, formatDate(trip.startTime))

    private fun formatDate(millis: Long): String =
        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))

    // Code Attribution
    // Sharing text with other apps was adapted from the official Android Developer documentation
    // Link: https://developer.android.com/training/sharing/send
    // Google / Android Open Source Project
    private fun shareRecap() {
        val trip = viewModel.state.value?.trip ?: return
        val units = settingsManager.getUnitSystem()
        val title = binding.etTitle.text?.toString()?.trim().orEmpty().ifEmpty { defaultTitle(trip) }

        val text = buildString {
            append(
                getString(
                    R.string.recap_share_text,
                    title,
                    UnitFormatter.formatDistance(trip.distanceMeters / 1000.0, units),
                    UnitFormatter.formatMeters(trip.elevationGainMeters, units),
                    UnitFormatter.formatDuration(trip.movingTimeMs)
                )
            )
            val stars = binding.ratingBar.rating.toInt()
            if (stars > 0) append("\n").append("★".repeat(stars))
            val notes = binding.etNotes.text?.toString()?.trim().orEmpty()
            if (notes.isNotEmpty()) append("\n\n").append(notes)
        }

        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(send, getString(R.string.recap_share_chooser)))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}