package com.gullycricket.domain.summary

import com.gullycricket.domain.scoring.Chase
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.Wicket
import com.gullycricket.domain.scoring.ScoringEngine
import com.gullycricket.testing.MatchScript
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The finish details under the headline: balls to spare, the last-ball chase, the winning hit. */
class FinishDetailsCalculatorTest {

    private val engine = ScoringEngine()
    private val calculator = FinishDetailsCalculator(engine)

    /** One over, 4 a side: Team 1 makes 6, so Team 2 needs 7 off 6 balls. */
    private val settings = matchSettings(oversPerInnings = 1, playersPerSide = 4)
    private val chase: MatchScript = settings.script().repeat(6, Runs(1)).startChase()

    private fun MatchScript.details(): FinishDetails = calculator.detailsOf(completed(), state)

    @Test
    fun `a chase won early has balls to spare and a winning hit`() {
        val details = chase.bowl(Runs(6), Runs(1)).details()

        assertEquals(4, details.ballsToSpare)
        assertEquals(Chase(target = 7, runsNeeded = 1, ballsLeft = 5), details.beforeLastBall)
        assertEquals(WinningHit(batter = 0, runs = 1), details.winningHit)
    }

    @Test
    fun `a chase won off the last ball has none to spare`() {
        // Five singles leave player 1 on strike for the last ball.
        val details = chase.repeat(5, Runs(1)).bowl(Runs(2)).details()

        assertEquals(0, details.ballsToSpare)
        assertEquals(Chase(target = 7, runsNeeded = 2, ballsLeft = 1), details.beforeLastBall)
        assertEquals(WinningHit(batter = 1, runs = 2), details.winningHit)
    }

    @Test
    fun `winning runs from an extra have no winning hit`() {
        val details = chase.bowl(Runs(6), MatchEvent.Wide).details()

        assertEquals(5, details.ballsToSpare)
        assertEquals(Chase(target = 7, runsNeeded = 1, ballsLeft = 5), details.beforeLastBall)
        assertNull(details.winningHit)
    }

    @Test
    fun `a chase that fell short shows what was needed before the last ball`() {
        val details = chase.repeat(5, Runs(1)).bowl(Runs(0)).details()

        assertNull(details.ballsToSpare)
        assertEquals(Chase(target = 7, runsNeeded = 2, ballsLeft = 1), details.beforeLastBall)
        assertNull(details.winningHit)
    }

    @Test
    fun `an all-out chase shows what was needed before the last wicket`() {
        val details = chase.bowl(
            Runs(4),
            Wicket(Dismissal.BOWLED),
            Wicket(Dismissal.CAUGHT),
            Wicket(Dismissal.RUN_OUT)
        ).details()

        assertNull(details.ballsToSpare)
        assertEquals(Chase(target = 7, runsNeeded = 3, ballsLeft = 3), details.beforeLastBall)
    }

    @Test
    fun `a tie shows the last-ball chase only`() {
        val details = chase.bowl(Runs(6)).repeat(5, Runs(0)).details()

        assertEquals(FinishDetails(null, Chase(7, runsNeeded = 1, ballsLeft = 1), null), details)
    }

    @Test
    fun `a match the umpire ended has no last ball`() {
        val details = chase.bowl(Runs(2)).record(MatchEvent.EndInnings).details()

        assertEquals(
            FinishDetails(ballsToSpare = null, beforeLastBall = null, winningHit = null),
            details
        )
    }

    @Test
    fun `the summary holds the scorecard, the finish details and the player of the match`() {
        val match = chase.bowl(Runs(6), Runs(1))
        val builder = MatchSummaryBuilder(engine, calculator, PlayerOfTheMatchPicker())

        val summary = builder.build(match.completed())

        assertEquals(match.state, summary.scorecard)
        assertEquals(match.details(), summary.finish)
        assertEquals(
            PlayerOfTheMatchPicker().pick(match.state, summary.completed.result),
            summary.playerOfTheMatch
        )
    }
}
