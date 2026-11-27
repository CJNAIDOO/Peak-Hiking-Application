package com.example.peak_poe_pt2

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.peak_poe_pt2.network.RetrofitClient
import com.example.peak_poe_pt2.network.TokenManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.IOException

/** Where the numbers on screen came from, shown under the stats card. */
enum class StatsSource { PHONE, ACCOUNT }

data class ProfileStatsUiState(
    val stats: ProfileStats = ProfileStats(),
    val source: StatsSource = StatsSource.PHONE,
    /** Finished hikes on this phone that haven't reached the account yet. */
    val pendingCount: Int = 0
)

/**
 * Profile stats for the logged-in user (Feature 4).
 *
 * Offline-first:
 *  1. Stats are calculated straight away from the hikes stored on this phone (works offline).
 *  2. Then GET /api/users/me/stats is called. When it succeeds, the account's stats are shown
 *     instead, because they include hikes recorded on any device.
 *  3. Room is observed, so whenever a hike finishes or a sync marks one SYNCED, both are
 *     recalculated and the card updates by itself.
 *
 * Stats are always scoped to the user in TokenManager / the JWT, so every account sees
 * only its own numbers.
 */
class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "ProfileViewModel"
    }

    private val dao = PeakDatabase.getInstance(application).trackDao()
    private val userId: String? = TokenManager(application).getUserId()

    private val _uiState = MutableLiveData(ProfileStatsUiState())
    val uiState: LiveData<ProfileStatsUiState> = _uiState

    private var localStats = ProfileStats()
    private var serverStats: ProfileStats? = null
    private var pendingCount = 0
    private var refreshJob: Job? = null

    init {
        val currentUser = userId
        if (currentUser.isNullOrBlank()) {
            Log.w(TAG, "No logged-in user — showing empty stats")
        } else {
            viewModelScope.launch {
                dao.observeCompletedTrips(currentUser).collect { trips ->
                    localStats = StatsCalculator.calculate(trips)
                    pendingCount = trips.count { it.syncStatus == SyncStatus.PENDING }
                    Log.d(TAG, "Local stats: ${localStats.totalHikes} hike(s), $pendingCount pending sync")
                    publish()
                    // A hike was added or synced, so the account's numbers may have changed too
                    refreshFromApi()
                }
            }
        }
    }

    /** Fetches the account's stats from the API. Safe to call often; only the latest call runs. */
    fun refreshFromApi() {
        if (userId.isNullOrBlank()) return

        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            try {
                val response = RetrofitClient.hikesApi.getMyStats()
                if (response.isSuccessful) {
                    serverStats = response.body()?.stats
                    Log.d(TAG, "Account stats loaded: ${serverStats?.totalHikes} hike(s)")
                } else {
                    Log.w(TAG, "Stats request failed (HTTP ${response.code()}) — showing phone stats")
                }
            } catch (e: CancellationException) {
                throw e // a newer refresh replaced this one; let it cancel normally
            } catch (e: IOException) {
                Log.d(TAG, "Offline — showing stats from this phone")
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error loading stats", e)
            }
            publish()
        }
    }

    private fun publish() {
        val account = serverStats
        _uiState.value = if (account != null) {
            ProfileStatsUiState(account, StatsSource.ACCOUNT, pendingCount)
        } else {
            ProfileStatsUiState(localStats, StatsSource.PHONE, pendingCount)
        }
    }
}