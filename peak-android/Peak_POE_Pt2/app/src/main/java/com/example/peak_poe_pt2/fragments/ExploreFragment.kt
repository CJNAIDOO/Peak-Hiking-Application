package com.example.peak_poe_pt2

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.peak_poe_pt2.databinding.FragmentExploreBinding
import androidx.core.widget.addTextChangedListener
class ExploreFragment : Fragment() {

    private var _binding: FragmentExploreBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ExploreViewModel by viewModels()
    private lateinit var adapter: TrailAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExploreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = TrailAdapter { trail ->
            viewModel.toggleBookmark(trail.trailId)
        }
        binding.rvTrails.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTrails.adapter = adapter

        // Search: re-query on every keystroke.
        // Fine at this dataset size
        binding.etSearch.addTextChangedListener { text ->
            viewModel.setSearchTerm(text?.toString())
        }

        binding.chipGroupDifficulty.setOnCheckedStateChangeListener { group, checkedIds ->
            // These are API filter values and stay English; only the chip labels are translated
            val difficulty = when (checkedIds.firstOrNull()) {
                R.id.chipEasy -> "Easy"
                R.id.chipModerate -> "Moderate"
                R.id.chipHard -> "Hard"
                else -> null
            }
            viewModel.setDifficultyFilter(difficulty)
        }

        binding.chipGroupSort.setOnCheckedStateChangeListener { group, checkedIds ->
            val sort = when (checkedIds.firstOrNull()) {
                R.id.chipPopularity -> SortOption.POPULARITY
                R.id.chipProximity -> {
                    // Request permission the first time "Nearest to Me" is tapped,
                    // rather than asking on screen load
                    if (androidx.core.content.ContextCompat.checkSelfPermission(
                            requireContext(), android.Manifest.permission.ACCESS_FINE_LOCATION
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        fetchCurrentLocation()
                    } else {
                        locationPermissionLauncher.launch(android.Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                    SortOption.PROXIMITY
                }

                else -> SortOption.NONE
            }
            viewModel.setSortOption(sort)
        }

        viewModel.trails.observe(viewLifecycleOwner) { trails ->
            adapter.submitList(trails)
            binding.tvEmptyState.visibility = if (trails.isEmpty()) View.VISIBLE else View.GONE
            binding.rvTrails.visibility = if (trails.isEmpty()) View.GONE else View.VISIBLE
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            error?.let {
                android.widget.Toast.makeText(
                    requireContext(),
                    it.resolve(requireContext()),
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }

        viewModel.fetchTrails()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private val locationPermissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchCurrentLocation()
        } else {
            android.widget.Toast.makeText(
                requireContext(),
                getString(R.string.explore_location_needed),
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }


    private fun fetchCurrentLocation() {
        val fusedClient = com.google.android.gms.location.LocationServices
            .getFusedLocationProviderClient(requireContext())

        if (androidx.core.content.ContextCompat.checkSelfPermission(
                requireContext(), android.Manifest.permission.ACCESS_FINE_LOCATION
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        fusedClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                viewModel.setUserLocation(location.latitude, location.longitude)
            } else {
                android.widget.Toast.makeText(
                    requireContext(),
                    getString(R.string.explore_location_failed),
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}