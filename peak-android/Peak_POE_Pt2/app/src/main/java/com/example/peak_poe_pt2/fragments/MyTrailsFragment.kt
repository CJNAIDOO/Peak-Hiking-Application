package com.example.peak_poe_pt2

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.peak_poe_pt2.databinding.FragmentMyTrailsBinding

class MyTrailsFragment : Fragment() {

    private var _binding: FragmentMyTrailsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MyTrailsViewModel by viewModels()
    private lateinit var adapter: TrailAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMyTrailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = TrailAdapter { trail ->
            viewModel.toggleBookmark(trail.trailId)
        }
        binding.rvMyTrails.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMyTrails.adapter = adapter

        viewModel.trails.observe(viewLifecycleOwner) { trails ->
            adapter.submitList(trails)
            val isEmpty = trails.isEmpty()
            binding.emptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
            binding.rvMyTrails.visibility = if (isEmpty) View.GONE else View.VISIBLE
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            error?.let {
                android.widget.Toast.makeText(requireContext(), it.resolve(requireContext()), android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    // Re-fetch every time this tab becomes visible, so bookmarking something
    // in Explore is immediately reflected here without needing app restart.
    override fun onResume() {
        super.onResume()
        viewModel.fetchBookmarkedTrails()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}