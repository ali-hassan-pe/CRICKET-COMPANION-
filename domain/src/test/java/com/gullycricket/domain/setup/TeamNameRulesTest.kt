package com.gullycricket.domain.setup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Team names are typed by people all over the country, in whatever language and keyboard they
 * use. These tests pin that down: Urdu, Hindi and emoji all behave like any other name.
 */
class TeamNameRulesTest {

    // "گلی بوائز" (Gully Boys in Urdu).
    private val urduName = "گلی بوائز"

    // "टीम" (team in Hindi).
    private val hindiName = "टीम"

    // A cricket bat emoji, which is two UTF-16 units but one character to a reader.
    private val batEmoji = "🏏"

    @Test
    fun `spaces at both ends are dropped`() {
        assertEquals("Gully Boys", TeamNameRules.normalize("   Gully Boys  "))
    }

    @Test
    fun `runs of spaces inside a name collapse to one`() {
        assertEquals("Gully Boys", TeamNameRules.normalize("Gully     Boys"))
    }

    @Test
    fun `a non-breaking space counts as a space`() {
        assertEquals("Gully Boys", TeamNameRules.normalize(" Gully  Boys "))
    }

    @Test
    fun `an ideographic space counts as a space`() {
        assertEquals("Gully Boys", TeamNameRules.normalize("　Gully　Boys"))
    }

    @Test
    fun `a name of only spaces becomes empty`() {
        assertEquals("", TeamNameRules.normalize("  \t\n "))
    }

    @Test
    fun `an Urdu name is left as typed`() {
        assertEquals(urduName, TeamNameRules.normalize(" $urduName "))
    }

    @Test
    fun `joiners inside a name are kept`() {
        // A zero-width non-joiner changes how Urdu and Hindi words are shaped, so it must survive.
        val withJoiner = "ر‌س"

        assertEquals(withJoiner, TeamNameRules.normalize(withJoiner))
    }

    @Test
    fun `length counts an emoji as one character`() {
        assertEquals(1, TeamNameRules.length(batEmoji))
        assertEquals(2, batEmoji.length)
    }

    @Test
    fun `length counts Urdu and Hindi letters one by one`() {
        assertEquals(3, TeamNameRules.length(hindiName))
        assertEquals(9, TeamNameRules.length(urduName))
    }

    @Test
    fun `the same name in a different case is the same team`() {
        assertTrue(TeamNameRules.sameTeam("Gully Boys", "gully boys"))
    }

    @Test
    fun `the same name spaced differently is the same team`() {
        assertTrue(TeamNameRules.sameTeam(" Gully  Boys ", "Gully Boys"))
    }

    @Test
    fun `two different names are not the same team`() {
        assertFalse(TeamNameRules.sameTeam("Gully Boys", "Street Kings"))
    }

    @Test
    fun `player names follow the same sameness rule`() {
        assertTrue(TeamNameRules.sameName(" Sameer  Khan", "sameer khan"))
        assertFalse(TeamNameRules.sameName("Sameer", "Samir"))
    }

    @Test
    fun `truncate keeps whole characters, counting an emoji as one`() {
        assertEquals("Ali", TeamNameRules.truncate("Ali", maxLength = 20))
        assertEquals("Gully", TeamNameRules.truncate("Gully Boys", maxLength = 5))
        assertEquals("A$batEmoji", TeamNameRules.truncate("A$batEmoji$batEmoji", maxLength = 2))
        assertEquals(hindiName, TeamNameRules.truncate(hindiName + "ा", maxLength = 3))
    }

    @Test
    fun `initials take the first letter of the first and last words`() {
        assertEquals("GB", TeamNameRules.initials("gully   Boys"))
        assertEquals("RC", TeamNameRules.initials("Royal Street Challengers"))
        assertEquals("W", TeamNameRules.initials("Warriors"))
        assertEquals("", TeamNameRules.initials("  "))
    }

    @Test
    fun `initials keep whole characters in any script`() {
        assertEquals("گب", TeamNameRules.initials(urduName))
        assertEquals("${batEmoji}S", TeamNameRules.initials("$batEmoji Strikers"))
        assertEquals("ट", TeamNameRules.initials(hindiName))
    }
}
