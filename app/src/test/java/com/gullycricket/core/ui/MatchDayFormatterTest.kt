package com.gullycricket.core.ui

import com.gullycricket.R
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** HIS-02: "Today, 4:45 PM", "Yesterday, ..." or the full date, in the phone's zone and clock. */
class MatchDayFormatterTest {

    /** 26 November 2026, 16:45 UTC: "now" in every test. */
    private val now = 1_795_711_500_000L
    private val hour = 3_600_000L

    private fun formatter(
        zone: String = "UTC",
        locale: Locale = Locale.US,
        is24Hour: Boolean = false
    ) = LocalMatchDayFormatter({ locale }, { TimeZone.getTimeZone(zone) }, { is24Hour })

    /** The resource used, and the time or date and time it was given. */
    private fun UiText.parts(): Pair<Int?, String> = when (this) {
        is UiText.StringResource -> id to args.joinToString(", ")
        is UiText.Dynamic -> null to value
        is UiText.PluralResource -> id to args.joinToString(", ")
    }

    @Test
    fun `a match that finished earlier today says Today and the time`() {
        val (id, time) = formatter().format(now - 6 * hour, now).parts()

        assertEquals(R.string.history_today_at, id)
        assertEquals("10:45 AM", time)
    }

    @Test
    fun `a match that finished the day before says Yesterday and the time`() {
        val (id, time) = formatter().format(now - 20 * hour, now).parts()

        assertEquals(R.string.history_yesterday_at, id)
        assertEquals("8:45 PM", time)
    }

    @Test
    fun `an older match shows its full date and time`() {
        val nineDaysAgo = now - 9 * 24 * hour + 57 * 60_000L

        val (id, text) = formatter().format(nineDaysAgo, now).parts()

        assertEquals(R.string.match_date_time, id)
        assertEquals("Nov 17, 2026, 5:42 PM", text)
    }

    @Test
    fun `a phone on the 24-hour clock gets 24-hour times`() {
        val (_, today) = formatter(is24Hour = true).format(now - 6 * hour, now).parts()
        val (_, older) = formatter(is24Hour = true).format(now - 9 * 24 * hour, now).parts()

        assertEquals("10:45", today)
        assertEquals("Nov 17, 2026, 16:45", older)
    }

    @Test
    fun `dates are written the region's way`() {
        val nineDaysAgo = now - 9 * 24 * hour + 57 * 60_000L

        val (_, british) = formatter(locale = Locale.UK).format(nineDaysAgo, now).parts()

        assertTrue(british, british.startsWith("17 Nov 2026"))
    }

    @Test
    fun `days are counted in the phone's time zone`() {
        // 25 November, 20:45 UTC is already 26 November, 01:45 in Karachi.
        val finished = now - 20 * hour

        val utc = formatter("UTC").format(finished, now).parts()
        val karachi = formatter("Asia/Karachi").format(finished, now).parts()

        assertEquals(R.string.history_yesterday_at, utc.first)
        assertEquals(R.string.history_today_at, karachi.first)
        assertEquals("1:45 AM", karachi.second)
    }

    @Test
    fun `just before midnight was yesterday a few minutes later`() {
        val midnight = now + 7 * hour + 15 * 60_000L
        val tenToMidnight = midnight - 10 * 60_000L

        val (id, _) = formatter().format(tenToMidnight, midnight + 10 * 60_000L).parts()

        assertEquals(R.string.history_yesterday_at, id)
    }

    @Test
    fun `a time after now, from a clock moved back, shows the full date`() {
        val (id, text) = formatter().format(now + 48 * hour, now).parts()

        assertEquals(R.string.match_date_time, id)
        assertTrue(text, text.startsWith("Nov 28, 2026"))
    }
}
