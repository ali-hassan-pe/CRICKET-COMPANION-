package com.gullycricket.core.ui

import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

/**
 * Turns the time a match finished into text, in the phone's language and time zone: "Nov 26,
 * 2026, 4:45 PM". An interface so tests can fix the language and zone; ViewModels format with
 * it, never composables.
 */
fun interface MatchTimeFormatter {
    fun format(epochMillis: Long): String
}

/** Reads the phone's language and time zone each time, so a change in Settings shows at once. */
class LocalMatchTimeFormatter(
    private val locale: () -> Locale,
    private val timeZone: () -> TimeZone
) : MatchTimeFormatter {

    @Inject
    constructor() : this({ Locale.getDefault() }, { TimeZone.getDefault() })

    override fun format(epochMillis: Long): String {
        val format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale())
        format.timeZone = timeZone()
        return format.format(Date(epochMillis))
    }
}
