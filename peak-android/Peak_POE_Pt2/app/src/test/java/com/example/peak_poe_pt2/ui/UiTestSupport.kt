package com.example.peak_poe_pt2

import android.content.Context
import android.os.Looper
import androidx.fragment.app.Fragment
import androidx.fragment.app.testing.FragmentScenario
import androidx.fragment.app.testing.launchFragmentInContainer
import androidx.navigation.Navigation
import androidx.navigation.testing.TestNavHostController
import androidx.test.core.app.ApplicationProvider
import com.example.peak_poe_pt2.network.TokenManager
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.robolectric.Shadows.shadowOf

// Code Attribution
// Fragment tests with Robolectric were adapted from the official Android Developer documentation
// Link: https://developer.android.com/guide/fragments/test
// Link: https://developer.android.com/training/testing/local-tests/robolectric
// Google / Android Open Source Project
/**
 * Shared setup for the front-end (UI) tests (Part 3).
 *
 * The tests run with Robolectric: real screens are created and inflated on the JVM, so they
 * run in GitHub Actions' existing testDebugUnitTest step without an emulator.
 */
object UiTestSupport {

    val context: Context get() = ApplicationProvider.getApplicationContext()

    /**
     * AuthViewModel calls FirebaseAuth.getInstance(), which needs a FirebaseApp. On a phone,
     * Firebase starts itself; under Robolectric it doesn't, so a local, offline-only app is
     * created with dummy options. No network calls are made.
     */
    fun prepare() {
        resetDatabaseSingleton()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("1:000000000000:android:0000000000000000")
                    .setApiKey("test-api-key")
                    .setProjectId("peak-ui-tests")
                    .build()
            )
        }
    }

    /**
     * Robolectric gives every test a fresh app and fresh files, but PeakDatabase keeps its
     * instance in a static field. Clearing it makes each test open its own new database
     * instead of one whose file was deleted after the previous test.
     */
    private fun resetDatabaseSingleton() {
        PeakDatabase::class.java
            .getDeclaredField("INSTANCE")
            .apply { isAccessible = true }
            .set(null, null)
    }

    /**
     * Pretends a user is logged in, so screens that need an account don't redirect.
     * Writes the same keys as TokenManager.saveSession, but with commit() so the values are
     * definitely saved before the screen under test opens (saveSession uses apply()).
     */
    fun logIn(userId: String = "ui-test-user", name: String = "Test Hiker") {
        context.getSharedPreferences("peak_auth", Context.MODE_PRIVATE).edit()
            .putString("jwt_token", "ui-test-token")
            .putString("user_id", userId)
            .putString("user_email", "hiker@test.local")
            .putString("user_display_name", name)
            .commit()
    }

    /**
     * Makes sure nobody is logged in. Saved logins can carry over from an earlier test, and the
     * Login/Register screens jump straight to Home when someone is logged in, so tests of those
     * screens must start logged out.
     */
    fun logOut() {
        context.getSharedPreferences("peak_auth", Context.MODE_PRIVATE).edit().clear().commit()
    }

    fun isLoggedIn(): Boolean = TokenManager(context).isLoggedIn()

    /**
     * Opens one screen on its own, with Google's test navigation controller attached.
     *
     * Login, Register and Profile all navigate by themselves depending on whether someone is
     * logged in (to Home, or back to Welcome). Tested on their own there is no app navigation,
     * so that would crash. With the test controller, those jumps happen harmlessly and the
     * test still checks what is on the screen.
     *
     * @param destinationId the screen's id in nav_graph, so its own navigation actions work.
     */
    inline fun <reified F : Fragment> launchWithTestNav(
        destinationId: Int? = null,
        crossinline create: () -> F
    ): FragmentScenario<F> =
        launchFragmentInContainer(themeResId = R.style.Theme_Peak_POE_Pt2) {
            create().also { fragment ->
                fragment.viewLifecycleOwnerLiveData.observeForever { owner ->
                    if (owner != null) {
                        val navController = TestNavHostController(context)
                        navController.setGraph(R.navigation.nav_graph)
                        destinationId?.let { navController.setCurrentDestination(it) }
                        // Profile looks the controller up by this id, the others through the view
                        fragment.requireView().id = R.id.nav_host_fragment
                        Navigation.setViewNavController(fragment.requireView(), navController)
                    }
                }
            }
        }

    /** Runs anything posted to the main thread (clicks, LiveData updates, dialogs). */
    fun idle() = shadowOf(Looper.getMainLooper()).idle()
}