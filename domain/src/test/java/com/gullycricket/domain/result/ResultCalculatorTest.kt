package com.gullycricket.domain.result

import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.InningsState
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.Wicket
import com.gullycricket.domain.scoring.MatchPhase
import com.gullycricket.domain.scoring.MatchState
import com.gullycricket.testing.MatchScript
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** SUM-02: the spec's result rules. */
class ResultCalculatorTest {

    private val calculator = ResultCalculator()

    /** One over, 4 a side: all out at 3 wickets. Team 1 bats first unless a test says not. */
    private val settings = matchSettings(oversPerInnings = 1, playersPerSide = 4)

    /** Team 1 makes 6 off the over, then Team 2 starts the chase. */
    private fun chasingSix(script: MatchScript = settings.script()): MatchScript =
        script.repeat(6, Runs(1)).startChase()

    @Test
    fun `the chasing side passes the target and wins by the wickets it had left`() {
        val match = chasingSix().bowl(Runs(6), Runs(1))

        assertEquals(
            MatchResult.WonByWickets(winner = TeamSide.TEAM_TWO, wickets = 3),
            calculator.resultOf(match.state)
        )
    }

    @Test
    fun `losing all but one wicket and then passing the target wins by 1 wicket`() {
        val match = chasingSix()
            .bowl(Wicket(Dismissal.BOWLED), Wicket(Dismissal.CAUGHT), Runs(6), Runs(1))

        assertEquals(
            MatchResult.WonByWickets(winner = TeamSide.TEAM_TWO, wickets = 1),
            calculator.resultOf(match.state)
        )
    }

    @Test
    fun `the chasing side falls short and loses by the difference in runs`() {
        val match = settings.script().repeat(6, Runs(2)).startChase().repeat(6, Runs(1))

        assertEquals(
            MatchResult.WonByRuns(winner = TeamSide.TEAM_ONE, runs = 6),
            calculator.resultOf(match.state)
        )
    }

    @Test
    fun `falling short by one run loses by 1 run`() {
        val match = chasingSix().repeat(5, Runs(1)).bowl(Runs(0))

        assertEquals(
            MatchResult.WonByRuns(winner = TeamSide.TEAM_ONE, runs = 1),
            calculator.resultOf(match.state)
        )
    }

    @Test
    fun `being bowled out short of the target loses by the difference in runs`() {
        val match = chasingSix().bowl(
            Runs(4),
            Wicket(Dismissal.BOWLED),
            Wicket(Dismissal.LBW),
            Wicket(Dismissal.STUMPED)
        )

        assertEquals(
            MatchResult.WonByRuns(winner = TeamSide.TEAM_ONE, runs = 2),
            calculator.resultOf(match.state)
        )
    }

    @Test
    fun `level scores give a tie`() {
        val match = chasingSix().bowl(Runs(6)).repeat(5, Runs(0))

        assertEquals(MatchResult.Tied, calculator.resultOf(match.state))
        assertNull(MatchResult.Tied.winningSide)
    }

    @Test
    fun `the winner is right when Team 2 batted first`() {
        val teamTwoFirst = settings.copy(battingFirst = TeamSide.TEAM_TWO)

        val chased = chasingSix(teamTwoFirst.script()).bowl(Runs(6), Runs(1))
        val defended = teamTwoFirst.script().repeat(6, Runs(2)).startChase().repeat(6, Runs(1))

        assertEquals(
            MatchResult.WonByWickets(winner = TeamSide.TEAM_ONE, wickets = 3),
            calculator.resultOf(chased.state)
        )
        assertEquals(
            MatchResult.WonByRuns(winner = TeamSide.TEAM_TWO, runs = 6),
            calculator.resultOf(defended.state)
        )
    }

    @Test
    fun `ending the chase early from the menu settles the result on the scores so far`() {
        val match = chasingSix().bowl(Runs(2)).record(MatchEvent.EndInnings)

        assertEquals(
            MatchResult.WonByRuns(winner = TeamSide.TEAM_ONE, runs = 4),
            calculator.resultOf(match.state)
        )
    }

    @Test
    fun `a match still being played has no result`() {
        val firstInnings = settings.script().bowl(Runs(4))
        val inningsBreak = settings.script().repeat(6, Runs(1))
        val chase = chasingSix().bowl(Runs(4))

        assertNull(calculator.resultOf(settings.script().state))
        assertNull(calculator.resultOf(firstInnings.state))
        assertNull(calculator.resultOf(inningsBreak.state))
        assertNull(calculator.resultOf(chase.state))
    }

    @Test
    fun `a finished match with no second innings, which the engine never makes, has no result`() {
        val inconsistent = MatchState(
            settings = settings,
            phase = MatchPhase.FINISHED,
            firstInnings = InningsState(battingSide = TeamSide.TEAM_ONE, runs = 10)
        )

        assertNull(calculator.resultOf(inconsistent))
    }

    @Test
    fun `the winning side of each result`() {
        assertEquals(
            TeamSide.TEAM_ONE,
            MatchResult.WonByRuns(TeamSide.TEAM_ONE, runs = 3).winningSide
        )
        assertEquals(
            TeamSide.TEAM_TWO,
            MatchResult.WonByWickets(TeamSide.TEAM_TWO, wickets = 2).winningSide
        )
    }
}
