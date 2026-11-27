package com.example.peak_poe_pt2

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.peak_poe_pt2.network.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class RecapScreenState(
    val loading: Boolean = true,
    val notFound: Boolean = false,
    val trip: TripEntity? = null,
    val route: List<Pair<Double, Double>> = emptyList(),
    val savedRecap: HikeRecapEntity? = null
)

/**
 * Hike Recap screen (Part 3). Loads one trip, its GPS route and any saved recap from Room,
 * and saves the user's title, rating, notes and photo. Everything is local, so it works offline.
 *
 * The SavedStateHandle carries the tripId nav argument, and keeps a newly picked photo
 * across rotation or a language change before the user taps Save.
 */
class HikeRecapViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "HikeRecapViewModel"
        private const val KEY_PENDING_PHOTO = "pending_photo_path"
    }

    val tripId: Long = savedState.get<Long>(HikeRecapFragment.ARG_TRIP_ID) ?: -1L

    private val database = PeakDatabase.getInstance(application)

    private val _state = MutableLiveData(RecapScreenState())
    val state: LiveData<RecapScreenState> = _state

    /** One-off results for the screen to show as a message: saved, or the photo failed. */
    private val _message = MutableLiveData<Int?>()
    val message: LiveData<Int?> = _message

    /** A photo picked in this visit but not saved yet. */
    var pendingPhotoPath: String?
        get() = savedState[KEY_PENDING_PHOTO]
        private set(value) {
            savedState[KEY_PENDING_PHOTO] = value
        }

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val userId = TokenManager(getApplication()).getUserId()
            val trip = database.trackDao().getTrip(tripId)

            // Only the owner of a hike may open its recap
            if (trip == null || trip.userId != userId) {
                Log.w(TAG, "Trip $tripId not found for this user")
                _state.value = RecapScreenState(loading = false, notFound = true)
                return@launch
            }

            val route = database.trackDao().getTrackPointsForTrip(tripId).map { it.latitude to it.longitude }
            val recap = database.hikeRecapDao().getRecap(tripId)
            Log.d(TAG, "Loaded trip $tripId: ${route.size} points, recap=${recap != null}")

            _state.value = RecapScreenState(loading = false, trip = trip, route = route, savedRecap = recap)

            // Opened straight from the summary dialog: the trip may still be finishing.
            // Watching it means the final distance and time appear as soon as they're written.
            database.trackDao().observeTrip(tripId).collect { latest ->
                if (latest != null) _state.value = _state.value?.copy(trip = latest)
            }
        }
    }

    // Code Attribution
    // Copying a picked image to app storage was adapted from the official Android Developer documentation
    // Link: https://developer.android.com/training/data-storage/shared/photopicker
    // Google / Android Open Source Project
    /** Copies the picked photo into private app storage, so it survives being deleted from the gallery. */
    fun onPhotoPicked(uri: Uri, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                try {
                    val folder = File(getApplication<Application>().filesDir, "recaps").apply { mkdirs() }
                    // New name each time, so image caching never shows the old photo
                    val file = File(folder, "recap_${tripId}_${System.currentTimeMillis()}.jpg")
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    } ?: return@withContext null
                    file.absolutePath
                } catch (e: Exception) {
                    Log.e(TAG, "Could not copy picked photo", e)
                    null
                }
            }

            if (path == null) {
                _message.value = R.string.recap_photo_failed
                return@launch
            }
            // Picked twice without saving: the first copy is no longer needed
            discardPendingPhoto()
            pendingPhotoPath = path
            onReady(path)
        }
    }

    /** The photo to show: a newly picked one, otherwise the saved one. */
    fun currentPhotoPath(): String? = pendingPhotoPath ?: _state.value?.savedRecap?.photoPath

    fun save(title: String, notes: String, rating: Int) {
        val clean = RecapRules.clean(title, notes, rating)
        val previousPhoto = _state.value?.savedRecap?.photoPath
        val photo = currentPhotoPath()

        viewModelScope.launch {
            val recap = HikeRecapEntity(
                tripId = tripId,
                title = clean.title,
                notes = clean.notes,
                rating = clean.rating,
                photoPath = photo
            )
            database.hikeRecapDao().upsert(recap)

            // A replaced photo is deleted, so old copies don't pile up in storage
            if (previousPhoto != null && previousPhoto != photo) {
                withContext(Dispatchers.IO) { File(previousPhoto).delete() }
            }

            pendingPhotoPath = null
            _state.value = _state.value?.copy(savedRecap = recap)
            _message.value = R.string.recap_saved
            Log.i(TAG, "Recap saved for trip $tripId (rating=${clean.rating}, photo=${photo != null})")
        }
    }

    fun messageShown() {
        _message.value = null
    }

    private fun discardPendingPhoto() {
        pendingPhotoPath?.let { File(it).delete() }
    }

    override fun onCleared() {
        // Left without saving: the unsaved photo copy isn't needed
        discardPendingPhoto()
        super.onCleared()
    }
}