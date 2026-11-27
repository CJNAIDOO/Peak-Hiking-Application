package com.example.peak_poe_pt2

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.peak_poe_pt2.databinding.FragmentRegisterBinding

class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnRegister.setOnClickListener {
            val displayName = binding.etDisplayName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (displayName.isEmpty() || email.isEmpty() || password.isEmpty()) {
                binding.tvError.text = getString(R.string.error_all_fields_required)
                binding.tvError.visibility = View.VISIBLE
                return@setOnClickListener
            }

            binding.tvError.visibility = View.GONE
            authViewModel.registerWithEmail(email, password, displayName)
        }

        binding.tvGoToLogin.setOnClickListener {
            findNavController().popBackStack()
        }

        authViewModel.authState.observe(viewLifecycleOwner) { state ->
            if (state.isLoggedIn) {
                findNavController().navigate(R.id.action_register_to_home)
            }
        }

        authViewModel.authError.observe(viewLifecycleOwner) { error ->
            error?.let {
                binding.tvError.text = it.resolve(requireContext())
                binding.tvError.visibility = View.VISIBLE
            }
        }

        authViewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.btnRegister.isEnabled = !loading
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}