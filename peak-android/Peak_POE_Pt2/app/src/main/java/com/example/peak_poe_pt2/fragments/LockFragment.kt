package com.example.peak_poe_pt2

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.peak_poe_pt2.databinding.FragmentLockBinding

/*
    Shown on a cold start when the user is logged in AND has turned on
    biometric unlock in Settings. Biometrics only unlock the session that
    already exists (the JWT in TokenManager); they never replace the
    email or Google login.
 */
class LockFragment : Fragment() {

    private var _binding: FragmentLockBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLockBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Personal touch: name comes from the session TokenManager saved at login.
        authViewModel.authState.value?.displayName?.let { name ->
            binding.tvLockTitle.text = getString(R.string.lock_welcome_back, name)
        }

        binding.btnUnlock.setOnClickListener { showPrompt() }
        binding.btnUsePassword.setOnClickListener { fallBackToPassword() }

        when (BiometricHelper.getStatus(requireContext())) {
            // Only auto-open on first creation, not after a rotation,
            // so the prompt doesn't stack or reappear unexpectedly.
            BiometricStatus.AVAILABLE -> if (savedInstanceState == null) showPrompt()

            // Fingerprints/face were removed (or never existed) since the user
            // turned this on. Biometrics can't unlock, so only the password path is offered.
            BiometricStatus.NONE_ENROLLED -> showUnavailable(R.string.biometric_none_enrolled)
            BiometricStatus.UNAVAILABLE -> showUnavailable(R.string.biometric_unavailable)
        }
    }

    private fun showPrompt() {
        binding.tvLockError.visibility = View.GONE

        BiometricHelper.authenticate(
            fragment = this,
            title = getString(R.string.biometric_prompt_title),
            subtitle = getString(R.string.biometric_prompt_subtitle),
            negativeText = getString(R.string.biometric_use_password),
            onSuccess = { unlock() },
            onNegative = { fallBackToPassword() },
            onFailed = { message ->
                // null = user just dismissed the prompt: stay here quietly, Unlock retries.
                // non-null = real error (e.g. lockout after too many attempts): show it.
                if (message != null && _binding != null) {
                    binding.tvLockError.text = message
                    binding.tvLockError.visibility = View.VISIBLE
                }
            }
        )
    }

    private fun unlock() {
        BiometricHelper.sessionUnlocked = true
        val navController = findNavController()
        // Guard against a double navigate if the callback fires twice.
        if (navController.currentDestination?.id == R.id.lockFragment) {
            navController.navigate(R.id.action_lock_to_home)
        }
    }

    // "Password fallback": clear the session and send the user to the normal login.
    // The token MUST be cleared, otherwise LoginFragment sees isLoggedIn = true
    // and bounces straight to Home without asking for a password.
    private fun fallBackToPassword() {
        authViewModel.signOut(requireContext())
        val navController = findNavController()
        if (navController.currentDestination?.id == R.id.lockFragment) {
            navController.navigate(R.id.action_lock_to_login)
        }
    }

    private fun showUnavailable(@StringRes messageRes: Int) {
        binding.btnUnlock.visibility = View.GONE
        binding.tvLockError.text = getString(messageRes)
        binding.tvLockError.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}