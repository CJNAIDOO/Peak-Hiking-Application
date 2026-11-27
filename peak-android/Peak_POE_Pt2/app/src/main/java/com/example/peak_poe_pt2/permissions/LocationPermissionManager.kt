package com.example.peak_poe_pt2

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

class LocationPermissionManager(
    private val fragment: Fragment,
    private val onFlowComplete: (allGranted: Boolean) -> Unit
) {
    private val context: Context get() = fragment.requireContext()

    // Code Attribution
    // This permission request pattern was adapted from Stack Overflow
    // https://stackoverflow.com/questions/67747784/how-to-manage-the-permission-request-code-using-navigation-component
    // Yaqoob Bhatti
    // https://stackoverflow.com/users/15005298/yaqoob-bhatti
    private val foregroundLocationLauncher = fragment.registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            proceedToBackgroundLocation()
        } else {
            onFlowComplete(false)
        }
    }

    private val backgroundLocationLauncher = fragment.registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        proceedToNotifications()
    }

    private val notificationLauncher = fragment.registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        onFlowComplete(hasForegroundLocationPermission())
    }

    fun hasForegroundLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED

    fun hasBackgroundLocationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun startTrackingPermissionFlow() {
        if (hasForegroundLocationPermission()) {
            proceedToBackgroundLocation()
        } else {
            foregroundLocationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun proceedToBackgroundLocation() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || hasBackgroundLocationPermission()) {
            proceedToNotifications()
            return
        }

        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.perm_background_title))
            .setMessage(context.getString(R.string.perm_background_message))
            .setPositiveButton(context.getString(R.string.action_continue)) { _, _ ->
                backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            }
            .setNegativeButton(context.getString(R.string.action_not_now)) { _, _ ->
                proceedToNotifications()
            }
            .show()
    }

    private fun proceedToNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || hasNotificationPermission()) {
            onFlowComplete(hasForegroundLocationPermission())
            return
        }
        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}