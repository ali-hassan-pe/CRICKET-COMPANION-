package com.gullycricket.feature.setup

import com.gullycricket.R
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.setup.MatchSetupValidator
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** How the form becomes what the screen draws, for every script the app accepts. */
class SetupUiStateMapperTest {

    // Team badge initials

    @Test
    fun `two words give two initials`() {
        assertEquals("GB", teamInitials("Gully Boys"))
    }

    @Test
    fun `one word gives one initial`() {
        assertEquals("W", teamInitials("Warriors"))
    }

    @Test
    fun `the first and last word are used`() {
        assertEquals("RC", teamInitials("Royal Street Challengers"))
    }

    @Test
    fun `an empty name has no initials`() {
        assertEquals("", teamInitials("   "))
    }

    @Test
    fun `extra spaces do not add initials`() {
        assertEquals("GB", teamInitials("  Gully   Boys  "))
    }

    @Test
    fun `an emoji is kept whole`() {
        // A cricket bat emoji is two UTF-16 units: cutting it in half would print a broken glyph.
        assertEquals("🏏", teamInitials("🏏"))
    }

    @Test
    fun `an Urdu name keeps its own letters`() {
        // "گلی بوائز" gives its first and last words' first letters.
        val urduName = "گلی بوائز"

        assertEquals("گب", teamInitials(urduName))
    }

    @Test
    fun `a Hindi name keeps its own letters`() {
        // "टीम इंडिया".
        val hindiName = "टीम इंडिया"

        assertEquals("टइ", teamInitials(hindiName))
    }

    // Team card

    @Test
    fun `the counter shows characters used out of 20`() {
        val team = teamFieldUi(TeamSide.TEAM_ONE, "Gully Kings", null, TeamSide.TEAM_ONE)

        assertEquals(
            UiText.StringResource(R.string.setup_team_name_counter, persistentListOf(11, 20)),
            team.counter
        )
        assertFalse(team.isOverLimit)
    }

    @Test
    fun `the counter counts an emoji as one character and ignores outer spaces`() {
        val team = teamFieldUi(TeamSide.TEAM_ONE, "  🏏 XI  ", null, TeamSide.TEAM_ONE)

        assertEquals(
            UiText.StringResource(R.string.setup_team_name_counter, persistentListOf(4, 20)),
            team.counter
        )
    }

    @Test
    fun `a name over the limit is flagged`() {
        val team = teamFieldUi(TeamSide.TEAM_TWO, "a".repeat(21), null, TeamSide.TEAM_ONE)

        assertTrue(team.isOverLimit)
    }

    @Test
    fun `an empty field shows Team 1 and T1`() {
        val team = emptyTeamField(TeamSide.TEAM_ONE)

        assertEquals(UiText.StringResource(R.string.setup_team_one_label), team.displayName)
        assertEquals(UiText.StringResource(R.string.setup_team_one_short), team.initials)
    }

    @Test
    fun `a typed name is shown tidied, with its initials`() {
        val team = teamFieldUi(TeamSide.TEAM_TWO, "  Street   Tigers ", null, TeamSide.TEAM_ONE)

        assertEquals(UiText.Dynamic("Street Tigers"), team.displayName)
        assertEquals(UiText.Dynamic("ST"), team.initials)
    }

    // The screen as a whole

    @Test
    fun `the default state is what an empty form maps to`() {
        val form = SetupForm()

        val mapped = buildSetupUiState(
            form = form,
            session = SetupSession(),
            activeMatch = ActiveMatchStatus.Loaded(match = null),
            validation = MatchSetupValidator().validate(form.toMatchSettings())
        )

        assertEquals(SetupUiState(), mapped)
    }

    @Test
    fun `Start stays off while the unfinished match is still loading`() {
        val form = SetupForm(teamOneName = "Gully Boys", teamTwoName = "Royal Challengers")

        val mapped = buildSetupUiState(
            form = form,
            session = SetupSession(),
            activeMatch = ActiveMatchStatus.Loading,
            validation = MatchSetupValidator().validate(form.toMatchSettings())
        )

        assertFalse(mapped.start.isEnabled)
    }

    @Test
    fun `the discard dialog closes itself if the match is already gone`() {
        val form = SetupForm()

        val mapped = buildSetupUiState(
            form = form,
            session = SetupSession(dialog = SetupDialog.ConfirmDiscardMatch),
            activeMatch = ActiveMatchStatus.Loaded(match = null),
            validation = MatchSetupValidator().validate(form.toMatchSettings())
        )

        assertEquals(null, mapped.dialog)
    }

    // Squads

    @Test
    fun `a squad has one field per player, each with its own placeholder`() {
        val squad = squadUi(
            side = TeamSide.TEAM_ONE,
            teamName = UiText.Dynamic("Gully Kings"),
            names = listOf("Sameer", "", " ", "Ali", "Extra"),
            playersPerSide = 4,
            isOpen = true,
            errors = emptyList()
        )

        assertEquals(4, squad.players.size)
        assertEquals(listOf(0, 1, 2, 3), squad.players.map { it.index })
        assertEquals(
            UiText.StringResource(R.string.setup_player_placeholder, persistentListOf(3)),
            squad.players[2].placeholder
        )
        assertEquals(
            UiText.StringResource(
                R.string.setup_squad_summary,
                persistentListOf(
                    UiText.PluralResource(R.plurals.setup_players_count, 4, persistentListOf(4)),
                    UiText.PluralResource(R.plurals.setup_squad_named, 2, persistentListOf(2))
                )
            ),
            squad.summary
        )
    }

    @Test
    fun `a squad pads missing names with empty fields`() {
        val squad = squadUi(
            side = TeamSide.TEAM_TWO,
            teamName = UiText.Dynamic("Street Tigers"),
            names = emptyList(),
            playersPerSide = 3,
            isOpen = false,
            errors = emptyList()
        )

        assertEquals(listOf("", "", ""), squad.players.map { it.name })
        assertTrue(squad.players.all { it.error == null })
    }
}
