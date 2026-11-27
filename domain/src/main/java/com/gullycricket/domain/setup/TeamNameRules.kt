package com.gullycricket.domain.setup

/**
 * How a typed team or player name is cleaned up and measured.
 *
 * The app takes names in any language or script: Urdu, Hindi, Punjabi, Tamil, emoji and the rest.
 * That means two things. Spacing is normalised with an explicit list of space characters, because
 * `Char.isWhitespace()` misses some of them (a non-breaking space, for one). And length is counted
 * in code points, so one emoji counts as one character instead of two.
 */
object TeamNameRules {

    /**
     * Space characters typed by real keyboards. Zero-width characters are deliberately left out:
     * joiners carry meaning in Arabic and Indic scripts, and in emoji sequences.
     */
    private val SPACES =
        Regex("[ \\t\\n\\u000B\\u000C\\r\\u00A0\\u1680\\u2000-\\u200A\\u202F\\u205F\\u3000]+")

    /** Drops spaces at both ends and collapses runs of spaces inside the name to a single one. */
    fun normalize(rawName: String): String = SPACES.replace(rawName, " ").trim(' ')

    /** The length a reader would count: one emoji is one character, not two. */
    fun length(name: String): Int = name.codePointCount(0, name.length)

    /** True when both names mean the same team, ignoring case and spacing. */
    fun sameTeam(firstName: String, secondName: String): Boolean = sameName(firstName, secondName)

    /** True when both names are the same once spacing and case are ignored. */
    fun sameName(firstName: String, secondName: String): Boolean =
        normalize(firstName).equals(normalize(secondName), ignoreCase = true)

    /** The first [maxLength] characters, counted the same way as [length]. */
    fun truncate(name: String, maxLength: Int): String {
        if (length(name) <= maxLength) return name
        return name.substring(0, name.offsetByCodePoints(0, maxLength))
    }

    /**
     * One or two characters for a team's badge: the first letters of its first and last words.
     * Works in any script: it takes whole code points, so an emoji or a Devanagari letter is
     * never cut in half. Empty for a blank name.
     */
    fun initials(name: String): String {
        val words = normalize(name).split(' ').filter { it.isNotEmpty() }
        val first = words.firstOrNull()?.firstCodePoint().orEmpty()
        val last = words.takeIf { it.size > 1 }?.last()?.firstCodePoint().orEmpty()
        return (first + last).uppercase()
    }

    private fun String.firstCodePoint(): String = takeIf { it.isNotEmpty() }
        ?.let { substring(0, offsetByCodePoints(0, 1)) }
        .orEmpty()
}
