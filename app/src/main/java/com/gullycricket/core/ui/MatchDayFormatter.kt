package com.gullycricket.core.ui

import com.gullycricket.R
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.collections.immutable.persistentListOf

/**
 * Says when a match finished the way people say it: "Today, 4:45 PM", "Yesterday, 6:10 PM" or
 * "Nov 17, 2026, 5:42 PM", in the phone's language and time zone (spec, Date formatter). An
 * interface so tests can fix the language and zone; ViewModels format with it, never composables.
 */
fun interface MatchDayFormatter {
    /** When [epochMillis] was, seen from [nowMillis]. */
    fun format(epochMillis: Long, nowMillis: Long): UiText
}

/**
 * Reads the phone's language and time zone each time, so a change in Settings shows at once. Days
 * are calendar days in that zone: a match at 11:50 PM was "Yesterday" ten minutes later.
 */
class LocalMatchDayFormatter(
    private val locale: () -> Locale,
    private val timeZone: () -> TimeZone
) : MatchDayFormatter {

    @Inject
    constructor() : this({ Locale.getDefault() }, { TimeZone.getDefault() })

    override fun format(epochMillis: Long, nowMillis: Long): UiText {
        val locale = locale()
        val zone = timeZone()
        return when (dayOf(nowMillis, zone) - dayOf(epochMillis, zone)) {
            TODAY -> UiText.StringResource(
                R.string.history_today_at,
                persistentListOf(time(epochMillis, locale, zone))
            )

            YESTERDAY -> UiText.StringResource(
                R.string.history_yesterday_at,
                persistentListOf(time(epochMillis, locale, zone))
            )

            // Earlier, or "later" when the phone's clock was moved back: the full date.
            else -> UiText.Dynamic(dateAndTime(epochMillis, locale, zone))
        }
    }

    /** The calendar day [epochMillis] falls on in [zone], counted from 1 January 1970. */
    private fun dayOf(epochMillis: Long, zone: TimeZone): Long =
        Math.floorDiv(epochMillis + zone.getOffset(epochMillis), MILLIS_PER_DAY)

    private fun time(epochMillis: Long, locale: Locale, zone: TimeZone): String {
        val format = DateFormat.getTimeInstance(DateFormat.SHORT, locale)
        format.timeZone = zone
        return format.format(Date(epochMillis))
    }

    private fun dateAndTime(epochMillis: Long, locale: Locale, zone: TimeZone): String {
        val format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
        format.timeZone = zone
        return format.format(Date(epochMillis))
    }

    private companion object {
        val MILLIS_PER_DAY = TimeUnit.DAYS.toMillis(1)
        const val TODAY = 0L
        const val YESTERDAY = 1L
    }
}
