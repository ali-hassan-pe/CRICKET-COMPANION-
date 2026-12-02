package com.gullycricket.core.ui

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

/** The app's text follows English rules on any phone, keeping the phone's region. */
class EnglishTextTest {

    @Test
    fun `the phone's region is kept with English`() {
        assertEquals("en-IN", englishLocale(Locale.forLanguageTag("hi-IN")).toLanguageTag())
        assertEquals("en-PK", englishLocale(Locale.forLanguageTag("ur-PK")).toLanguageTag())
        assertEquals("en-GB", englishLocale(Locale.UK).toLanguageTag())
    }

    @Test
    fun `a phone language with no region gets plain English`() {
        assertEquals(Locale.ENGLISH, englishLocale(Locale.forLanguageTag("ar")))
    }

    @Test
    fun `numbers always use the digits 0 to 9`() {
        val marathi = Locale.forLanguageTag("mr-IN")

        assertEquals("42", String.format(englishLocale(marathi), "%d", 42))
    }
}
