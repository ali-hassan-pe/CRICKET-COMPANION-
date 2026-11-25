package com.gullycricket.feature.scorepad

import com.gullycricket.R
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.BallInOver
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.ScoredMatch
import com.gullycricket.testing.MatchScript
import com.gullycricket.testing.match
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Everything the scorepad shows is worked out here; the composables only draw it. */
class ScorepadUiStateMapperTest {

    private val settings = matchSettings(
        teamOneName = "Gully Kings",
        teamTwoName = "Street Tigers",
        oversPerInnings = 5,
        playersPerSide = 4,
        teamOnePlayers = listOf("Sameer", "", "Ali", "Bilal"),
        teamTwoPlayers = listOf("Rohan", "Kabir", "", "")
    )

    private fun MatchScript.ui(
        input: KeypadInput = KeypadInput.None,
        pickedStriker: Int? = null,
        undoneBall: BallInOver? = null,
        dialog: ScorepadDialog? = null
    ): ScorepadUiState.Ready = buildScorepadUiState(
        ScorepadSession.Active(
            scored = ScoredMatch(match(settings = settings, events = events), state),
            input = input,
            pickedStriker = pickedStriker,
            undoneBall = undoneBall,
            dialog = dialog
        )
    ) as ScorepadUiState.Ready

    private fun ready(): MatchScript = settings.script().makePicks()

    private fun text(id: Int, vararg args: Any) = UiText.StringResource(id, persistentListOf(*args))

    private fun runs(count: Int) =
        UiText.PluralResource(R.plurals.scorepad_runs, count, persistentListOf(count))

    private fun balls(count: Int) =
        UiText.PluralResource(R.plurals.scorepad_balls, count, persistentListOf(count))

    // Formats

    @Test
    fun `overs are completed overs, a dot, then balls`() {
        assertEquals(text(R.string.scorepad_overs, 4, 2), overs(26))
        assertEquals(text(R.string.scorepad_overs, 1, 0), overs(6))
        assertEquals(text(R.string.scorepad_overs, 0, 0), overs(0))
    }

    @Test
    fun `rates have two decimals and are zero with no balls`() {
        assertEquals(text(R.string.scorepad_rate, 10, 38), rate(runs = 45, legalBalls = 26))
        assertEquals(text(R.string.scorepad_rate, 0, 0), rate(runs = 0, legalBalls = 0))
        assertEquals(text(R.string.scorepad_rate, 12, 0), rate(runs = 12, legalBalls = 6))
    }

    @Test
    fun `over numbers read as English ordinals`() {
        val expected = mapOf(
            1 to R.string.scorepad_ordinal_st,
            2 to R.string.scorepad_ordinal_nd,
            3 to R.string.scorepad_ordinal_rd,
            4 to R.string.scorepad_ordinal_th,
            11 to R.string.scorepad_ordinal_th,
            12 to R.string.scorepad_ordinal_th,
            13 to R.string.scorepad_ordinal_th,
            21 to R.string.scorepad_ordinal_st,
            22 to R.string.scorepad_ordinal_nd,
            23 to R.string.scorepad_ordinal_rd,
            25 to R.string.scorepad_ordinal_th
        )
        expected.forEach { (number, suffix) ->
            assertEquals("ordinal of $number", text(suffix, number), ordinal(number))
        }
    }

    @Test
    fun `a player left unnamed is shown as Player and their number`() {
        assertEquals(UiText.Dynamic("Sameer"), playerName(settings, TeamSide.TEAM_ONE, 0))
        assertEquals(
            text(R.string.scorepad_player_default, 2),
            playerName(settings, TeamSide.TEAM_ONE, 1)
        )
        assertEquals(
            text(R.string.scorepad_player_default, 4),
            playerName(matchSettings(playersPerSide = 4), TeamSide.TEAM_TWO, 3)
        )
    }

    // SCO-01 and SCO-02

    @Test
    fun `the scoreboard shows runs, wickets, overs, rate and extras`() {
        val board = ready()
            .bowl(Runs(4), MatchEvent.Wide, MatchEvent.Wicket(Dismissal.BOWLED))
            .makePicks()
            .bowl(MatchEvent.Byes(2))
            .ui().scoreboard

        assertEquals(7, board.runs)
        assertEquals(1, board.wickets)
        assertEquals(text(R.string.scorepad_overs, 0, 3), board.overs)
        assertEquals(
            text(R.string.scorepad_max_overs, text(R.string.scorepad_overs, 5, 0)),
            board.maxOvers
        )
        assertEquals(text(R.string.scorepad_rate, 14, 0), board.runRate)
        assertEquals(3, board.extras)
        assertEquals(text(R.string.scorepad_extras_detail, 1, 0, 2), board.extrasDetail)
        assertNull(board.chase)
        assertNull(board.requiredRate)
    }

    @Test
    fun `the first innings header names the batting team without a target`() {
        val header = ready().ui().header

        assertEquals(TeamSide.TEAM_ONE, header.battingSide)
        assertEquals(UiText.Dynamic("Gully Kings"), header.battingTeam)
        assertEquals(text(R.string.scorepad_tag_batting), header.tag)
        assertNull(header.target)
        assertNull(header.otherInnings)
    }

    @Test
    fun `the chase shows the target, what is needed and the required rate`() {
        val ui = ready().bowl(Runs(6), Runs(4)).startChase().bowl(Runs(4)).ui()

        assertEquals(text(R.string.scorepad_tag_chasing), ui.header.tag)
        assertEquals(text(R.string.scorepad_target_short, 11), ui.header.target)
        assertEquals(
            text(
                R.string.scorepad_innings_line,
                UiText.Dynamic("Gully Kings"),
                10,
                0,
                text(R.string.scorepad_overs, 0, 2)
            ),
            ui.header.otherInnings
        )
        val chase = requireNotNull(ui.scoreboard.chase)
        assertEquals(text(R.string.scorepad_need_short, 7, 29), chase.equation)
        assertEquals(text(R.string.scorepad_need, runs(7), balls(29)), chase.spoken)
        // 7 runs off 29 balls is 1.448 an over.
        assertEquals(text(R.string.scorepad_rate, 1, 45), ui.scoreboard.requiredRate)
    }

    @Test
    fun `the batters and bowler show their scores and figures`() {
        val atCrease =
            requireNotNull(ready().bowl(Runs(4), Runs(6), Runs(1)).ui().scoreboard.atCrease)

        // The single changed the strike.
        assertEquals(text(R.string.scorepad_player_default, 2), atCrease.striker?.name)
        assertEquals(UiText.Dynamic("Sameer"), atCrease.nonStriker?.name)
        assertEquals(text(R.string.scorepad_batter_score, 11, 3), atCrease.nonStriker?.score)
        assertEquals(
            text(R.string.scorepad_batter_boundaries, 1, 1),
            atCrease.nonStriker?.boundaries
        )
        assertNull(atCrease.striker?.boundaries)
        assertEquals(UiText.Dynamic("Rohan"), atCrease.bowler?.name)
        assertEquals(
            text(R.string.scorepad_bowler_figures, text(R.string.scorepad_overs, 0, 3), 0, 11, 0),
            atCrease.bowler?.figures
        )
    }

    @Test
    fun `nobody is shown at the crease before the openers are picked`() {
        assertNull(settings.script().ui().scoreboard.atCrease)
    }

    // SCO-04

    @Test
    fun `this over shows each ball, then a place for each ball still to come`() {
        val thisOver = requireNotNull(
            ready().bowl(Runs(1), MatchEvent.Wide, Runs(4), Runs(6), Runs(0)).ui().thisOver
        )

        assertEquals(
            text(R.string.scorepad_this_over, text(R.string.scorepad_ordinal_st, 1)),
            thisOver.title
        )
        assertEquals(
            listOf(
                BallKind.RUNS,
                BallKind.EXTRA,
                BallKind.FOUR,
                BallKind.SIX,
                BallKind.DOT,
                BallKind.UPCOMING,
                BallKind.UPCOMING
            ),
            thisOver.balls.map { it.kind }
        )
        assertEquals(
            listOf(0 to 1, 0 to 2, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 0 to 6).map { (over, ball) ->
                text(R.string.scorepad_overs, over, ball)
            },
            thisOver.balls.map { it.label }
        )
        assertEquals(thisOver.balls.size, thisOver.balls.map { it.key }.toSet().size)
    }

    @Test
    fun `this over sums its runs and wickets`() {
        val thisOver = requireNotNull(
            ready().bowl(
                Runs(2),
                MatchEvent.Wicket(Dismissal.CAUGHT)
            ).makePicks().bowl(MatchEvent.NoBall).ui().thisOver
        )

        assertEquals(
            text(
                R.string.scorepad_over_summary,
                runs(3),
                UiText.PluralResource(R.plurals.scorepad_wickets_short, 1, persistentListOf(1))
            ),
            thisOver.summary
        )
    }

    @Test
    fun `every ball chip says what happened, for TalkBack`() {
        val chips = requireNotNull(
            ready().bowl(MatchEvent.Wicket(Dismissal.LBW)).ui().thisOver
        ).balls

        assertEquals(
            text(
                R.string.scorepad_ball_spoken,
                text(R.string.scorepad_overs, 0, 1),
                text(
                    R.string.scorepad_ball_wicket,
                    UiText.StringResource(R.string.scorepad_dismissal_lbw)
                )
            ),
            chips.first().spoken
        )
        assertEquals(
            text(
                R.string.scorepad_ball_spoken,
                text(R.string.scorepad_overs, 0, 2),
                text(R.string.scorepad_ball_upcoming)
            ),
            chips[1].spoken
        )
    }

    @Test
    fun `after the sixth ball the next over starts empty`() {
        val thisOver = requireNotNull(ready().repeat(6, Runs(1)).makePicks().ui().thisOver)

        assertEquals(
            text(R.string.scorepad_this_over, text(R.string.scorepad_ordinal_nd, 2)),
            thisOver.title
        )
        assertTrue(thisOver.balls.all { it.kind == BallKind.UPCOMING })
        assertEquals(6, thisOver.balls.size)
    }

    // SCO-05: the status strip

    @Test
    fun `the status strip describes the last ball, or the ball undo took back`() {
        val script = ready().bowl(Runs(2))
        assertEquals(
            text(R.string.scorepad_status_ball, text(R.string.scorepad_overs, 0, 1), runs(2)),
            script.ui().status
        )

        val undone = BallInOver(Runs(2), over = 0, ball = 1)
        assertEquals(
            text(R.string.scorepad_status_undone, text(R.string.scorepad_overs, 0, 1)),
            script.ui(undoneBall = undone).status
        )

        assertNull(ready().ui().status)
    }

    // The deck

    @Test
    fun `the keypad shows when nothing has to be picked`() {
        assertEquals(DeckUi.Keypad, ready().ui().deck)
        assertEquals(DeckUi.PickByes, ready().ui(input = KeypadInput.Byes).deck)
        assertEquals(DeckUi.PickDismissal, ready().ui(input = KeypadInput.Dismissal).deck)
        assertEquals(
            DeckUi.PickRunOutBatter(
                striker = UiText.Dynamic("Sameer"),
                nonStriker = text(R.string.scorepad_player_default, 2)
            ),
            ready().ui(input = KeypadInput.RunOutBatter).deck
        )
    }

    @Test
    fun `the openers are picked from the batting squad, striker first`() {
        val first = settings.script().ui().deck as DeckUi.PickPlayer
        assertEquals(PlayerPick.STRIKER, first.pick)
        assertEquals(listOf(0, 1, 2, 3), first.options.map { it.player })
        assertEquals(text(R.string.scorepad_pick_from, UiText.Dynamic("Gully Kings")), first.team)

        val second = settings.script().ui(pickedStriker = 2).deck as DeckUi.PickPlayer
        assertEquals(PlayerPick.NON_STRIKER, second.pick)
        assertEquals(listOf(0, 1, 3), second.options.map { it.player })
    }

    @Test
    fun `only batters who have not batted can come in after a wicket`() {
        val deck = ready().bowl(MatchEvent.Wicket(Dismissal.BOWLED)).ui().deck as DeckUi.PickPlayer

        assertEquals(PlayerPick.NEW_BATTER, deck.pick)
        assertEquals(listOf(2, 3), deck.options.map { it.player })
    }

    @Test
    fun `the bowler of the last over is shown but cannot be picked`() {
        val deck = ready().repeat(6, Runs(1)).ui().deck as DeckUi.PickPlayer

        assertEquals(PlayerPick.BOWLER, deck.pick)
        assertEquals(text(R.string.scorepad_pick_next_bowler, 2), deck.title)
        assertEquals(text(R.string.scorepad_pick_from, UiText.Dynamic("Street Tigers")), deck.team)
        val lastBowler = deck.options.first { it.player == 0 }
        assertFalse(lastBowler.enabled)
        assertEquals(text(R.string.scorepad_pick_bowled_last), lastBowler.detail)
        assertTrue(deck.options.filter { it.player != 0 }.all { it.enabled })
    }

    @Test
    fun `the first over asks who bowls first`() {
        val deck = settings.script().record(
            MatchEvent.OpenersChosen(0, 1)
        ).ui().deck as DeckUi.PickPlayer

        assertEquals(text(R.string.scorepad_pick_first_bowler), deck.title)
    }

    @Test
    fun `the innings break replaces the keypad with the score and the target`() {
        val ui = ready().bowl(Runs(6), Runs(4)).record(MatchEvent.EndInnings).ui()

        assertEquals(
            DeckUi.InningsBreak(
                summary = text(
                    R.string.scorepad_break_summary,
                    UiText.Dynamic("Gully Kings"),
                    10,
                    0,
                    text(R.string.scorepad_overs, 0, 2)
                ),
                target = text(R.string.scorepad_break_target, 11),
                chase = text(
                    R.string.scorepad_break_chase,
                    UiText.Dynamic("Street Tigers"),
                    runs(11),
                    balls(30)
                )
            ),
            ui.deck
        )
        assertNull(ui.thisOver)
        assertFalse(ui.menu.canEndInnings)
        assertFalse(ui.menu.canSwapStrike)
        assertTrue(ui.canUndo)
    }

    @Test
    fun `a finished match shows the match over panel`() {
        val ui = ready().bowl(Runs(1)).startChase().bowl(Runs(2)).ui()

        assertEquals(DeckUi.MatchOver, ui.deck)
        assertEquals(text(R.string.scorepad_tag_finished), ui.header.tag)
    }

    // Menu and dialogs

    @Test
    fun `end innings asks about the innings, or about the match in the chase`() {
        val first = ready().bowl(Runs(4)).ui(dialog = ScorepadDialog.ConfirmEndInnings).dialog
        assertEquals(
            ScorepadDialogUi.ConfirmEndInnings(
                title = text(R.string.scorepad_end_innings_title),
                message = text(
                    R.string.scorepad_end_innings_message,
                    UiText.Dynamic("Gully Kings"),
                    4,
                    0,
                    text(R.string.scorepad_overs, 0, 1)
                )
            ),
            first
        )

        val chase = ready().bowl(Runs(4)).startChase().ui(dialog = ScorepadDialog.ConfirmEndInnings)
        val dialog = chase.dialog as ScorepadDialogUi.ConfirmEndInnings
        assertEquals(text(R.string.scorepad_end_match_title), dialog.title)
    }

    @Test
    fun `the menu offers swap and end innings only while an innings is on`() {
        val menu = ready().ui().menu
        assertTrue(menu.canSwapStrike)
        assertTrue(menu.canEndInnings)

        val wicketMenu = ready().bowl(MatchEvent.Wicket(Dismissal.BOWLED)).ui().menu
        assertFalse(wicketMenu.canSwapStrike)
        assertTrue(wicketMenu.canEndInnings)
    }

    // Loading and errors

    @Test
    fun `loading and errors map to their own states`() {
        assertEquals(ScorepadUiState.Loading, buildScorepadUiState(ScorepadSession.Loading))
        assertEquals(
            ScorepadUiState.Error(UiText.StringResource(R.string.scorepad_error_not_found)),
            buildScorepadUiState(ScorepadSession.Failed(AppError.NotFound))
        )
        assertEquals(
            ScorepadUiState.Error(UiText.StringResource(R.string.scorepad_error_storage)),
            buildScorepadUiState(ScorepadSession.Failed(AppError.Storage))
        )
        assertNotNull(ready().ui())
    }
}
