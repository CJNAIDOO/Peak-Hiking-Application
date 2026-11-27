package com.example.peak_poe_pt2

import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Login and Register screens: input validation shown to the user. */
@RunWith(AndroidJUnit4::class)
class AuthScreensUiTest {

    @Before
    fun setUp() {
        UiTestSupport.prepare()
        // These screens send logged-in users straight to Home, so start logged out
        UiTestSupport.logOut()
    }

    @Test
    fun login_withEmptyFields_showsRequiredMessage() {
        UiTestSupport.launchWithTestNav(R.id.loginFragment) { LoginFragment() }.onFragment { f ->
            f.requireView().findViewById<Button>(R.id.btnLogin).performClick()
            UiTestSupport.idle()

            val error = f.requireView().findViewById<TextView>(R.id.tvError)
            assertEquals(View.VISIBLE, error.visibility)
            assertEquals(f.getString(R.string.error_email_password_required), error.text.toString())
        }
    }

    @Test
    fun login_withEmailButNoPassword_showsRequiredMessage() {
        UiTestSupport.launchWithTestNav(R.id.loginFragment) { LoginFragment() }.onFragment { f ->
            f.requireView().findViewById<EditText>(R.id.etEmail).setText("hiker@test.local")
            f.requireView().findViewById<Button>(R.id.btnLogin).performClick()
            UiTestSupport.idle()

            val error = f.requireView().findViewById<TextView>(R.id.tvError)
            assertEquals(View.VISIBLE, error.visibility)
            assertEquals(f.getString(R.string.error_email_password_required), error.text.toString())
        }
    }

    @Test
    fun register_withEmptyFields_showsAllFieldsRequired() {
        UiTestSupport.launchWithTestNav(R.id.registerFragment) { RegisterFragment() }.onFragment { f ->
            f.requireView().findViewById<Button>(R.id.btnRegister).performClick()
            UiTestSupport.idle()

            val error = f.requireView().findViewById<TextView>(R.id.tvError)
            assertEquals(View.VISIBLE, error.visibility)
            assertEquals(f.getString(R.string.error_all_fields_required), error.text.toString())
        }
    }
}