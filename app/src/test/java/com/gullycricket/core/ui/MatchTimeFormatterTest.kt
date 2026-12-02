package com.gullycricket.core.ui

import com.gullycricket.R
import java.util.Locale
import java.util.TimeZone
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Summary's finish time follows the phone's region, time zone and clock. */
class MatchTimeFormatterTest {

    /** 26 November 2026, 16:45 UTC. */
    private val time = 1_795_711_500_000L

    private fun formatter(zone: String = "UTC", is24Hour: Boolean = false) =
        LocalMatchTimeFormatter({ Locale.US }, { TimeZone.getTimeZone(zone) }, { is24Hour })

    @Test
    fun `the time shows the date and the time of day`() {
        assertEquals(
            UiText.StringResource(
                R.string.match_date_time,
                persistentListOf("Nov 26, 2026", "4:45 PM")
            ),
            formatter().format(time)
        )
    }

    @Test
    fun `the time is shown in the phone's time zone`() {
        val karachi = formatter("Asia/Karachi").format(time) as UiText.StringResource

        assertEquals(persistentListOf("Nov 26, 2026", "9:45 PM"), karachi.args)
    }

    @Test
    fun `a phone on the 24-hour clock gets a 24-hour time`() {
        val text = formatter(is24Hour = true).format(time) as UiText.StringResource

        assertEquals(persistentListOf("Nov 26, 2026", "16:45"), text.args)
    }
}
