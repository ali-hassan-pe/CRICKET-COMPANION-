package com.gullycricket.domain.summary

import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.result.MatchResult
import com.gullycricket.domain.result.ResultCalculator
import com.gullycricket.domain.scoring.BatterScore
import com.gullycricket.domain.scoring.BowlerFigures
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

/** Player of the match: 1 per run, +1 per four, +2 per six, 25 per wicket, 12 per maiden. */
class PlayerOfTheMatchPickerTest {

    private val picker = PlayerOfTheMatchPicker()
    private val settings = matchSettings(oversPerInnings = 1, playersPerSide = 4)

    private fun MatchScript.pick(): PlayerOfTheMatch? =
        picker.pick(state, checkNotNull(ResultCalculator().resultOf(state)))

    @Test
    fun `runs and boundary bonuses pick the top scorer`() {
        val match = settings.script()
            .bowl(Runs(6), Runs(4), Runs(0), Runs(0), Runs(0), Runs(0))
            .startChase()
            .repeat(6, Runs(1))

        val pick = match.pick()

        assertEquals(TeamSide.TEAM_ONE, pick?.side)
        assertEquals(0, pick?.player)
        assertEquals(
            BatterScore(player = 0, runs = 10, balls = 6, fours = 1, sixes = 1),
            pick?.batting
        )
        // 10 runs + 1 for the four + 2 for the six.
        assertEquals(13, pick?.points)
    }

    @Test
    fun `an all-rounder's wickets and runs are added together`() {
        val match = settings.script()
            .bowl(
                Runs(6),
                Wicket(Dismissal.BOWLED),
                Wicket(Dismissal.CAUGHT),
                Wicket(Dismissal.LBW)
            )
            .startChase()
            .bowl(Runs(6), Runs(1))

        val pick = match.pick()

        // Team 2's first player bowled the first innings (3 wickets) and opened the chase.
        assertEquals(TeamSide.TEAM_TWO, pick?.side)
        assertEquals(0, pick?.player)
        assertEquals(3, pick?.bowling?.wickets)
        assertEquals(7, pick?.batting?.runs)
        assertEquals(3 * 25 + 7 + 2, pick?.points)
    }

    @Test
    fun `a maiden over is worth 12 points`() {
        val twoOvers = settings.copy(oversPerInnings = 2)
        val match = twoOvers.script()
            .repeat(6, Runs(0))
            .repeat(6, Runs(1))
            .startChase()
            .bowl(Runs(4), Runs(4))

        val pick = match.pick()

        assertEquals(TeamSide.TEAM_TWO, pick?.side)
        assertEquals(0, pick?.player)
        assertEquals(1, pick?.bowling?.maidens)
        // A maiden (12), plus 8 runs and two four bonuses.
        assertEquals(12 + 8 + 2, pick?.points)
    }

    @Test
    fun `equal points go to the winning side`() {
        // Each opener hits one four (5 points); Team 2 wins with a wide.
        val match = settings.script()
            .bowl(Runs(4), Runs(0), Runs(0), Runs(0), Runs(0), Runs(0))
            .startChase()
            .bowl(Runs(4), MatchEvent.Wide)

        val pick = match.pick()

        assertEquals(TeamSide.TEAM_TWO, pick?.side)
        assertEquals(5, pick?.points)
    }

    @Test
    fun `on equal points the bigger run scorer wins, then whoever comes first`() {
        val state = finishedState(
            firstInnings = InningsState(
                battingSide = TeamSide.TEAM_ONE,
                batters = listOf(
                    BatterScore(player = 0, runs = 10),
                    BatterScore(player = 1, runs = 10)
                ),
                bowlers = listOf(BowlerFigures(player = 0))
            ),
            secondInnings = InningsState(
                battingSide = TeamSide.TEAM_TWO,
                batters = listOf(BatterScore(player = 0, runs = 25)),
                bowlers = listOf(BowlerFigures(player = 2, wickets = 1))
            )
        )

        // Team 2's batter (25 runs) and Team 1's bowler (1 wicket) both have 25 points. In a
        // tie neither side won, so the batter's runs decide it.
        val tie = picker.pick(state, MatchResult.Tied)
        assertEquals(TeamSide.TEAM_TWO, tie?.side)
        assertEquals(0, tie?.player)

        // Team 1's two batters have 10 each; the first in the squad is picked.
        val noBigScorers = state.copy(
            secondInnings = state.secondInnings?.copy(
                batters = listOf(BatterScore(player = 0, runs = 2)),
                bowlers = emptyList()
            )
        )
        val teamOneWon = picker.pick(noBigScorers, MatchResult.WonByRuns(TeamSide.TEAM_ONE, 8))
        assertEquals(TeamSide.TEAM_ONE, teamOneWon?.side)
        assertEquals(0, teamOneWon?.player)
    }

    @Test
    fun `in a tie with equal points Team 1 is listed first`() {
        val state = finishedState(
            firstInnings = InningsState(
                battingSide = TeamSide.TEAM_TWO,
                batters = listOf(BatterScore(player = 3, runs = 6))
            ),
            secondInnings = InningsState(
                battingSide = TeamSide.TEAM_ONE,
                batters = listOf(BatterScore(player = 2, runs = 6))
            )
        )

        val pick = picker.pick(state, MatchResult.Tied)

        assertEquals(TeamSide.TEAM_ONE, pick?.side)
        assertEquals(2, pick?.player)
    }

    @Test
    fun `nobody is picked when nobody scored a point`() {
        val state = finishedState(
            firstInnings = InningsState(
                battingSide = TeamSide.TEAM_ONE,
                batters = listOf(BatterScore(player = 0), BatterScore(player = 1)),
                bowlers = listOf(BowlerFigures(player = 0, legalBalls = 2))
            ),
            secondInnings = InningsState(
                battingSide = TeamSide.TEAM_TWO,
                batters = listOf(BatterScore(player = 0)),
                bowlers = listOf(BowlerFigures(player = 1, legalBalls = 1))
            )
        )

        assertNull(picker.pick(state, MatchResult.Tied))
    }

    @Test
    fun `there is no pick before the second innings`() {
        val firstInnings = settings.script().bowl(Runs(6)).state

        assertNull(picker.pick(firstInnings, MatchResult.Tied))
    }

    private fun finishedState(firstInnings: InningsState, secondInnings: InningsState) = MatchState(
        settings = settings,
        phase = MatchPhase.FINISHED,
        firstInnings = firstInnings,
        secondInnings = secondInnings
    )
}
