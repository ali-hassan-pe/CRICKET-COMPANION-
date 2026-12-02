package com.gullycricket.feature.history

import com.gullycricket.R
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.history.MatchHistoryEntry
import com.gullycricket.domain.history.toHistoryEntry
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.testing.MatchScript
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The spec's HIS-02, HIS-05 and HIS-09 unit tests, plus the search, filters and dialog. */
class HistoryUiStateMapperTest {

    /** One over, 4 a side; Street Tigers bat first and make 6. */
    private fun match(teamOne: String = "Gully Kings", teamTwo: String = "Street Tigers") =
        matchSettings(
            teamOneName = teamOne,
            teamTwoName = teamTwo,
            oversPerInnings = 1,
            playersPerSide = 4,
            battingFirst = TeamSide.TEAM_TWO
        ).script().repeat(6, Runs(1)).startChase()

    private fun MatchScript.entry(id: String, finishedAt: Long): MatchHistoryEntry =
        completed(id, finishedAtMillis = finishedAt).toHistoryEntry()

    /** Gully Kings chase 7 with a six and a single: won by 3 wickets, 4 balls to spare. */
    private val chaseWon = match().bowl(Runs(6), Runs(1)).entry("chase", finishedAt = 3_000L)

    /** Gully Kings make nothing: Street Tigers defended 6. */
    private val defended = match().repeat(6, Runs(0)).entry("defended", finishedAt = 2_000L)

    /** Red Devils and Gully Kings both make 6. */
    private val tied = match(teamOne = "Red Devils", teamTwo = "Gully Kings")
        .repeat(6, Runs(1))
        .entry("tied", finishedAt = 1_000L)

    private fun finishedAt(entry: MatchHistoryEntry) =
        UiText.Dynamic("at ${entry.finishedAtMillis}")

    private fun item(entry: MatchHistoryEntry) =
        HistoryItem(entry, matchCard(entry, finishedAt(entry)))

    private val loaded = HistoryFeed.Loaded(listOf(item(chaseWon), item(defended), item(tied)))

    private fun state(
        feed: HistoryFeed = loaded,
        search: String = "",
        team: String? = null,
        screen: HistoryScreenState = HistoryScreenState()
    ) = buildHistoryUiState(feed, search, team, screen)

    private fun matches(
        search: String = "",
        team: String? = null,
        screen: HistoryScreenState = HistoryScreenState()
    ) = state(search = search, team = team, screen = screen) as HistoryUiState.Matches

    private fun count(id: Int, quantity: Int) =
        UiText.PluralResource(id, quantity, persistentListOf(quantity))

    private fun text(id: Int, vararg args: Any) = UiText.StringResource(id, persistentListOf(*args))

    // HIS-02: one card

    @Test
    fun `a card has the date, the format and the result`() {
        val card = matchCard(chaseWon, UiText.Dynamic("Today, 4:45 PM"))

        assertEquals("chase", card.id)
        assertEquals(UiText.Dynamic("Today, 4:45 PM"), card.finishedAt)
        assertFalse(card.isLatest)
        assertEquals(
            text(R.string.history_format, 1, count(R.plurals.summary_players, 4)),
            card.format
        )
        assertEquals(
            UiText.PluralResource(
                R.plurals.summary_won_by_wickets,
                3,
                persistentListOf(UiText.Dynamic("Gully Kings"), 3)
            ),
            card.result
        )
        assertEquals(TeamSide.TEAM_ONE, card.winner)
        assertEquals(count(R.plurals.summary_balls_to_spare, 4), card.story)
    }

    @Test
    fun `a card has both innings in batting order, with the winner marked`() {
        val (first, second) = matchCard(chaseWon, finishedAt(chaseWon)).innings

        assertEquals(
            InningsLineUi(
                number = 1,
                side = TeamSide.TEAM_TWO,
                team = UiText.Dynamic("Street Tigers"),
                initials = UiText.Dynamic("ST"),
                role = text(
                    R.string.history_role_rate,
                    text(R.string.history_batted_first),
                    text(R.string.history_rate_value, 6, 0)
                ),
                score = text(R.string.history_score, 6, 0),
                overs = text(R.string.history_overs, 1, 0),
                outcome = InningsOutcome.LOST
            ),
            first
        )
        assertEquals(
            InningsLineUi(
                number = 2,
                side = TeamSide.TEAM_ONE,
                team = UiText.Dynamic("Gully Kings"),
                initials = UiText.Dynamic("GK"),
                role = text(
                    R.string.history_role_rate,
                    text(R.string.history_batted_second),
                    text(R.string.history_rate_value, 21, 0)
                ),
                score = text(R.string.history_score, 7, 0),
                overs = text(R.string.history_overs, 0, 2),
                outcome = InningsOutcome.WON
            ),
            second
        )
    }

    @Test
    fun `TalkBack reads the whole card as one item`() {
        val card = matchCard(chaseWon, finishedAt(chaseWon))

        assertEquals(
            text(
                R.string.history_card_spoken,
                finishedAt(chaseWon),
                card.result,
                card.story,
                text(
                    R.string.history_innings_spoken,
                    UiText.Dynamic("Street Tigers"),
                    text(R.string.history_batted_first),
                    count(R.plurals.summary_runs, 6),
                    count(R.plurals.summary_wickets, 0),
                    text(R.string.history_overs_value, 1, 0)
                ),
                text(
                    R.string.history_innings_spoken,
                    UiText.Dynamic("Gully Kings"),
                    text(R.string.history_batted_second),
                    count(R.plurals.summary_runs, 7),
                    count(R.plurals.summary_wickets, 0),
                    text(R.string.history_overs_value, 0, 2)
                ),
                text(
                    R.string.summary_format_spoken,
                    count(R.plurals.summary_overs, 1),
                    count(R.plurals.summary_players, 4)
                )
            ),
            card.spoken
        )
    }

    @Test
    fun `a defended total names the side that batted first`() {
        val card = matchCard(defended, finishedAt(defended))

        assertEquals(
            UiText.PluralResource(
                R.plurals.summary_won_by_runs,
                6,
                persistentListOf(UiText.Dynamic("Street Tigers"), 6)
            ),
            card.result
        )
        assertEquals(
            text(R.string.summary_defended, UiText.Dynamic("Street Tigers"), 6),
            card.story
        )
        assertEquals(TeamSide.TEAM_TWO, card.winner)
    }

    @Test
    fun `a tie has no winner and both innings drawn alike`() {
        val card = matchCard(tied, finishedAt(tied))

        assertEquals(text(R.string.summary_tied), card.result)
        assertNull(card.winner)
        assertEquals(text(R.string.summary_scores_level, 6), card.story)
        assertEquals(
            listOf(InningsOutcome.TIED, InningsOutcome.TIED),
            card.innings.map { it.outcome }
        )
    }

    @Test
    fun `a chase won off the last ball and one the umpire ended say so`() {
        val lastBall = match().repeat(5, Runs(1)).bowl(Runs(2)).entry("last", 1L)
        val endedEarly = match().bowl(Runs(1)).record(MatchEvent.EndInnings).entry("early", 1L)

        assertEquals(
            text(R.string.summary_won_last_ball),
            matchCard(lastBall, finishedAt(lastBall)).story
        )
        assertEquals(
            text(R.string.summary_ended_early),
            matchCard(endedEarly, finishedAt(endedEarly)).story
        )
    }

    @Test
    fun `a team whose name gives no initials gets T1 or T2 on its badge`() {
        val blank = chaseWon.copy(teamOneName = " ", teamTwoName = "")

        val (first, second) = matchCard(blank, finishedAt(blank)).innings

        assertEquals(text(R.string.setup_team_two_short), first.initials)
        assertEquals(text(R.string.setup_team_one_short), second.initials)
    }

    // The screen's states

    @Test
    fun `loading and a storage error map to their states`() {
        assertEquals(HistoryUiState.Loading, state(feed = HistoryFeed.Loading))
        assertEquals(HistoryUiState.Error, state(feed = HistoryFeed.Failed))
    }

    @Test
    fun `an empty list becomes the empty state`() {
        assertEquals(HistoryUiState.Empty(), state(feed = HistoryFeed.Loaded(emptyList())))
    }

    @Test
    fun `the list keeps its newest-first order and marks the newest match`() {
        val cards = matches().cards

        assertEquals(listOf("chase", "defended", "tied"), cards.map { it.id })
        assertEquals(listOf(true, false, false), cards.map { it.isLatest })
    }

    @Test
    fun `the filters are all matches, then each team, the busiest first`() {
        val filters = matches().filters

        assertEquals(
            listOf("all", "team:gully kings", "team:street tigers", "team:red devils"),
            filters.map { it.key }
        )
        assertEquals(text(R.string.history_filter_all, 3), filters[0].label)
        assertEquals(count(R.plurals.history_filter_all_spoken, 3), filters[0].spoken)
        assertEquals(UiText.Dynamic("Street Tigers"), filters[2].label)
        assertEquals(
            UiText.PluralResource(
                R.plurals.history_filter_team_spoken,
                2,
                persistentListOf("Street Tigers", 2)
            ),
            filters[2].spoken
        )
        assertEquals(listOf(true, false, false, false), filters.map { it.isSelected })
        assertEquals(
            listOf(null, "Gully Kings", "Street Tigers", "Red Devils"),
            filters.map { it.team }
        )
    }

    @Test
    fun `a search keeps the matches of the teams it finds`() {
        val state = matches(search = "  DEVILS ")

        assertEquals(listOf("tied"), state.cards.map { it.id })
        assertEquals("  DEVILS ", state.search)
        assertFalse("Only the newest match is the latest", state.cards.single().isLatest)
    }

    @Test
    fun `a team filter keeps that team's matches and is the selected pill`() {
        val state = matches(team = "street tigers")

        assertEquals(listOf("chase", "defended"), state.cards.map { it.id })
        assertEquals(listOf(false, false, true, false), state.filters.map { it.isSelected })
    }

    @Test
    fun `a picked team with no matches left filters nothing`() {
        val state = matches(team = "Rangers")

        assertEquals(3, state.cards.size)
        assertTrue(state.filters.first().isSelected)
    }

    @Test
    fun `a search that finds nothing keeps the screen, with no cards`() {
        val state = matches(search = "Rangers")

        assertTrue(state.cards.isEmpty())
        assertEquals(4, state.filters.size)
    }

    @Test
    fun `a match being deleted is hidden at once, and the next is the latest`() {
        val state = matches(screen = HistoryScreenState(deleting = setOf(MatchId("chase"))))

        assertEquals(listOf("defended", "tied"), state.cards.map { it.id })
        assertTrue(state.cards.first().isLatest)
        assertEquals(text(R.string.history_filter_all, 2), state.filters.first().label)
    }

    @Test
    fun `hiding the last matches shows the empty state`() {
        val everything = setOf(MatchId("chase"), MatchId("defended"), MatchId("tied"))

        assertEquals(
            HistoryUiState.Empty(),
            state(screen = HistoryScreenState(deleting = everything))
        )
    }

    @Test
    fun `the menu and the clear dialog come from the screen state`() {
        assertFalse(matches().isMenuOpen)
        assertNull(matches().dialog)
        assertTrue(matches(screen = HistoryScreenState(isMenuOpen = true)).isMenuOpen)
        assertEquals(
            HistoryDialogUi.ConfirmClear(matches = 3),
            matches(screen = HistoryScreenState(dialog = HistoryDialog.ConfirmClear)).dialog
        )
    }
}
