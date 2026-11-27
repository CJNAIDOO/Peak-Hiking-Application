package com.example.peak_poe_pt2

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/** Languages the app is translated into (Part 3, multi-language). SYSTEM = follow the phone. */
enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    ENGLISH("en"),
    ZULU("zu"),
    XHOSA("xh")
}

// Code Attribution
// Per-app language preferences were adapted from the official Android Developer documentation
// Link: https://developer.android.com/guide/topics/resources/app-languages
// Google / Android Open Source Project
/**
 * Switches the app's language without changing the phone's language.
 *
 * Uses AppCompat's per-app locales, which works back to Android 7 (minSdk 24). The choice is
 * saved automatically (autoStoreLocales in the manifest) and restored on every launch.
 */
object LocaleHelper {

    private const val TAG = "LocaleHelper"

    /** The language currently chosen in Settings. */
    fun current(): AppLanguage {
        val tags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        return AppLanguage.entries.firstOrNull { it.tag.isNotEmpty() && tags.startsWith(it.tag) }
            ?: AppLanguage.SYSTEM
    }

    /** Applies a language. AppCompat recreates the open screen so it redraws in the new language. */
    fun apply(language: AppLanguage) {
        Log.d(TAG, "Switching app language to ${language.name} (${language.tag.ifEmpty { "phone default" }})")
        val locales = if (language == AppLanguage.SYSTEM) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(language.tag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }

    /**
     * A context whose resources use the app's chosen language.
     *
     * Needed for code with no Activity, such as TrackingService's notification: on Android 12
     * and below, a Service's own resources ignore the per-app language.
     */
    fun localizedContext(context: Context): Context {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return context
        val config = Configuration(context.resources.configuration)
        config.setLocales(LocaleList.forLanguageTags(locales.toLanguageTags()))
        return context.createConfigurationContext(config)
    }
}
