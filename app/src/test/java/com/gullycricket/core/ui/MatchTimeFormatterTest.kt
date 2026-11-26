package com.gullycricket.core.ui

import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The finish time follows the phone's language and time zone (Screen 4 reuses this). */
class MatchTimeFormatterTest {

    /** 26 November 2026, 16:45 UTC. */
    private val time = 1_795_711_500_000L

    private fun formatter(zone: String) =
        LocalMatchTimeFormatter({ Locale.US }, { TimeZone.getTimeZone(zone) })

    @Test
    fun `the time shows the date and the time of day`() {
        val text = formatter("UTC").format(time)

        assertTrue(text, text.contains("Nov 26, 2026"))
        assertTrue(text, text.contains("4:45"))
        assertTrue(text, text.contains("PM"))
    }

    @Test
    fun `the time is shown in the phone's time zone`() {
        val utc = formatter("UTC").format(time)
        val karachi = formatter("Asia/Karachi").format(time)

        assertNotEquals(utc, karachi)
        assertTrue(karachi, karachi.contains("9:45"))
    }

    @Test
    fun `the default formatter uses the phone's own settings`() {
        val text = LocalMatchTimeFormatter().format(time)

        assertTrue(text, text.contains("2026"))
    }
}
