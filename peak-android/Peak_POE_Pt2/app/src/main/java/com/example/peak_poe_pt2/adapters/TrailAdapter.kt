package com.example.peak_poe_pt2

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.peak_poe_pt2.databinding.ItemTrailCardBinding
import com.example.peak_poe_pt2.network.Trail
import com.bumptech.glide.Glide

class TrailAdapter(
    //code attribution
    //this method was taken from
    //https://developer.android.com/reference/androidx/recyclerview/widget/ListAdapter
    private val onBookmarkClick: (Trail) -> Unit
) : ListAdapter<Trail, TrailAdapter.TrailViewHolder>(TrailDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrailViewHolder {
        val binding = ItemTrailCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return TrailViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TrailViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class TrailViewHolder(private val binding: ItemTrailCardBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(trail: Trail) {
            binding.tvTrailName.text = trail.name
            binding.tvTrailRegion.text = trail.region
            // The API sends English difficulty values; show them in the chosen language
            binding.tvDifficultyBadge.text = difficultyLabel(binding.root.context, trail.difficulty)

            // Reads the CURRENT saved preference every bind, so scrolling the
            // list right after changing units in Settings shows the new
            // unit immediately — no app restart needed.
            val unitSystem = SettingsManager(binding.root.context).getUnitSystem()
            binding.tvDistance.text = UnitFormatter.formatDistance(trail.distanceKm, unitSystem)
            binding.tvElevation.text = UnitFormatter.formatElevation(binding.root.context, trail.elevationGainM, unitSystem)

            binding.tvExtra.text = trail.distanceFromUserKm?.let {
                binding.root.context.getString(R.string.trail_distance_away, "%.1f".format(it))
            } ?: "\u2605 ${trail.popularity}"

            loadMapTile(trail.latitude, trail.longitude)

            binding.btnBookmark.setImageResource(R.drawable.ic_bookmark_vector)
            binding.btnBookmark.setColorFilter(
                androidx.core.content.ContextCompat.getColor(
                    binding.root.context,
                    if (trail.isBookmarked) R.color.peak_orange else R.color.peak_text_secondary
                )
            )

            binding.btnBookmark.setOnClickListener {
                onBookmarkClick(trail)
            }
        }


        //code attribution
        //this method was taken from
        //OpenStreetMap Wiki
        //https://wiki.openstreetmap.org/wiki/Slippy_map_tilenames
        private fun loadMapTile(lat: Double, lon: Double) {
            val zoom = 12
            val n = Math.pow(2.0, zoom.toDouble())
            val xtile = ((lon + 180.0) / 360.0 * n).toInt()
            val latRad = Math.toRadians(lat)
            val ytile =
                ((1.0 - Math.log(Math.tan(latRad) + 1.0 / Math.cos(latRad)) / Math.PI) / 2.0 * n).toInt()

            val tileUrl = "https://tile.openstreetmap.org/$zoom/$xtile/$ytile.png"

            //code attribution
            //this method was taken from
            //OpenStreetMap
            //https://operations.osmfoundation.org/policies/tiles/
            val glideUrl = com.bumptech.glide.load.model.GlideUrl(
                tileUrl,
                com.bumptech.glide.load.model.LazyHeaders.Builder()
                    .addHeader("User-Agent", "PeakApp-POE/1.0 (student project)")
                    .build()
            )

            Glide.with(binding.ivTrailMap.context)
                .load(glideUrl)
                .centerCrop()
                .into(binding.ivTrailMap)
        }
    }
}

class TrailDiffCallback : DiffUtil.ItemCallback<Trail>() {
    override fun areItemsTheSame(oldItem: Trail, newItem: Trail) =
        oldItem.trailId == newItem.trailId

    override fun areContentsTheSame(oldItem: Trail, newItem: Trail) =
        oldItem == newItem
}

/**
 * The API sends difficulty in English ("Easy", "Moderate", "Hard"); this shows it in the
 * app's chosen language. Anything unexpected is shown as-is.
 */
private fun difficultyLabel(context: android.content.Context, difficulty: String): String =
    when (difficulty.lowercase()) {
        "easy" -> context.getString(R.string.difficulty_easy)
        "moderate" -> context.getString(R.string.difficulty_moderate)
        "hard" -> context.getString(R.string.difficulty_hard)
        else -> difficulty
    }