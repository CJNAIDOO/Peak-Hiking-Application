package com.example.peak_poe_pt2

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.findNavController
import androidx.navigation.fragment.findNavController
import com.example.peak_poe_pt2.databinding.FragmentProfileBinding
import java.text.DateFormat
import java.util.Date

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels()

    // Part 3, Feature 4: per-user profile stats. Scoped to this fragment, so a new
    // ViewModel (and the new user's stats) is created after signing out and back in.
    private val profileViewModel: ProfileViewModel by viewModels()
    private lateinit var settingsManager: SettingsManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val state = authViewModel.authState.value
        binding.tvWelcome.text = state?.displayName ?: getString(R.string.profile_default_name)
        binding.tvUserEmail.text = state?.email ?: ""

        settingsManager = SettingsManager(requireContext())
        profileViewModel.uiState.observe(viewLifecycleOwner) { renderStats(it) }

        binding.btnSignOut.setOnClickListener {
            authViewModel.signOut(requireContext())
        }

        binding.btnSettings.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_settingsFragment)
        }

        //Hike Recap: every finished hike with its recap
        binding.btnMyHikes.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_myHikesFragment)
        }
        authViewModel.authState.observe(viewLifecycleOwner) { newState ->
            if (!newState.isLoggedIn) {
                requireActivity().findNavController(R.id.nav_host_fragment)
                    .navigate(
                        R.id.welcomeFragment,
                        null,
                        androidx.navigation.NavOptions.Builder()
                            .setPopUpTo(R.id.nav_graph, true)
                            .build()
                    )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Coming back from Settings: units may have changed, and new hikes may have synced
        profileViewModel.uiState.value?.let { renderStats(it) }
        profileViewModel.refreshFromApi()
    }

    /** Fills the stats card, formatting every value in the user's chosen units. */
    private fun renderStats(state: ProfileStatsUiState) {
        val b = _binding ?: return
        val stats = state.stats
        val units = settingsManager.getUnitSystem()

        b.tvStatHikes.text = stats.totalHikes.toString()
        b.tvStatDistance.text = UnitFormatter.formatDistance(stats.totalDistanceMeters / 1000.0, units)
        b.tvStatPace.text = UnitFormatter.formatPace(stats.averagePaceSecondsPerKm, units)
        b.tvStatAvgDistance.text = UnitFormatter.formatDistance(stats.averageDistanceMeters / 1000.0, units)
        b.tvStatElevation.text = UnitFormatter.formatMeters(stats.totalElevationGainMeters, units)
        b.tvStatMovingTime.text = UnitFormatter.formatDuration(stats.totalMovingTimeMs)

        if (stats.totalHikes == 0) {
            b.tvStatLongest.text = getString(R.string.stats_none_yet)
            b.tvStatLastHike.visibility = View.GONE
        } else {
            b.tvStatLongest.text = getString(
                R.string.stats_longest,
                UnitFormatter.formatDistance(stats.longestHikeMeters / 1000.0, units)
            )
            val lastHike = stats.lastHikeAt
            if (lastHike != null) {
                // Date format follows the phone's (or the app's chosen) language
                b.tvStatLastHike.text = getString(
                    R.string.stats_last_hike,
                    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(lastHike))
                )
                b.tvStatLastHike.visibility = View.VISIBLE
            } else {
                b.tvStatLastHike.visibility = View.GONE
            }
        }

        val source = getString(
            if (state.source == StatsSource.ACCOUNT) R.string.stats_source_account else R.string.stats_source_phone
        )
        b.tvStatsSource.text = if (state.pendingCount > 0) {
            source + " · " + resources.getQuantityString(R.plurals.stats_pending, state.pendingCount, state.pendingCount)
        } else source
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}