package com.example.peak_poe_pt2

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.peak_poe_pt2.databinding.FragmentMyHikesBinding
import com.example.peak_poe_pt2.databinding.ItemHikeBinding
import com.example.peak_poe_pt2.network.TokenManager
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date

/** One row in My hikes: a finished hike and its recap, if the user has written one. */
data class HikeListItem(val trip: TripEntity, val recap: HikeRecapEntity?)

/**
 * Lists the user's finished hikes, newest first, with their recap title, rating and photo.
 * Reads straight from Room, so it works offline and updates live when a recap is saved.
 */
class MyHikesViewModel(application: android.app.Application) : AndroidViewModel(application) {

    private val _hikes = MutableLiveData<List<HikeListItem>>()
    val hikes: LiveData<List<HikeListItem>> = _hikes

    init {
        val userId = TokenManager(application).getUserId()
        if (userId.isNullOrBlank()) {
            _hikes.value = emptyList()
        } else {
            val database = PeakDatabase.getInstance(application)
            viewModelScope.launch {
                database.trackDao().observeCompletedTrips(userId)
                    .combine(database.hikeRecapDao().observeRecapsForUser(userId)) { trips, recaps ->
                        val byTrip = recaps.associateBy { it.tripId }
                        trips.map { HikeListItem(it, byTrip[it.id]) }
                    }
                    .collect { items ->
                        Log.d("MyHikesViewModel", "${items.size} hikes, ${items.count { it.recap != null }} with recaps")
                        _hikes.value = items
                    }
            }
        }
    }
}

class MyHikesFragment : Fragment() {

    private var _binding: FragmentMyHikesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MyHikesViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentMyHikesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }

        val adapter = HikeAdapter(SettingsManager(requireContext()).getUnitSystem()) { item ->
            findNavController().navigate(
                R.id.hikeRecapFragment,
                bundleOf(HikeRecapFragment.ARG_TRIP_ID to item.trip.id)
            )
        }
        binding.rvHikes.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHikes.adapter = adapter

        viewModel.hikes.observe(viewLifecycleOwner) { items ->
            adapter.submitList(items)
            binding.emptyState.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
            binding.rvHikes.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

// Code Attribution
// ListAdapter with DiffUtil was adapted from the official Android Developer documentation
// Link: https://developer.android.com/reference/androidx/recyclerview/widget/ListAdapter
// Google / Android Open Source Project
class HikeAdapter(
    private val units: UnitSystem,
    private val onClick: (HikeListItem) -> Unit
) : ListAdapter<HikeListItem, HikeAdapter.HikeViewHolder>(Diff) {

    object Diff : DiffUtil.ItemCallback<HikeListItem>() {
        override fun areItemsTheSame(oldItem: HikeListItem, newItem: HikeListItem) = oldItem.trip.id == newItem.trip.id
        override fun areContentsTheSame(oldItem: HikeListItem, newItem: HikeListItem) = oldItem == newItem
    }

    class HikeViewHolder(val binding: ItemHikeBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HikeViewHolder =
        HikeViewHolder(ItemHikeBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: HikeViewHolder, position: Int) {
        val item = getItem(position)
        val b = holder.binding
        val context = b.root.context
        val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(item.trip.startTime))
        val recap = item.recap

        b.tvHikeTitle.text = recap?.title?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.recap_default_title, date)
        b.tvHikeSubtitle.text = context.getString(
            R.string.my_hikes_item_subtitle,
            UnitFormatter.formatDistance(item.trip.distanceMeters / 1000.0, units),
            UnitFormatter.formatDuration(item.trip.movingTimeMs)
        )

        if (recap != null && recap.rating > 0) {
            b.ratingSmall.visibility = View.VISIBLE
            b.ratingSmall.rating = recap.rating.toFloat()
        } else {
            b.ratingSmall.visibility = View.GONE
        }
        b.tvNoRecap.visibility = if (recap == null) View.VISIBLE else View.GONE

        val photo = recap?.photoPath
        if (photo != null) {
            Glide.with(b.ivThumb).load(File(photo)).centerCrop().into(b.ivThumb)
        } else {
            Glide.with(b.ivThumb).clear(b.ivThumb)
            b.ivThumb.setImageResource(R.drawable.ic_hike)
        }

        b.root.setOnClickListener { onClick(item) }
    }
}