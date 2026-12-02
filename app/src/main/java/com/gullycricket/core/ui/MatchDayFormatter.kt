package com.gullycricket.core.ui

import android.content.Context
import android.text.format.DateFormat as SystemDateFormat
import com.gullycricket.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.collections.immutable.persistentListOf

/**
 * Says when a match finished the way people say it: "Today, 4:45 PM", "Yesterday, 6:10 PM" or
 * "Nov 17, 2026, 5:42 PM" (spec, Date formatter). English as the region writes dates
 * ([englishLocale]), in the phone's time zone, on its 12- or 24-hour clock. An interface so tests
 * can fix all three; ViewModels format with it, never composables.
 */
fun interface MatchDayFormatter {
    /** When [epochMillis] was, seen from [nowMillis]. */
    fun format(epochMillis: Long, nowMillis: Long): UiText
}

/**
 * Reads the phone's settings each time, so a change in Settings shows at once. Days are calendar
 * days in the phone's zone: a match at 11:50 PM was "Yesterday" ten minutes later.
 */
class LocalMatchDayFormatter(
    private val locale: () -> Locale,
    private val timeZone: () -> TimeZone,
    private val is24Hour: () -> Boolean
) : MatchDayFormatter {

    @Inject
    constructor(@ApplicationContext context: Context) : this(
        locale = { englishLocale() },
        timeZone = { TimeZone.getDefault() },
        is24Hour = { SystemDateFormat.is24HourFormat(context) }
    )

    override fun format(epochMillis: Long, nowMillis: Long): UiText {
        val locale = locale()
        val zone = timeZone()
        val is24Hour = is24Hour()
        return when (dayOf(nowMillis, zone) - dayOf(epochMillis, zone)) {
            TODAY -> UiText.StringResource(
                R.string.history_today_at,
                persistentListOf(clockTime(epochMillis, locale, zone, is24Hour))
            )

            YESTERDAY -> UiText.StringResource(
                R.string.history_yesterday_at,
                persistentListOf(clockTime(epochMillis, locale, zone, is24Hour))
            )

            // Earlier, or "later" when the phone's clock was moved back: the full date.
            else -> dateAndTime(epochMillis, locale, zone, is24Hour)
        }
    }

    /** The calendar day [epochMillis] falls on in [zone], counted from 1 January 1970. */
    private fun dayOf(epochMillis: Long, zone: TimeZone): Long =
        Math.floorDiv(epochMillis + zone.getOffset(epochMillis), MILLIS_PER_DAY)

    private companion object {
        val MILLIS_PER_DAY = TimeUnit.DAYS.toMillis(1)
        const val TODAY = 0L
        const val YESTERDAY = 1L
    }
}
