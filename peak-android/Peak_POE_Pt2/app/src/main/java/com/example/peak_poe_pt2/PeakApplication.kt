package com.example.peak_poe_pt2

import android.app.Application
import android.content.Context

class PeakApplication : Application() {

    companion object {
        //applicationContext is safe to hold statically
        //it lives as long as the app process itself, so there's no memory leak risk
        //here the way there would be holding an Activity or Fragment reference.
        lateinit var appContext: Context
            private set
    }

    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        SettingsManager(this).applyTheme(SettingsManager(this).getThemeOption())

        // Notification channels for milestones, recap reminders and sync updates
        PeakNotifier.createChannels(this)
    }
}