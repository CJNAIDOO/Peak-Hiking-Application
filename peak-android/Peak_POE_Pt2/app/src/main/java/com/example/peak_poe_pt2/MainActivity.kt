package com.example.peak_poe_pt2

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import com.example.peak_poe_pt2.databinding.ActivityMainBinding
import com.example.peak_poe_pt2.network.TokenManager
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        // Code Attribution
        // The launch screen was adapted from the official Android Developer documentation
        // Link: https://developer.android.com/develop/ui/views/launch/splash-screen
        // Google / Android Open Source Project
        // Must run before super.onCreate: shows the themed launch screen, then switches to the app theme.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val tokenManager = TokenManager(applicationContext)
        val settingsManager = SettingsManager(applicationContext)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController

        val isLoggedIn = tokenManager.isLoggedIn()

        // Part 3: opened by tapping a recap reminder. HomeFragment opens that hike's recap
        // once the user is past the login/lock screen.
        DeepLinks.captureFrom(intent)

        // Part 3: catch up on any hikes left PENDING (e.g. finished offline, or the app was
        // closed before a sync could run). Runs in the background once the network is available.
        if (isLoggedIn) {
            SyncScheduler.enqueue(applicationContext)
            // Part 3: make sure the API has this phone's current push token
            PushTokenRegistrar.syncToken(applicationContext)
        }

        // Logged in + biometric unlock turned on + not yet unlocked in this process.
        val needsLock = isLoggedIn &&
                settingsManager.isBiometricEnabled() &&
                !BiometricHelper.sessionUnlocked

        /*
            savedInstanceState == null  -> genuine fresh launch: pick the start screen.
            savedInstanceState != null  -> activity recreated (e.g. theme change in Settings):
                                           leave the restored back stack alone so the user
                                           stays where they were...
            ...UNLESS needsLock is true, which means Android killed the process in the
            background and is restoring it. In that case we must lock again.
         */
        if (savedInstanceState == null || needsLock) {
            val navGraph = navController.navInflater.inflate(R.navigation.nav_graph)

            navGraph.setStartDestination(
                when {
                    !isLoggedIn -> R.id.loginFragment
                    needsLock -> R.id.lockFragment
                    else -> R.id.homeFragment
                }
            )

            navController.graph = navGraph
        }
    }
}