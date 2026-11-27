package com.example.peak_poe_pt2

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.peak_poe_pt2.databinding.FragmentSettingsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var settingsManager: SettingsManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        settingsManager = SettingsManager(requireContext())

        binding.btnBack.setOnClickListener {
            if (!findNavController().popBackStack()) {
                findNavController().navigate(R.id.profileFragment)
            }
        }

        val currentUnit = settingsManager.getUnitSystem()
        val checkedUnitId = if (currentUnit == UnitSystem.IMPERIAL) {
            R.id.btnImperial
        } else {
            R.id.btnMetric
        }
        binding.unitsToggleGroup.check(checkedUnitId)

        val currentTheme = settingsManager.getThemeOption()
        val checkedThemeId = when (currentTheme) {
            ThemeOption.LIGHT -> R.id.btnLight
            ThemeOption.DARK -> R.id.btnDark
            ThemeOption.SYSTEM -> R.id.btnSystem
        }
        binding.themeToggleGroup.check(checkedThemeId)

        binding.unitsToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val newSystem = if (checkedId == R.id.btnImperial) {
                UnitSystem.IMPERIAL
            } else {
                UnitSystem.METRIC
            }
            settingsManager.setUnitSystem(newSystem)
        }

        binding.themeToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val newTheme = when (checkedId) {
                R.id.btnLight -> ThemeOption.LIGHT
                R.id.btnDark -> ThemeOption.DARK
                else -> ThemeOption.SYSTEM
            }
            settingsManager.setThemeOption(newTheme)
        }

        // ===== Language (Part 3, multi-language) =====
        binding.tvCurrentLanguage.text = languageName(LocaleHelper.current())
        binding.cardLanguage.setOnClickListener { showLanguagePicker() }

        // ===== Security (Part 3, biometric unlock) =====
        setUpBiometricSwitch()

        // ===== Notifications (Part 3, real-time notifications) =====
        setUpNotificationSwitches()
    }

    // True while the code itself moves the switch (e.g. undoing a cancelled scan),
    // so that change isn't treated as the user tapping it.
    private var updatingBiometricSwitch = false

    /**
     * Biometric unlock is opt-in. Turning it on asks for a successful fingerprint/face scan
     * first, so nobody can enable a lock their phone can't actually open. If the phone has
     * no biometrics set up, the switch stays off and says why.
     */
    private fun setUpBiometricSwitch() {
        setBiometricSwitch(settingsManager.isBiometricEnabled())

        binding.switchBiometric.setOnCheckedChangeListener { _, isChecked ->
            if (updatingBiometricSwitch) return@setOnCheckedChangeListener

            if (!isChecked) {
                settingsManager.setBiometricEnabled(false)
                Toast.makeText(requireContext(), R.string.biometric_disabled, Toast.LENGTH_SHORT).show()
                return@setOnCheckedChangeListener
            }

            when (BiometricHelper.getStatus(requireContext())) {
                BiometricStatus.AVAILABLE -> confirmAndEnableBiometric()
                BiometricStatus.NONE_ENROLLED -> refuseBiometric(R.string.biometric_none_enrolled)
                BiometricStatus.UNAVAILABLE -> refuseBiometric(R.string.biometric_unavailable)
            }
        }
    }

    private fun confirmAndEnableBiometric() {
        BiometricHelper.authenticate(
            fragment = this,
            title = getString(R.string.biometric_enable_title),
            subtitle = getString(R.string.biometric_enable_subtitle),
            negativeText = getString(R.string.biometric_cancel),
            onSuccess = {
                settingsManager.setBiometricEnabled(true)
                // Already proven it's them, so don't lock them out until the next cold start
                BiometricHelper.sessionUnlocked = true
                if (_binding != null) {
                    Toast.makeText(requireContext(), R.string.biometric_enabled, Toast.LENGTH_SHORT).show()
                }
            },
            onNegative = { setBiometricSwitch(false) },
            onFailed = { message ->
                setBiometricSwitch(false)
                if (message != null && _binding != null) {
                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    private fun refuseBiometric(messageRes: Int) {
        setBiometricSwitch(false)
        Toast.makeText(requireContext(), messageRes, Toast.LENGTH_LONG).show()
    }

    private fun setBiometricSwitch(on: Boolean) {
        val b = _binding ?: return
        updatingBiometricSwitch = true
        b.switchBiometric.isChecked = on
        updatingBiometricSwitch = false
    }

    override fun onResume() {
        super.onResume()
        // Re-checked when coming back from the phone's notification settings
        updateNotificationSwitches()
    }

    private fun setUpNotificationSwitches() {
        binding.switchNotifications.isChecked = settingsManager.areNotificationsEnabled()
        binding.switchMilestones.isChecked = settingsManager.areMilestoneNotificationsEnabled()
        binding.switchRecapReminders.isChecked = settingsManager.areRecapRemindersEnabled()
        binding.switchSyncUpdates.isChecked = settingsManager.areSyncNotificationsEnabled()
        updateNotificationSwitches()

        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            settingsManager.setNotificationsEnabled(isChecked)
            updateNotificationSwitches()
        }
        binding.switchMilestones.setOnCheckedChangeListener { _, isChecked ->
            settingsManager.setMilestoneNotificationsEnabled(isChecked)
        }
        binding.switchRecapReminders.setOnCheckedChangeListener { _, isChecked ->
            settingsManager.setRecapRemindersEnabled(isChecked)
        }
        binding.switchSyncUpdates.setOnCheckedChangeListener { _, isChecked ->
            settingsManager.setSyncNotificationsEnabled(isChecked)
        }

        // Code Attribution
        // Opening the app's notification settings was adapted from the official Android Developer documentation
        // Link: https://developer.android.com/reference/android/provider/Settings#ACTION_APP_NOTIFICATION_SETTINGS
        // Google / Android Open Source Project
        binding.tvNotificationsBlocked.setOnClickListener {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().packageName)
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(android.net.Uri.fromParts("package", requireContext().packageName, null))
            }
            startActivity(intent)
        }
    }

    /**
     * The three category switches only apply while the master switch is on. A warning shows
     * if the user wants notifications but the phone is blocking them for PEAK.
     */
    private fun updateNotificationSwitches() {
        val b = _binding ?: return
        val masterOn = b.switchNotifications.isChecked
        b.switchMilestones.isEnabled = masterOn
        b.switchRecapReminders.isEnabled = masterOn
        b.switchSyncUpdates.isEnabled = masterOn

        val blockedByPhone = !NotificationManagerCompat.from(requireContext()).areNotificationsEnabled()
        b.tvNotificationsBlocked.visibility = if (masterOn && blockedByPhone) View.VISIBLE else View.GONE
    }

    /**
     * Single-choice list of languages. Picking one applies it straight away: AppCompat
     * recreates this screen, so it redraws in the new language and the choice is remembered.
     */
    private fun showLanguagePicker() {
        val options = AppLanguage.entries
        val labels = options.map { languageName(it) }.toTypedArray()
        val selected = options.indexOf(LocaleHelper.current())

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.settings_language)
            .setSingleChoiceItems(labels, selected) { dialog, which ->
                dialog.dismiss()
                if (options[which] != LocaleHelper.current()) {
                    LocaleHelper.apply(options[which])
                }
            }
            .setNegativeButton(R.string.biometric_cancel, null)
            .show()
    }

    /** Each language is shown in its own name, so users can always find theirs. */
    private fun languageName(language: AppLanguage): String = when (language) {
        AppLanguage.SYSTEM -> getString(R.string.settings_language_system)
        AppLanguage.ENGLISH -> getString(R.string.language_english)
        AppLanguage.ZULU -> getString(R.string.language_isizulu)
        AppLanguage.XHOSA -> getString(R.string.language_isixhosa)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}