package com.gullycricket.core.ui

import android.content.Context
import android.content.res.Configuration
import java.util.IllformedLocaleException
import java.util.Locale

/**
 * The app is English only (guidelines §5), but Android formats text with the phone's language:
 * on a Hindi phone "0 runs" became "0 run" (Hindi's plural rules), and on a Marathi or Bengali
 * phone numbers came out in that script's digits next to the app's 0–9. So the app's text always
 * follows English rules. It keeps the phone's region, for how dates are written (day first in
 * Pakistan, India and the UK; month first in the US), and the phone's reading direction.
 */
fun englishLocale(phone: Locale = Locale.getDefault()): Locale = try {
    Locale.Builder().setLanguage(Locale.ENGLISH.language).setRegion(phone.country).build()
} catch (_: IllformedLocaleException) {
    Locale.ENGLISH
}

/**
 * This context with English text rules ([englishLocale]) and the phone's own layout direction, so
 * screens still mirror for right-to-left languages.
 */
fun Context.withEnglishText(): Context {
    val configuration = resources.configuration
    val phone = configuration.locales[0] ?: return this
    if (phone.language == Locale.ENGLISH.language) return this
    val english = Configuration(configuration).apply {
        setLocale(englishLocale(phone))
        setLayoutDirection(phone)
    }
    return createConfigurationContext(english)
}
