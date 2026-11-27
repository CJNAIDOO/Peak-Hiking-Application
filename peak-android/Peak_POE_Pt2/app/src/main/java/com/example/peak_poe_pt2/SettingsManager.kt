package com.example.peak_poe_pt2

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import android.app.UiModeManager
import android.os.Build

enum class UnitSystem { METRIC, IMPERIAL }
enum class ThemeOption { LIGHT, DARK, SYSTEM }

// Code Attribution
// This method adapted taken from the official Android Developer documentation
// Link: https://developer.android.com/training/data-storage/shared-preferences
// Google / Android Open Source Project
class SettingsManager(context: Context) {

    private val appContext: Context = context.applicationContext

    private val prefs: SharedPreferences =
        context.getSharedPreferences("peak_settings", Context.MODE_PRIVATE)

    // === UNITS ===
    fun getUnitSystem(): UnitSystem {
        val value = prefs.getString("unit_system", UnitSystem.METRIC.name)
        return UnitSystem.valueOf(value ?: UnitSystem.METRIC.name)
    }

    fun setUnitSystem(system: UnitSystem) {
        prefs.edit().putString("unit_system", system.name).apply()
    }

    // === THEME ===
    fun getThemeOption(): ThemeOption {
        val value = prefs.getString("theme_option", ThemeOption.SYSTEM.name)
        return ThemeOption.valueOf(value ?: ThemeOption.SYSTEM.name)
    }

    fun setThemeOption(option: ThemeOption) {
        prefs.edit().putString("theme_option", option.name).apply()
        applyTheme(option)
    }

    // === BIOMETRIC LOCK ===
    // Off by default; the user opts in from Settings. This only gates an
    // existing session (the JWT in TokenManager) on app start, it never
    // replaces the email or Google login itself.
    fun isBiometricEnabled(): Boolean = prefs.getBoolean("biometric_enabled", false)

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("biometric_enabled", enabled).apply()
    }

    // === NOTIFICATIONS ===
    // All on by default. The master switch overrides the three categories (see NotificationRules)
    fun areNotificationsEnabled(): Boolean = prefs.getBoolean("notifications_enabled", true)

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notifications_enabled", enabled).apply()
    }

    fun areMilestoneNotificationsEnabled(): Boolean = prefs.getBoolean("notify_milestones", true)

    fun setMilestoneNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notify_milestones", enabled).apply()
    }

    fun areRecapRemindersEnabled(): Boolean = prefs.getBoolean("notify_recap_reminders", true)

    fun setRecapRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notify_recap_reminders", enabled).apply()
    }

    fun areSyncNotificationsEnabled(): Boolean = prefs.getBoolean("notify_sync", true)

    fun setSyncNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notify_sync", enabled).apply()
    }

    // Code Attribution
    // This method was taken from the official Android Developer documentation
    // Link: https://developer.android.com/develop/ui/views/theming/darktheme
    // Google / Android Open Source Project
    fun applyTheme(option: ThemeOption) {
        val mode = when (option) {
            ThemeOption.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            ThemeOption.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            ThemeOption.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(mode)

        // Code Attribution
        // Per-app night mode was adapted from the official Android Developer documentation
        // Link: https://developer.android.com/reference/android/app/UiModeManager#setApplicationNightMode(int)
        // Google / Android Open Source Project
        // Android 12+ draws the launch screen before any app code runs, using the system's
        // light/dark setting. Telling the system PEAK's own choice makes the launch screen
        // match the theme the user picked in Settings.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val systemMode = when (option) {
                ThemeOption.LIGHT -> UiModeManager.MODE_NIGHT_NO
                ThemeOption.DARK -> UiModeManager.MODE_NIGHT_YES
                ThemeOption.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            }
            appContext.getSystemService(UiModeManager::class.java)?.setApplicationNightMode(systemMode)
        }
    }
}
