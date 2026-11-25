package com.gullycricket.domain.setup

import com.gullycricket.testing.matchSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchSetupValidatorTest {

    private val validator = MatchSetupValidator()

    @Test
    fun `valid settings pass`() {
        val validation = validator.validate(matchSettings())

        assertTrue(validation.isValid)
        assertNull(validation.teamOneNameError)
        assertNull(validation.teamTwoNameError)
    }

    // SET-02: team names

    @Test
    fun `blank name is rejected`() {
        val validation = validator.validate(matchSettings(teamOneName = ""))

        assertEquals(TeamNameError.BLANK, validation.teamOneNameError)
        assertFalse(validation.isValid)
    }

    @Test
    fun `name of only spaces is rejected`() {
        val validation = validator.validate(matchSettings(teamTwoName = "   "))

        assertEquals(TeamNameError.BLANK, validation.teamTwoNameError)
        assertFalse(validation.isValid)
    }

    @Test
    fun `21 character name is rejected`() {
        val validation = validator.validate(matchSettings(teamOneName = "a".repeat(21)))

        assertEquals(TeamNameError.TOO_LONG, validation.teamOneNameError)
        assertFalse(validation.isValid)
    }

    @Test
    fun `20 character name is accepted`() {
        val validation = validator.validate(matchSettings(teamOneName = "a".repeat(20)))

        assertNull(validation.teamOneNameError)
        assertTrue(validation.isValid)
    }

    @Test
    fun `spaces around a name do not count toward its length`() {
        val validation = validator.validate(matchSettings(teamOneName = "  ${"a".repeat(20)}  "))

        assertNull(validation.teamOneNameError)
    }

    @Test
    fun `same name in a different case is rejected for both teams`() {
        val validation = validator.validate(
            matchSettings(teamOneName = "Gully Boys", teamTwoName = " gully BOYS ")
        )

        assertEquals(TeamNameError.SAME_AS_OTHER_TEAM, validation.teamOneNameError)
        assertEquals(TeamNameError.SAME_AS_OTHER_TEAM, validation.teamTwoNameError)
        assertFalse(validation.isValid)
    }

    @Test
    fun `two blank names are reported as blank, not as the same name`() {
        val validation = validator.validate(matchSettings(teamOneName = "", teamTwoName = ""))

        assertEquals(TeamNameError.BLANK, validation.teamOneNameError)
        assertEquals(TeamNameError.BLANK, validation.teamTwoNameError)
    }

    @Test
    fun `a name of 20 emoji is accepted`() {
        val twentyEmoji = "\uD83C\uDFCF".repeat(20)

        val validation = validator.validate(matchSettings(teamOneName = twentyEmoji))

        assertNull(validation.teamOneNameError)
    }

    @Test
    fun `a name of 21 emoji is rejected`() {
        val twentyOneEmoji = "\uD83C\uDFCF".repeat(21)

        val validation = validator.validate(matchSettings(teamOneName = twentyOneEmoji))

        assertEquals(TeamNameError.TOO_LONG, validation.teamOneNameError)
    }

    @Test
    fun `an Urdu name is accepted`() {
        val urduName = "\u06AF\u0644\u06CC \u0628\u0648\u0627\u0626\u0632"

        val validation = validator.validate(matchSettings(teamOneName = urduName))

        assertNull(validation.teamOneNameError)
        assertTrue(validation.isValid)
    }

    @Test
    fun `extra spaces inside a name do not count toward its length`() {
        val spacedName = "a".repeat(10) + "     " + "b".repeat(9)

        val validation = validator.validate(matchSettings(teamOneName = spacedName))

        assertNull(validation.teamOneNameError)
    }

    @Test
    fun `names that differ only in spacing are the same team`() {
        val validation = validator.validate(
            matchSettings(teamOneName = "Gully Boys", teamTwoName = "Gully  Boys")
        )

        assertEquals(TeamNameError.SAME_AS_OTHER_TEAM, validation.teamOneNameError)
        assertEquals(TeamNameError.SAME_AS_OTHER_TEAM, validation.teamTwoNameError)
    }

    // SET-03: overs. The range is 1 to 25, not the spec's 20, by the user's choice (2026-11-24).

    @Test
    fun `overs below 1 are rejected`() {
        assertFalse(validator.validate(matchSettings(oversPerInnings = 0)).oversInRange)
    }

    @Test
    fun `overs above 25 are rejected`() {
        assertFalse(validator.validate(matchSettings(oversPerInnings = 26)).oversInRange)
    }

    @Test
    fun `1 and 25 overs are accepted`() {
        assertTrue(validator.validate(matchSettings(oversPerInnings = 1)).isValid)
        assertTrue(validator.validate(matchSettings(oversPerInnings = 25)).isValid)
    }

    // SET-04: players per side

    @Test
    fun `players below 2 are rejected`() {
        assertFalse(validator.validate(matchSettings(playersPerSide = 1)).playersInRange)
    }

    @Test
    fun `players above 11 are rejected`() {
        assertFalse(validator.validate(matchSettings(playersPerSide = 12)).playersInRange)
    }

    @Test
    fun `2 and 11 players are accepted`() {
        assertTrue(validator.validate(matchSettings(playersPerSide = 2)).isValid)
        assertTrue(validator.validate(matchSettings(playersPerSide = 11)).isValid)
    }

    // Squads: player names are optional, but two in one squad must differ.

    @Test
    fun `squads with no names typed are valid`() {
        val validation = validator.validate(matchSettings(playersPerSide = 6))

        assertTrue(validation.isValid)
        assertEquals(List(6) { null }, validation.teamOnePlayerErrors)
        assertEquals(List(6) { null }, validation.teamTwoPlayerErrors)
    }

    @Test
    fun `the same name twice in one squad is rejected, ignoring case and spacing`() {
        val validation = validator.validate(
            matchSettings(playersPerSide = 3, teamTwoPlayers = listOf("Sameer", "Ali", " sameer "))
        )

        assertEquals(
            listOf(PlayerNameError.DUPLICATE, null, PlayerNameError.DUPLICATE),
            validation.teamTwoPlayerErrors
        )
        assertFalse(validation.playerNamesValid)
        assertFalse(validation.isValid)
    }

    @Test
    fun `the same name in both teams is fine`() {
        val validation = validator.validate(
            matchSettings(teamOnePlayers = listOf("Sameer"), teamTwoPlayers = listOf("Sameer"))
        )

        assertTrue(validation.isValid)
    }

    @Test
    fun `blank places never clash with each other`() {
        val validation = validator.validate(matchSettings(teamOnePlayers = listOf("", " ", "")))

        assertTrue(validation.isValid)
    }

    @Test
    fun `a player name over 20 characters is rejected`() {
        val validation = validator.validate(
            matchSettings(teamOnePlayers = listOf("A".repeat(20), "B".repeat(21)))
        )

        assertEquals(listOf(null, PlayerNameError.TOO_LONG), validation.teamOnePlayerErrors.take(2))
        assertFalse(validation.isValid)
    }

    @Test
    fun `names past the players per side are not checked`() {
        val validation = validator.validate(
            matchSettings(playersPerSide = 2, teamOnePlayers = listOf("Ali", "Sameer", "Ali"))
        )

        assertTrue(validation.isValid)
        assertEquals(2, validation.teamOnePlayerErrors.size)
    }
}
