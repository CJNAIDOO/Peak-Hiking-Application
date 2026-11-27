package com.example.peak_poe_pt2

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.peak_poe_pt2.databinding.FragmentLoginBinding

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels()
    private val webClientId = "931372165451-ma89f6g91uhj1k69ta9tqba7f2u9r96l.apps.googleusercontent.com"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnGoogleSignIn.setOnClickListener {
            authViewModel.signInWithGoogle(requireContext(), webClientId)
        }

        binding.tvGoToRegister.setOnClickListener {
            if (findNavController().currentDestination?.id == R.id.loginFragment) {
                findNavController().navigate(R.id.action_login_to_register)
            }
        }

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                binding.tvError.text = getString(R.string.error_email_password_required)
                binding.tvError.visibility = View.VISIBLE
                return@setOnClickListener
            }

            binding.tvError.visibility = View.GONE
            authViewModel.loginWithEmail(email, password)
        }

        // Each observer is registered ONCE, directly in onViewCreated.
        // Previously they were nested inside each other, so every auth change added more
        // observers. On login the extra copies tried to navigate again from Home and threw
        // IllegalArgumentException mid-dispatch, which left the shared authState LiveData stuck:
        // later updates (including sign-out) were never delivered.
        authViewModel.authState.observe(viewLifecycleOwner) { state ->
            // Only navigate while we're still on the login screen, so a repeated
            // "logged in" update can never try to navigate twice.
            if (state.isLoggedIn && findNavController().currentDestination?.id == R.id.loginFragment) {
                findNavController().navigate(R.id.action_login_to_home)
            }
        }

        authViewModel.authError.observe(viewLifecycleOwner) { error ->
            if (error != null) {
                binding.tvError.text = error.resolve(requireContext())
                binding.tvError.visibility = View.VISIBLE
            } else {
                binding.tvError.visibility = View.GONE
            }
        }

        authViewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.btnGoogleSignIn.isEnabled = !loading
            binding.btnLogin.isEnabled = !loading
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}