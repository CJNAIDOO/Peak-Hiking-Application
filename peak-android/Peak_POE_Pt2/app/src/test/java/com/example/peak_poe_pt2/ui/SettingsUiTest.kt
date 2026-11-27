package com.example.peak_poe_pt2

import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.testing.launchFragmentInContainer
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowDialog

/** Settings: the Language card (Part 3, multi-language). */
@RunWith(AndroidJUnit4::class)
class SettingsUiTest {

    @Before
    fun setUp() {
        UiTestSupport.prepare()
        UiTestSupport.logIn()
    }

    @Test
    fun languageCard_showsPhoneDefaultUntilALanguageIsChosen() {
        launchFragmentInContainer<SettingsFragment>(themeResId = R.style.Theme_Peak_POE_Pt2).onFragment { f ->
            val current = f.requireView().findViewById<TextView>(R.id.tvCurrentLanguage)
            assertEquals(f.getString(R.string.settings_language_system), current.text.toString())
        }
    }

    @Test
    fun tappingLanguageCard_offersAllFourOptionsInTheirOwnNames() {
        launchFragmentInContainer<SettingsFragment>(themeResId = R.style.Theme_Peak_POE_Pt2).onFragment { f ->
            f.requireView().findViewById<View>(R.id.cardLanguage).performClick()
            UiTestSupport.idle()

            val dialog = ShadowDialog.getLatestDialog() as AlertDialog
            val options = dialog.listView.adapter
            assertEquals(4, options.count)
            assertEquals(f.getString(R.string.settings_language_system), options.getItem(0).toString())
            assertEquals("English", options.getItem(1).toString())
            assertEquals("isiZulu", options.getItem(2).toString())
            assertEquals("isiXhosa", options.getItem(3).toString())
        }
    }
}
