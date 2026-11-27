package com.example.peak_poe_pt2

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.peak_poe_pt2.network.RetrofitClient
import com.example.peak_poe_pt2.network.Trail
import kotlinx.coroutines.launch

enum class SortOption { NONE, POPULARITY, PROXIMITY }

class ExploreViewModel : ViewModel() {

    private val _trails = MutableLiveData<List<Trail>>(emptyList())
    val trails: LiveData<List<Trail>> = _trails

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    // Part 3: UiText so the screen shows the message in the user's chosen language
    private val _error = MutableLiveData<UiText?>()
    val error: LiveData<UiText?> = _error

    private var currentDifficulty: String? = null
    private var currentSort: SortOption = SortOption.NONE
    private var currentSearch: String? = null
    private var userLat: Double? = null
    private var userLng: Double? = null

    fun setUserLocation(lat: Double, lng: Double) {
        userLat = lat
        userLng = lng
        if (currentSort == SortOption.PROXIMITY) {
            fetchTrails() // re-fetch now that we actually have coordinates
        }
    }
    fun setDifficultyFilter(difficulty: String?) {
        currentDifficulty = difficulty
        fetchTrails()
    }

    fun setSortOption(sort: SortOption) {
        currentSort = sort

        // Don't fetch yet if switching to proximity without coordinates in hand —
        // wait for setUserLocation() to trigger the fetch once real GPS data
        // arrives, rather than firing a request we already know will 400.
        if (sort == SortOption.PROXIMITY && (userLat == null || userLng == null)) {
            return
        }

        fetchTrails()
    }

    fun setSearchTerm(term: String?) {
        currentSearch = term?.takeIf { it.isNotBlank() }
        fetchTrails()
    }

    fun fetchTrails() {
        _isLoading.value = true
        _error.value = null

        viewModelScope.launch {
            try {
                val sortParam = when (currentSort) {
                    SortOption.POPULARITY -> "popularity"
                    SortOption.PROXIMITY -> "proximity"
                    SortOption.NONE -> null
                }

                val response = RetrofitClient.trailsApi.getTrails(
                    difficulty = currentDifficulty,
                    sortBy = sortParam,
                    search = currentSearch,
                    lat = if (currentSort == SortOption.PROXIMITY) userLat else null,
                    lng = if (currentSort == SortOption.PROXIMITY) userLng else null
                )

                _isLoading.value = false

                if (response.isSuccessful && response.body() != null) {
                    _trails.value = response.body()!!.trails
                } else {
                    _error.value = UiText(R.string.error_load_trails, listOf(response.code()))
                }
            } catch (e: Exception) {
                _isLoading.value = false
                _error.value = UiText(R.string.error_no_connection)
                Log.e("ExploreViewModel", "Fetch failed", e)
            }
        }
    }

    fun toggleBookmark(trailId: String) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.trailsApi.toggleBookmark(trailId)
                if (response.isSuccessful) {
                    val newBookmarkedState = response.body()?.bookmarked ?: return@launch
                    _trails.value = _trails.value?.map { trail ->
                        if (trail.trailId == trailId) trail.copy(isBookmarked = newBookmarkedState) else trail
                    }
                }
            } catch (e: Exception) {
                Log.e("ExploreViewModel", "Bookmark toggle failed", e)
            }
        }
    }
}