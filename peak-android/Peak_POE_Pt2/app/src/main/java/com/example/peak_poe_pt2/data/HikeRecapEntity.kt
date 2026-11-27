package com.example.peak_poe_pt2

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * The user's write-up of one finished hike (Part 3, Hike Recap feature): a title, a 1–5 star
 * rating, notes and an optional photo. One recap per trip, so tripId is the primary key.
 *
 * Stored only on the phone. The photo is copied into the app's private storage (photoPath),
 * so it survives the original being deleted from the gallery.
 */
@Entity(tableName = "hike_recaps")
data class HikeRecapEntity(
    @PrimaryKey
    val tripId: Long,
    val title: String,
    val notes: String,
    val rating: Int,
    val photoPath: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface HikeRecapDao {

    /** Insert or replace: saving a recap twice just updates it. */
    @Upsert
    suspend fun upsert(recap: HikeRecapEntity)

    @Query("SELECT * FROM hike_recaps WHERE tripId = :tripId")
    suspend fun getRecap(tripId: Long): HikeRecapEntity?

    /**
     * Recaps belonging to this user's trips, live. Joined through trips because recaps
     * have no userId of their own: a recap can only exist for a trip, and trips are user-scoped.
     */
    @Query(
        "SELECT r.* FROM hike_recaps r INNER JOIN trips t ON t.id = r.tripId " +
                "WHERE t.userId = :userId"
    )
    fun observeRecapsForUser(userId: String): Flow<List<HikeRecapEntity>>
}