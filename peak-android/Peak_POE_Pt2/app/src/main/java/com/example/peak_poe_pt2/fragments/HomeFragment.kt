package com.example.peak_poe_pt2

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.peak_poe_pt2.databinding.FragmentHomeBinding
import androidx.core.os.bundleOf
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)


        val navHostFragment = childFragmentManager
            .findFragmentById(R.id.bottomNavHostFragment) as NavHostFragment
        val navController = navHostFragment.navController

        binding.bottomNav.setupWithNavController(navController)

        // Tapping a tab always opens that tab's main screen. By default the bottom bar
        // restores where you left off, so tapping Profile while in Settings (a page inside
        // the Profile tab) did nothing, and coming back to Profile reopened Settings.
        // This replaces only the tap handling; setupWithNavController still keeps the
        // highlighted tab in sync with the current screen.
        binding.bottomNav.setOnItemSelectedListener { item ->
            val options = NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setRestoreState(false)
                .setPopUpTo(navController.graph.findStartDestination().id, inclusive = false, saveState = false)
                .build()
            try {
                navController.navigate(item.itemId, null, options)
                true
            } catch (e: IllegalArgumentException) {
                android.util.Log.e("HomeFragment", "No destination for tab ${item.title}", e)
                false
            }
        }


        // the app was opened from a "How was your hike?" notification
        DeepLinks.consumeRecapTripId()?.let { tripId ->
            android.util.Log.d("HomeFragment", "Opening recap for trip $tripId from a notification")
            navController.navigate(R.id.hikeRecapFragment, bundleOf(HikeRecapFragment.ARG_TRIP_ID to tripId))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}