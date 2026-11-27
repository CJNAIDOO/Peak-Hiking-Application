package com.example.peak_poe_pt2

import android.content.Context
import androidx.annotation.StringRes

/**
 * A message that a ViewModel wants shown on screen, kept as a string RESOURCE (plus any
 * format arguments) instead of ready-made text.
 *
 * Why (Part 3, multi-language): ViewModels outlive a language change, and on Android 12 and
 * below the per-app language only applies to Activity/Fragment contexts. Resolving the text
 * in the Fragment with resolve(requireContext()) means messages always appear in the
 * language the user picked in Settings.
 */
data class UiText(
    @StringRes val resId: Int,
    val args: List<Any> = emptyList()
) {
    fun resolve(context: Context): String =
        if (args.isEmpty()) context.getString(resId) else context.getString(resId, *args.toTypedArray())
}
