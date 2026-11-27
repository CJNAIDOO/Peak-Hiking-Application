package com.example.peak_poe_pt2

import android.widget.TextView
import androidx.fragment.app.testing.launchFragment
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Profile stats card (Feature 4) and the trip summary shown when a hike stops (offline sync). */
@RunWith(AndroidJUnit4::class)
class ProfileAndSummaryUiTest {

    @Before
    fun setUp() {
        UiTestSupport.prepare()
        // A logged-in user: Profile sends logged-out users back to the Welcome screen
        UiTestSupport.logIn(userId = "brand-new-user", name = "Test Hiker")
    }

    @Test
    fun profile_forUserWithNoHikes_showsEmptyStats() {
        // Profile sends logged-out users to the Welcome screen, which needs the app's full
        // navigation. Fail with a clear message if the test login didn't take.
        assertTrue("The test user is not logged in before opening Profile", UiTestSupport.isLoggedIn())

        UiTestSupport.launchWithTestNav { ProfileFragment() }.onFragment { f ->
            val view = f.requireView()
            assertEquals("0", view.findViewById<TextView>(R.id.tvStatHikes).text.toString())
            assertEquals(
                UnitFormatter.formatPace(null, UnitSystem.METRIC),
                view.findViewById<TextView>(R.id.tvStatPace).text.toString()
            )
            assertEquals(
                f.getString(R.string.stats_none_yet),
                view.findViewById<TextView>(R.id.tvStatLongest).text.toString()
            )
        }
    }

    @Test
    fun tripSummary_showsTheHikeAndThatItWillSync() {
        val args = TripSummaryDialogFragment.newInstance(
            distanceText = "2.4 km",
            elevationText = "120 m gain",
            durationText = "35:10",
            paceText = "14'39\"/km",
            tripId = 999L // no such trip saved, so it stays "pending"
        ).arguments

        launchFragment<TripSummaryDialogFragment>(
            fragmentArgs = args,
            themeResId = R.style.Theme_Peak_POE_Pt2
        ).onFragment { f ->
            val dialog = f.requireDialog()
            assertEquals("2.4 km", dialog.findViewById<TextView>(R.id.summary_distance).text.toString())
            assertEquals("120 m gain", dialog.findViewById<TextView>(R.id.summary_elevation).text.toString())
            assertEquals("35:10", dialog.findViewById<TextView>(R.id.summary_duration).text.toString())
            assertEquals(
                f.getString(R.string.sync_status_pending),
                dialog.findViewById<TextView>(R.id.summary_sync_status).text.toString()
            )
        }
    }
}