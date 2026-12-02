package com.gullycricket.feature.summary

import com.gullycricket.R
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.BatterEnd
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.Wicket
import com.gullycricket.domain.scoring.ScoringEngine
import com.gullycricket.domain.summary.FinishDetailsCalculator
import com.gullycricket.domain.summary.MatchSummaryBuilder
import com.gullycricket.domain.summary.PlayerOfTheMatchPicker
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

/** The spec's SUM-02 to SUM-05 unit tests, and the scorecards, on real scored matches. */
class SummaryUiStateMapperTest {

    private val engine = ScoringEngine()
    private val builder = MatchSummaryBuilder(
        engine,
        FinishDetailsCalculator(engine),
        PlayerOfTheMatchPicker()
    )

    /** One over a side, 4 a side; Gully Kings bat first. Some players are named. */
    private val settings = matchSettings(
        teamOneName = "Gully Kings",
        teamTwoName = "Street Tigers",
        oversPerInnings = 1,
        playersPerSide = 4,
        teamOnePlayers = listOf("Sameer", "Zubair", "", ""),
        teamTwoPlayers = listOf("Farhan", "", "", "")
    )

    /** Gully Kings make 6 off the over with six singles. */
    private fun firstInningsOfSix(script: MatchScript = settings.script()): MatchScript =
        script.repeat(6, Runs(1)).startChase()

    private fun MatchScript.ui(
        undoAllowed: Boolean = true,
        dialog: SummaryDialog? = null,
        isUndoing: Boolean = false
    ): SummaryUiState.Ready {
        val session = SummarySession.Loaded(
            summary = builder.build(completed()),
            finishedAt = UiText.Dynamic(FINISHED_AT),
            dialog = dialog,
            isUndoing = isUndoing
        )
        return buildSummaryUiState(session, undoAllowed) as SummaryUiState.Ready
    }

    private fun team(name: String) = UiText.Dynamic(name)

    private fun count(id: Int, quantity: Int) =
        UiText.PluralResource(id, quantity, persistentListOf(quantity))

    // SUM-02

    @Test
    fun `the chasing side passing the target wins by the wickets left`() {
        val result = firstInningsOfSix().bowl(Runs(6), Runs(1)).ui().result

        assertEquals(
            UiText.PluralResource(
                R.plurals.summary_won_by_wickets,
                3,
                persistentListOf(team("Street Tigers"), 3)
            ),
            result.headline
        )
        assertEquals(TeamSide.TEAM_TWO, result.winner)
    }

    @Test
    fun `a one-wicket win uses the singular`() {
        val result = firstInningsOfSix()
            .bowl(Wicket(Dismissal.BOWLED), Wicket(Dismissal.BOWLED), Runs(6), Runs(1))
            .ui()
            .result

        assertEquals(
            UiText.PluralResource(
                R.plurals.summary_won_by_wickets,
                1,
                persistentListOf(team("Street Tigers"), 1)
            ),
            result.headline
        )
    }

    @Test
    fun `falling short loses by the run difference, and by 1 run in the singular`() {
        val bySix = settings.script().repeat(6, Runs(2)).startChase().repeat(6, Runs(1)).ui()
        val byOne = firstInningsOfSix().repeat(5, Runs(1)).bowl(Runs(0)).ui()

        assertEquals(
            UiText.PluralResource(
                R.plurals.summary_won_by_runs,
                6,
                persistentListOf(team("Gully Kings"), 6)
            ),
            bySix.result.headline
        )
        assertEquals(
            UiText.PluralResource(
                R.plurals.summary_won_by_runs,
                1,
                persistentListOf(team("Gully Kings"), 1)
            ),
            byOne.result.headline
        )
    }

    @Test
    fun `level scores are a tie`() {
        val result = firstInningsOfSix().bowl(Runs(6)).repeat(5, Runs(0)).ui().result

        assertEquals(UiText.StringResource(R.string.summary_tied), result.headline)
        assertNull(result.winner)
    }

    @Test
    fun `the winner is right when Team 2 batted first`() {
        val teamTwoFirst = settings.copy(battingFirst = TeamSide.TEAM_TWO)

        val ready = firstInningsOfSix(teamTwoFirst.script()).bowl(Runs(6), Runs(1)).ui()

        assertEquals(TeamSide.TEAM_ONE, ready.result.winner)
        assertEquals(
            UiText.PluralResource(
                R.plurals.summary_won_by_wickets,
                3,
                persistentListOf(team("Gully Kings"), 3)
            ),
            ready.result.headline
        )
        assertEquals(listOf(TeamSide.TEAM_TWO, TeamSide.TEAM_ONE), ready.innings.map { it.side })
    }

    // Finish details

    @Test
    fun `a chase won early shows the balls to spare and the last-ball chase`() {
        val result = firstInningsOfSix().bowl(Runs(6), Runs(1)).ui().result

        assertEquals(count(R.plurals.summary_balls_to_spare, 4), result.finish)
        assertEquals(
            UiText.StringResource(
                R.string.summary_needed,
                persistentListOf(
                    count(R.plurals.summary_runs, 1),
                    count(R.plurals.summary_last_balls, 5)
                )
            ),
            result.lastBall
        )
    }

    @Test
    fun `a chase won off the last ball says so`() {
        val result = firstInningsOfSix().repeat(5, Runs(1)).bowl(Runs(2)).ui().result

        assertEquals(UiText.StringResource(R.string.summary_won_last_ball), result.finish)
    }

    @Test
    fun `a defended total, a tie and an early finish each have their own line`() {
        val defended = firstInningsOfSix().repeat(6, Runs(0)).ui().result
        val tied = firstInningsOfSix().bowl(Runs(6)).repeat(5, Runs(0)).ui().result
        val endedEarly = firstInningsOfSix().bowl(Runs(2)).record(MatchEvent.EndInnings).ui().result

        assertEquals(
            UiText.StringResource(
                R.string.summary_defended,
                persistentListOf(team("Gully Kings"), 6)
            ),
            defended.finish
        )
        assertEquals(
            UiText.StringResource(R.string.summary_scores_level, persistentListOf(6)),
            tied.finish
        )
        assertEquals(UiText.StringResource(R.string.summary_ended_early), endedEarly.finish)
        assertNull(endedEarly.lastBall)
    }

    // SUM-03

    @Test
    fun `the format line has the overs and players`() {
        val format = firstInningsOfSix().bowl(Runs(6), Runs(1)).ui().format

        assertEquals(
            UiText.StringResource(R.string.summary_format_overs, persistentListOf(1)),
            format.overs
        )
        assertEquals(
            UiText.PluralResource(R.plurals.summary_format_players, 4, persistentListOf(4, 3)),
            format.players
        )
        assertEquals(
            UiText.StringResource(
                R.string.summary_format_spoken,
                persistentListOf(
                    count(R.plurals.summary_overs, 1),
                    count(R.plurals.summary_players, 4)
                )
            ),
            format.spoken
        )
        assertEquals(UiText.Dynamic(FINISHED_AT), format.finishedAt)
    }

    // SUM-04 and SUM-05

    @Test
    fun `both innings are listed in batting order with score, overs and extras`() {
        val ready = settings.script()
            .bowl(Runs(4), MatchEvent.Wide, MatchEvent.NoBall, MatchEvent.Byes(2))
            .repeat(4, Runs(0))
            .startChase()
            .bowl(Runs(6), Runs(4))
            .ui()

        val (first, second) = ready.innings
        assertEquals(1, first.number)
        assertEquals(team("Gully Kings"), first.team)
        assertEquals(8, first.runs)
        assertEquals(0, first.wickets)
        assertEquals(
            UiText.StringResource(
                R.string.summary_overs_of,
                persistentListOf(overs(1, 0), overs(1, 0))
            ),
            first.overs
        )
        assertEquals(
            UiText.StringResource(R.string.summary_extras, persistentListOf(4)),
            first.extras
        )
        assertEquals(
            UiText.StringResource(R.string.summary_extras_detail, persistentListOf(1, 1, 2)),
            first.extrasDetail
        )
        assertEquals(UiText.StringResource(R.string.summary_end_overs), first.end)
        assertEquals(
            UiText.StringResource(R.string.summary_set_target, persistentListOf(9)),
            first.detail
        )
        assertEquals(2, second.number)
        assertEquals(team("Street Tigers"), second.team)
        assertEquals(10, second.runs)
        assertEquals(UiText.StringResource(R.string.summary_end_target), second.end)
        // Target 9 off 6 balls: 9.00 an over.
        assertEquals(
            UiText.StringResource(
                R.string.summary_chase_detail,
                persistentListOf(
                    9,
                    UiText.StringResource(R.string.summary_two_decimals, persistentListOf(9, 0))
                )
            ),
            second.detail
        )
    }

    @Test
    fun `only the winning innings is marked as the winner`() {
        val ready = firstInningsOfSix().bowl(Runs(6), Runs(1)).ui()

        val (first, second) = ready.innings
        assertFalse(first.isWinner)
        assertTrue(first.isRunnerUp)
        assertTrue(second.isWinner)
        assertFalse(second.isRunnerUp)
    }

    @Test
    fun `a tie marks nobody`() {
        val ready = firstInningsOfSix().bowl(Runs(6)).repeat(5, Runs(0)).ui()

        ready.innings.forEach { innings ->
            assertFalse(innings.isWinner)
            assertFalse(innings.isRunnerUp)
        }
    }

    // Batting and bowling cards

    @Test
    fun `each batter says how they got out, with the bowler's name`() {
        val eleven = matchSettings(
            oversPerInnings = 2,
            playersPerSide = 11,
            teamTwoPlayers = listOf("Farhan", "Bunty")
        )
        val ready = eleven.script()
            .bowl(Wicket(Dismissal.CAUGHT), Wicket(Dismissal.BOWLED), Wicket(Dismissal.LBW))
            .repeat(3, Runs(0))
            .bowl(Wicket(Dismissal.STUMPED), Wicket(Dismissal.HIT_WICKET))
            .bowl(Wicket(Dismissal.RUN_OUT, BatterEnd.STRIKER))
            .repeat(3, Runs(0))
            .startChase()
            .bowl(Runs(1))
            .ui()

        val howOut = ready.innings.first().batters.associate { it.player to it.howOut }
        val farhan = persistentListOf<Any>(UiText.Dynamic("Farhan"))
        val bunty = persistentListOf<Any>(UiText.Dynamic("Bunty"))
        assertEquals(UiText.StringResource(R.string.summary_out_caught, farhan), howOut[0])
        assertEquals(UiText.StringResource(R.string.summary_out_bowled, farhan), howOut[2])
        assertEquals(UiText.StringResource(R.string.summary_out_lbw, farhan), howOut[3])
        assertEquals(UiText.StringResource(R.string.summary_out_stumped, bunty), howOut[1])
        assertEquals(UiText.StringResource(R.string.summary_out_hit_wicket, bunty), howOut[5])
        assertEquals(UiText.StringResource(R.string.summary_out_run_out), howOut[6])
        assertEquals(UiText.StringResource(R.string.summary_not_out), howOut[4])
        assertEquals(UiText.StringResource(R.string.summary_not_out), howOut[7])
        assertEquals(
            listOf(0, 1, 2, 3, 4, 5, 6, 7),
            ready.innings.first().batters.map {
                it.player
            }
        )
    }

    @Test
    fun `a batter's row has runs, balls, boundaries and strike rate`() {
        // Gully Kings make 10; Farhan faces all three balls of the chase and wins it.
        val ready = settings.script()
            .repeat(5, Runs(2))
            .bowl(Runs(0))
            .startChase()
            .bowl(Runs(6), Runs(4), Runs(1))
            .ui()

        val farhan = ready.innings.last().batters.first()
        assertEquals(UiText.Dynamic("Farhan"), farhan.name)
        assertEquals(11, farhan.runs)
        assertEquals(
            UiText.StringResource(R.string.summary_balls_faced, persistentListOf(3)),
            farhan.balls
        )
        assertEquals(
            UiText.StringResource(R.string.summary_boundaries, persistentListOf(1, 1)),
            farhan.boundaries
        )
        // 11 off 3 is 366.67, shown to one decimal.
        assertEquals(
            UiText.StringResource(R.string.summary_one_decimal, persistentListOf(366, 7)),
            farhan.strikeRate
        )
        // The other opener never faced a ball: no strike rate, and named by squad place.
        val other = ready.innings.last().batters[1]
        assertEquals(
            UiText.StringResource(R.string.summary_player_default, persistentListOf(2)),
            other.name
        )
        assertEquals(UiText.StringResource(R.string.summary_no_rate), other.strikeRate)
    }

    @Test
    fun `the batter who hit the winning runs is marked`() {
        val ready = firstInningsOfSix().bowl(Runs(6), Runs(1)).ui()

        val (hitter, partner) = ready.innings.last().batters
        assertEquals(UiText.StringResource(R.string.summary_winning_runs), hitter.winningHit)
        assertNull(partner.winningHit)
        assertTrue(ready.innings.first().batters.all { it.winningHit == null })

        val four = firstInningsOfSix().bowl(Runs(4), Runs(4)).ui()
        assertEquals(
            UiText.StringResource(R.string.summary_winning_four),
            four.innings.last().batters.first().winningHit
        )
        val six = firstInningsOfSix().bowl(Runs(1), Runs(6)).ui()
        assertEquals(
            UiText.StringResource(R.string.summary_winning_six),
            six.innings.last().batters[1].winningHit
        )
    }

    @Test
    fun `bowlers show overs, maidens, runs, wickets and economy`() {
        val ready = settings.copy(oversPerInnings = 2).script()
            .repeat(6, Runs(0))
            .bowl(Wicket(Dismissal.BOWLED))
            .repeat(5, Runs(1))
            .startChase()
            .bowl(Runs(6))
            .ui()

        val (first, second) = ready.innings.first().bowlers
        assertEquals(UiText.Dynamic("Farhan"), first.name)
        assertEquals(overs(1, 0), first.overs)
        assertEquals(1, first.maidens)
        assertEquals(0, first.runs)
        assertEquals(
            UiText.StringResource(R.string.summary_two_decimals, persistentListOf(0, 0)),
            first.economy
        )
        assertEquals(1, second.wickets)
        assertEquals(5, second.runs)
        assertEquals(
            UiText.StringResource(
                R.string.summary_bowler_figures,
                persistentListOf(overs(1, 0), 0, 5, 1)
            ),
            second.figures
        )
    }

    @Test
    fun `a bowler who bowled only a wide has no economy, and one who bowled nothing is left out`() {
        // Gully Kings make nothing; a second bowler is picked, then the umpire ends the innings.
        // Street Tigers win with a wide off the first ball.
        val ready = settings.copy(oversPerInnings = 2).script()
            .repeat(6, Runs(0))
            .makePicks()
            .record(MatchEvent.EndInnings)
            .startChase()
            .bowl(MatchEvent.Wide)
            .ui()

        assertEquals(listOf(0), ready.innings.first().bowlers.map { it.player })
        val wideOnly = ready.innings.last().bowlers.single()
        assertEquals(UiText.StringResource(R.string.summary_no_rate), wideOnly.economy)
        assertEquals(1, wideOnly.runs)
    }

    // Player of the match

    @Test
    fun `the player of the match shows the name, team, performance and points`() {
        // Farhan bowls a maiden with a wicket, then opens the chase and hits the winning six.
        val ready = settings.script()
            .bowl(Wicket(Dismissal.BOWLED))
            .repeat(5, Runs(0))
            .startChase()
            .bowl(Runs(6))
            .ui()

        val player = ready.playerOfTheMatch
        assertEquals(TeamSide.TEAM_TWO, player?.side)
        assertEquals(
            UiText.StringResource(
                R.string.summary_player_team,
                persistentListOf(UiText.Dynamic("Farhan"), team("Street Tigers"))
            ),
            player?.name
        )
        assertEquals(
            UiText.StringResource(
                R.string.summary_potm_both,
                persistentListOf(
                    UiText.StringResource(
                        R.string.summary_potm_batting,
                        persistentListOf(6, UiText.StringResource(R.string.summary_not_out_mark), 1)
                    ),
                    UiText.StringResource(
                        R.string.summary_potm_bowling,
                        persistentListOf(1, 0, overs(1, 0))
                    )
                )
            ),
            player?.performance
        )
        // 6 runs, a six (+2), a wicket (+25) and a maiden (+12).
        assertEquals(45, player?.points)
    }

    // Undo, dialogs and errors

    @Test
    fun `undo, its dialog and its progress pass through`() {
        val script = firstInningsOfSix().bowl(Runs(6), Runs(1))

        val ready = script.ui(undoAllowed = true, dialog = SummaryDialog.ConfirmUndo)
        val busy = script.ui(undoAllowed = false, isUndoing = true)

        assertTrue(ready.canUndo)
        assertEquals(SummaryDialogUi.ConfirmUndo, ready.dialog)
        assertFalse(busy.canUndo)
        assertTrue(busy.isUndoing)
        assertNull(busy.dialog)
    }

    @Test
    fun `a storage error can be tried again, a missing match cannot`() {
        assertEquals(SummaryUiState.Loading, buildSummaryUiState(SummarySession.Loading, false))
        assertEquals(
            SummaryUiState.Error(UiText.StringResource(R.string.summary_error_not_saved), true),
            buildSummaryUiState(SummarySession.Failed(AppError.Storage), true)
        )
        assertEquals(
            SummaryUiState.Error(UiText.StringResource(R.string.summary_error_not_found), false),
            buildSummaryUiState(SummarySession.Failed(AppError.NotFound), true)
        )
    }

    private fun overs(over: Int, ball: Int) =
        UiText.StringResource(R.string.summary_overs_value, persistentListOf(over, ball))

    private companion object {
        const val FINISHED_AT = "Nov 26, 2026, 4:45 PM"
    }
}
