package com.example.peak_poe_pt2

import android.widget.Button
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Multi-language (Part 3): the Register screen, including its validation message, is shown
 * in isiXhosa and isiZulu when the phone/app language is set to them.
 *
 * Compares against the English text rather than hard-coding the translation, so improving a
 * translation later doesn't break the test; it only fails if English leaks through.
 */
@RunWith(AndroidJUnit4::class)
class LanguageUiTest {

    @Before
    fun setUp() {
        UiTestSupport.prepare()
        // These screens send logged-in users straight to Home, so start logged out
        UiTestSupport.logOut()
    }

    private fun assertRegisterScreenIsTranslated() {
        UiTestSupport.launchWithTestNav(R.id.registerFragment) { RegisterFragment() }.onFragment { f ->
            val button = f.requireView().findViewById<Button>(R.id.btnRegister)
            assertNotEquals("Create account", button.text.toString())
            assertEquals(f.getString(R.string.register_create_account), button.text.toString())

            button.performClick()
            UiTestSupport.idle()
            val error = f.requireView().findViewById<TextView>(R.id.tvError).text.toString()
            assertNotEquals("All fields are required", error)
            assertEquals(f.getString(R.string.error_all_fields_required), error)
        }
    }

    @Test
    @Config(qualifiers = "xh")
    fun registerScreen_isInIsiXhosa() = assertRegisterScreenIsTranslated()

    @Test
    @Config(qualifiers = "zu")
    fun registerScreen_isInIsiZulu() = assertRegisterScreenIsTranslated()
}