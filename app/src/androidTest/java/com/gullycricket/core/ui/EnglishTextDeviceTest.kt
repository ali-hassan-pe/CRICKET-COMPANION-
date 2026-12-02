package com.gullycricket.core.ui

import android.content.Context
import android.content.res.Configuration
import android.view.View
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gullycricket.R
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On a phone in any language, the app's text follows English rules (plural forms, the digits
 * 0–9) and keeps the phone's reading direction. Android's own resources on this device are used,
 * so these are the rules users really get.
 */
@RunWith(AndroidJUnit4::class)
class EnglishTextDeviceTest {

    private val app: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun phoneIn(languageTag: String): Context {
        val configuration = Configuration(app.resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(languageTag))
        return app.createConfigurationContext(configuration)
    }

    private fun Context.runs(count: Int): String =
        resources.getQuantityString(R.plurals.scorepad_runs, count, count)

    @Test
    fun onAHindiPhone_noRunsReadsRuns() {
        val hindi = phoneIn("hi-IN")

        // Hindi's plural rules treat 0 like 1, which is what the app showed before.
        assertEquals("0 run", hindi.runs(0))
        assertEquals("0 runs", hindi.withEnglishText().runs(0))
        assertEquals("1 run", hindi.withEnglishText().runs(1))
    }

    @Test
    fun onAMarathiPhone_numbersUseTheDigitsZeroToNine() {
        val marathi = phoneIn("mr-IN").withEnglishText()

        assertEquals("4.2", marathi.getString(R.string.scorepad_overs, 4, 2))
    }

    @Test
    fun onAnUrduPhone_screensStillReadRightToLeft() {
        val urdu = phoneIn("ur-PK").withEnglishText().resources.configuration

        assertEquals(View.LAYOUT_DIRECTION_RTL, urdu.layoutDirection)
        assertEquals("en-PK", urdu.locales[0].toLanguageTag())
    }

    @Test
    fun onAnEnglishPhone_nothingChanges() {
        val british = phoneIn("en-GB")

        assertEquals(british, british.withEnglishText())
    }
}
