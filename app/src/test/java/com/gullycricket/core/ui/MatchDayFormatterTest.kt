package com.gullycricket.core.ui

import com.gullycricket.R
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** HIS-02: "Today, 4:45 PM", "Yesterday, ..." or the full date, in the phone's zone. */
class MatchDayFormatterTest {

    /** 26 November 2026, 16:45 UTC: "now" in every test. */
    private val now = 1_795_711_500_000L
    private val hour = 3_600_000L

    private fun formatter(zone: String = "UTC") =
        LocalMatchDayFormatter({ Locale.US }, { TimeZone.getTimeZone(zone) })

    /** The resource used, and the time or date it was given. */
    private fun UiText.parts(): Pair<Int?, String> = when (this) {
        is UiText.StringResource -> id to args.single().toString()
        is UiText.Dynamic -> null to value
        is UiText.PluralResource -> id to args.single().toString()
    }

    @Test
    fun `a match that finished earlier today says Today and the time`() {
        val (id, time) = formatter().format(now - 6 * hour, now).parts()

        assertEquals(R.string.history_today_at, id)
        assertTrue(time, time.startsWith("10:45"))
        assertTrue(time, time.endsWith("AM"))
    }

    @Test
    fun `a match that finished the day before says Yesterday and the time`() {
        val (id, time) = formatter().format(now - 20 * hour, now).parts()

        assertEquals(R.string.history_yesterday_at, id)
        assertTrue(time, time.startsWith("8:45"))
        assertTrue(time, time.endsWith("PM"))
    }

    @Test
    fun `an older match shows its full date and time`() {
        val nineDaysAgo = now - 9 * 24 * hour + 57 * 60_000L

        val (id, text) = formatter().format(nineDaysAgo, now).parts()

        assertEquals(null, id)
        assertTrue(text, text.contains("Nov 17, 2026"))
        assertTrue(text, text.contains("5:42"))
    }

    @Test
    fun `days are counted in the phone's time zone`() {
        // 25 November, 20:45 UTC is already 26 November, 01:45 in Karachi.
        val finished = now - 20 * hour

        val utc = formatter("UTC").format(finished, now).parts()
        val karachi = formatter("Asia/Karachi").format(finished, now).parts()

        assertEquals(R.string.history_yesterday_at, utc.first)
        assertEquals(R.string.history_today_at, karachi.first)
        assertTrue(karachi.second, karachi.second.startsWith("1:45"))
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

        assertEquals(null, id)
        assertTrue(text, text.contains("Nov 28, 2026"))
    }

    @Test
    fun `the default formatter uses the phone's own settings`() {
        val (id, _) = LocalMatchDayFormatter().format(now, now).parts()

        assertEquals(R.string.history_today_at, id)
    }
}
