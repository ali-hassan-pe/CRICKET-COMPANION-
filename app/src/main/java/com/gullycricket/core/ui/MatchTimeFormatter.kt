package com.gullycricket.core.ui

import android.content.Context
import android.text.format.DateFormat as SystemDateFormat
import com.gullycricket.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import kotlinx.collections.immutable.persistentListOf

/**
 * Turns the time a match finished into text: "Nov 26, 2026, 4:45 PM", in English as the region
 * writes dates ([englishLocale]), in the phone's time zone, on its 12- or 24-hour clock. An
 * interface so tests can fix all three; ViewModels format with it, never composables.
 */
fun interface MatchTimeFormatter {
    fun format(epochMillis: Long): UiText
}

/** Reads the phone's settings each time, so a change in Settings shows at once. */
class LocalMatchTimeFormatter(
    private val locale: () -> Locale,
    private val timeZone: () -> TimeZone,
    private val is24Hour: () -> Boolean
) : MatchTimeFormatter {

    @Inject
    constructor(@ApplicationContext context: Context) : this(
        locale = { englishLocale() },
        timeZone = { TimeZone.getDefault() },
        is24Hour = { SystemDateFormat.is24HourFormat(context) }
    )

    override fun format(epochMillis: Long): UiText =
        dateAndTime(epochMillis, locale(), timeZone(), is24Hour())
}

/** "Nov 17, 2026, 5:42 PM" (or "17 Nov 2026, 17:42"), from the parts below. */
internal fun dateAndTime(
    epochMillis: Long,
    locale: Locale,
    zone: TimeZone,
    is24Hour: Boolean
): UiText = UiText.StringResource(
    R.string.match_date_time,
    persistentListOf(
        calendarDate(epochMillis, locale, zone),
        clockTime(epochMillis, locale, zone, is24Hour)
    )
)

/** "Nov 17, 2026", or "17 Nov 2026": the way the region writes a date. */
internal fun calendarDate(epochMillis: Long, locale: Locale, zone: TimeZone): String {
    val format = DateFormat.getDateInstance(DateFormat.MEDIUM, locale)
    format.timeZone = zone
    return format.format(Date(epochMillis))
}

/** "4:45 PM", or "16:45" when the phone uses the 24-hour clock. */
internal fun clockTime(
    epochMillis: Long,
    locale: Locale,
    zone: TimeZone,
    is24Hour: Boolean
): String {
    val format = SimpleDateFormat(if (is24Hour) PATTERN_24_HOUR else PATTERN_12_HOUR, locale)
    format.timeZone = zone
    return format.format(Date(epochMillis))
}

private const val PATTERN_12_HOUR = "h:mm a"
private const val PATTERN_24_HOUR = "HH:mm"
