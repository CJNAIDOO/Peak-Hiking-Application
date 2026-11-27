package com.example.peak_poe_pt2

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.peak_poe_pt2.network.RetrofitClient
import com.example.peak_poe_pt2.network.Trail
import kotlinx.coroutines.launch

class MyTrailsViewModel : ViewModel() {

    private val _trails = MutableLiveData<List<Trail>>(emptyList())
    val trails: LiveData<List<Trail>> = _trails

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    // Part 3: UiText so the screen shows the message in the user's chosen language
    private val _error = MutableLiveData<UiText?>()
    val error: LiveData<UiText?> = _error

    fun fetchBookmarkedTrails() {
        _isLoading.value = true
        _error.value = null

        viewModelScope.launch {
            try {
                val response = RetrofitClient.trailsApi.getMyBookmarks()
                _isLoading.value = false

                if (response.isSuccessful && response.body() != null) {
                    _trails.value = response.body()!!.trails
                } else {
                    _error.value = UiText(R.string.error_load_my_trails, listOf(response.code()))
                }
            } catch (e: Exception) {
                _isLoading.value = false
                _error.value = UiText(R.string.error_no_connection)
                Log.e("MyTrailsViewModel", "Fetch failed", e)
            }
        }
    }

    fun toggleBookmark(trailId: String) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.trailsApi.toggleBookmark(trailId)
                if (response.isSuccessful) {
                    // Since this screen shows ONLY bookmarked trails, un-bookmarking
                    // here means REMOVING it from the list entirely — different
                    // behaviour from Explore, where it just stays and re-tints.
                    _trails.value = _trails.value?.filter { it.trailId != trailId }
                }
            } catch (e: Exception) {
                Log.e("MyTrailsViewModel", "Bookmark toggle failed", e)
            }
        }
    }
}