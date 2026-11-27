package com.gullycricket.domain.history

import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The design's search box and team filters on the history list. */
class MatchHistorySearchTest {

    private var nextFinish = 1_000L

    /** A finished match between [teamOne] and [teamTwo], newer than the ones before it. */
    private fun match(id: String, teamOne: String, teamTwo: String): MatchHistoryEntry =
        matchSettings(
            teamOneName = teamOne,
            teamTwoName = teamTwo,
            oversPerInnings = 1,
            playersPerSide = 4
        ).script()
            .repeat(6, Runs(1))
            .startChase()
            .bowl(Runs(6), Runs(1))
            .completed(id, finishedAtMillis = nextFinish++)
            .toHistoryEntry()

    private val kingsTigers = match("1", "Gully Kings", "Street Tigers")
    private val devilsKings = match("2", "Red Devils", "Gully Kings")
    private val lahore = match("3", "لاہور قلندرز", "Karachi Kings")
    private val all = listOf(lahore, devilsKings, kingsTigers)

    private fun List<MatchHistoryEntry>.keptBy(filter: MatchHistoryFilter) = filter(filter::keeps)

    @Test
    fun `an empty search keeps every match and is not active`() {
        val filter = MatchHistoryFilter()

        assertEquals(all, all.keptBy(filter))
        assertFalse(filter.isActive)
    }

    @Test
    fun `spaces alone are an empty search`() {
        val filter = MatchHistoryFilter(text = "   ")

        assertEquals(all, all.keptBy(filter))
        assertFalse(filter.isActive)
    }

    @Test
    fun `a search finds either team, ignoring case and extra spaces`() {
        val filter = MatchHistoryFilter(text = "  gully   KINGS ")

        assertEquals(listOf(devilsKings, kingsTigers), all.keptBy(filter))
        assertTrue(filter.isActive)
    }

    @Test
    fun `a search matches part of a name`() {
        assertEquals(listOf(kingsTigers), all.keptBy(MatchHistoryFilter(text = "tig")))
        assertEquals(
            listOf(lahore, devilsKings, kingsTigers),
            all.keptBy(MatchHistoryFilter(text = "kings"))
        )
    }

    @Test
    fun `a search works in any script`() {
        assertEquals(listOf(lahore), all.keptBy(MatchHistoryFilter(text = "قلندر")))
    }

    @Test
    fun `a search that matches no team keeps nothing`() {
        assertTrue(all.keptBy(MatchHistoryFilter(text = "Rangers")).isEmpty())
    }

    @Test
    fun `a team filter keeps that team's matches, batting first or second`() {
        val filter = MatchHistoryFilter(team = "gully kings")

        assertEquals(listOf(devilsKings, kingsTigers), all.keptBy(filter))
        assertTrue(filter.isActive)
    }

    @Test
    fun `a team filter is the whole name, not part of it`() {
        assertTrue(all.keptBy(MatchHistoryFilter(team = "Kings")).isEmpty())
    }

    @Test
    fun `a search and a team filter must both match`() {
        val filter = MatchHistoryFilter(text = "devils", team = "Gully Kings")

        assertEquals(listOf(devilsKings), all.keptBy(filter))
    }

    @Test
    fun `teams with the most matches come first, then the most recent`() {
        val teams = teamsIn(all)

        assertEquals(
            listOf(
                HistoryTeam("Gully Kings", matches = 2),
                HistoryTeam("لاہور قلندرز", matches = 1),
                HistoryTeam("Karachi Kings", matches = 1),
                HistoryTeam("Red Devils", matches = 1),
                HistoryTeam("Street Tigers", matches = 1)
            ),
            teams
        )
    }

    @Test
    fun `names that differ only in case or spacing are one team, spelt as most recently`() {
        val older = match("4", "gully  kings", "Street Tigers")
        val newer = match("5", "Gully Kings", "Red Devils")

        val teams = teamsIn(listOf(newer, older))

        assertEquals(HistoryTeam("Gully Kings", matches = 2), teams.first())
        assertEquals(3, teams.size)
    }

    @Test
    fun `a team named twice in one match counts once`() {
        val sameNames = match("6", "Gully Kings", "GULLY KINGS")

        assertEquals(listOf(HistoryTeam("Gully Kings", matches = 1)), teamsIn(listOf(sameNames)))
    }

    @Test
    fun `no matches means no teams`() {
        assertTrue(teamsIn(emptyList()).isEmpty())
    }
}
