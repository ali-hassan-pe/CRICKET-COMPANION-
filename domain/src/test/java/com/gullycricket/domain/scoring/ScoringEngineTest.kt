package com.gullycricket.domain.scoring

import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.MatchEvent.Byes
import com.gullycricket.domain.scoring.MatchEvent.EndInnings
import com.gullycricket.domain.scoring.MatchEvent.NoBall
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.StartSecondInnings
import com.gullycricket.domain.scoring.MatchEvent.Wicket
import com.gullycricket.domain.scoring.MatchEvent.Wide
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The spec's scoring rules, feature by feature (SCO-01 to SCO-07). */
class ScoringEngineTest {

    private val engine = ScoringEngine()

    /** 5 overs, 6 a side: all out at 5 wickets, 30 balls an innings. */
    private val settings = matchSettings(oversPerInnings = 5, playersPerSide = 6)

    // SCO-01: scoreboard

    @Test
    fun `a new match starts at 0 for 0 in the first innings`() {
        val state = engine.start(settings)

        assertEquals(MatchPhase.FIRST_INNINGS, state.phase)
        assertEquals(TeamSide.TEAM_ONE, state.currentInnings.battingSide)
        assertEquals(0, state.currentInnings.runs)
        assertEquals(0, state.currentInnings.wickets)
        assertEquals(0, state.currentInnings.legalBalls)
    }

    @Test
    fun `the team chosen to bat first bats first`() {
        val state = engine.start(settings.copy(battingFirst = TeamSide.TEAM_TWO))

        assertEquals(TeamSide.TEAM_TWO, state.currentInnings.battingSide)
    }

    @Test
    fun `each run button adds its runs and one ball`() {
        listOf(0, 1, 2, 3, 4, 6).forEach { runs ->
            val innings = settings.script().bowl(Runs(runs)).state.currentInnings

            assertEquals("runs after a $runs", runs, innings.runs)
            assertEquals("balls after a $runs", 1, innings.legalBalls)
            assertEquals("wickets after a $runs", 0, innings.wickets)
        }
    }

    @Test
    fun `a wicket adds a wicket and one ball and no runs`() {
        val innings = settings.script().bowl(Wicket(Dismissal.BOWLED)).state.currentInnings

        assertEquals(0, innings.runs)
        assertEquals(1, innings.wickets)
        assertEquals(1, innings.legalBalls)
    }

    @Test
    fun `runs that the keypad does not offer are refused`() {
        val ready = settings.script().makePicks().state

        assertFalse(engine.canRecord(ready, Runs(5)))
        assertFalse(engine.canRecord(ready, Runs(-1)))
        assertFalse(engine.canRecord(ready, Byes(0)))
        assertFalse(engine.canRecord(ready, Byes(5)))
    }

    // Extras

    @Test
    fun `a wide adds one run and does not count as a ball`() {
        val innings = settings.script().bowl(Wide).state.currentInnings

        assertEquals(1, innings.runs)
        assertEquals(0, innings.legalBalls)
        assertEquals(1, innings.wides)
        assertEquals(1, innings.extras)
    }

    @Test
    fun `a no ball adds one run and does not count as a ball`() {
        val innings = settings.script().bowl(NoBall).state.currentInnings

        assertEquals(1, innings.runs)
        assertEquals(0, innings.legalBalls)
        assertEquals(1, innings.noBalls)
        assertEquals(1, innings.extras)
    }

    @Test
    fun `byes add their runs as extras and count as a ball`() {
        val innings = settings.script().bowl(Byes(3)).state.currentInnings

        assertEquals(3, innings.runs)
        assertEquals(1, innings.legalBalls)
        assertEquals(3, innings.byes)
        assertEquals(3, innings.extras)
    }

    // Overs

    @Test
    fun `26 legal balls are 4 overs and 2 balls`() {
        val innings = settings.script().repeat(26, Runs(1)).state.currentInnings

        assertEquals(4, innings.completedOvers)
        assertEquals(2, innings.ballsIntoOver)
    }

    @Test
    fun `6 legal balls are 1 over and 0 balls`() {
        val innings = settings.script().repeat(6, Runs(0)).state.currentInnings

        assertEquals(1, innings.completedOvers)
        assertEquals(0, innings.ballsIntoOver)
    }

    @Test
    fun `wides and no balls do not change the overs`() {
        val innings = settings.script()
            .repeat(2, Runs(1))
            .bowl(Wide, NoBall, Wide)
            .state.currentInnings

        assertEquals(0, innings.completedOvers)
        assertEquals(2, innings.ballsIntoOver)
    }

    @Test
    fun `run rate is runs times 6 divided by legal balls`() {
        assertEquals(0, RunRate.hundredths(runs = 0, legalBalls = 0))
        assertEquals(0, RunRate.hundredths(runs = 12, legalBalls = 0))
        // 45 runs off 26 balls is 10.3846... (the spec's example).
        assertEquals(1038, RunRate.hundredths(runs = 45, legalBalls = 26))
        assertEquals(600, RunRate.hundredths(runs = 6, legalBalls = 6))
        // 10.375 rounds half up to 10.38.
        assertEquals(1038, RunRate.hundredths(runs = 83, legalBalls = 48))
    }

    // SCO-04: this over

    @Test
    fun `this over keeps the balls in order, extras included`() {
        val thisOver = settings.script()
            .bowl(Runs(1), Wide, Runs(4), Wicket(Dismissal.CAUGHT))
            .state.currentInnings.thisOver

        assertEquals(
            listOf(Runs(1), Wide, Runs(4), Wicket(Dismissal.CAUGHT)),
            thisOver.map { it.delivery }
        )
    }

    @Test
    fun `this over clears after the sixth legal ball`() {
        val script = settings.script().repeat(5, Runs(1))
        assertEquals(5, script.state.currentInnings.thisOver.size)

        script.bowl(Runs(2))

        assertTrue(script.state.currentInnings.thisOver.isEmpty())
    }

    @Test
    fun `extras do not complete an over`() {
        val innings = settings.script()
            .repeat(5, Runs(1))
            .bowl(Wide, NoBall)
            .state.currentInnings

        assertEquals(7, innings.thisOver.size)
        assertEquals(0, innings.completedOvers)
    }

    @Test
    fun `each ball is numbered by over and ball, and an extra by the ball being bowled`() {
        val thisOver = settings.script()
            .repeat(6, Runs(1))
            .bowl(Runs(2), Wide, Runs(0))
            .state.currentInnings.thisOver

        assertEquals(
            listOf(1 to 1, 1 to 2, 1 to 2),
            thisOver.map { it.over to it.ball }
        )
    }

    // Innings end

    @Test
    fun `the innings ends after all overs are bowled`() {
        val script = settings.script().repeat(29, Runs(1))
        assertEquals(MatchPhase.FIRST_INNINGS, script.state.phase)

        script.bowl(Runs(1))

        assertEquals(MatchPhase.INNINGS_BREAK, script.state.phase)
        assertEquals(InningsEnd.OVERS_COMPLETE, script.state.firstInnings.end)
        assertEquals(30, script.state.firstInnings.legalBalls)
    }

    @Test
    fun `the innings ends when players minus one wickets fall`() {
        val script = settings.script().repeat(4, Wicket(Dismissal.BOWLED))
        assertEquals(MatchPhase.FIRST_INNINGS, script.state.phase)

        script.bowl(Wicket(Dismissal.BOWLED))

        assertEquals(MatchPhase.INNINGS_BREAK, script.state.phase)
        assertEquals(InningsEnd.ALL_OUT, script.state.firstInnings.end)
        assertEquals(5, script.state.firstInnings.wickets)
    }

    @Test
    fun `two players a side are all out after one wicket`() {
        val state = matchSettings(playersPerSide = 2).script()
            .bowl(Wicket(Dismissal.BOWLED))
            .state

        assertEquals(MatchPhase.INNINGS_BREAK, state.phase)
        assertNull(state.pending)
    }

    @Test
    fun `the innings ends when the umpire ends it`() {
        val state = settings.script()
            .bowl(Runs(4), Runs(1))
            .record(EndInnings)
            .state

        assertEquals(MatchPhase.INNINGS_BREAK, state.phase)
        assertEquals(InningsEnd.ENDED_BY_UMPIRE, state.firstInnings.end)
        assertEquals(5, state.firstInnings.runs)
    }

    @Test
    fun `end innings works before a ball is bowled, but not during the break`() {
        val start = engine.start(settings)
        assertTrue(engine.canRecord(start, EndInnings))

        val breakState = settings.script().record(EndInnings).state

        assertFalse(engine.canRecord(breakState, EndInnings))
    }

    // SCO-06: innings break

    @Test
    fun `scoring is not allowed during the break`() {
        val breakState = settings.script().bowl(Runs(6)).record(EndInnings).state

        listOf(Runs(1), Wide, NoBall, Byes(1), Wicket(Dismissal.BOWLED)).forEach { ball ->
            assertFalse("$ball was allowed in the break", engine.canRecord(breakState, ball))
        }
    }

    @Test
    fun `starting the second innings switches the batting team`() {
        val state = settings.script()
            .bowl(Runs(6))
            .record(EndInnings)
            .record(StartSecondInnings)
            .state

        assertEquals(MatchPhase.SECOND_INNINGS, state.phase)
        assertEquals(TeamSide.TEAM_TWO, state.currentInnings.battingSide)
        assertEquals(0, state.currentInnings.runs)
        assertEquals(PendingChoice.OPENERS, state.pending)
    }

    @Test
    fun `the second innings can only start from the break`() {
        assertFalse(engine.canRecord(engine.start(settings), StartSecondInnings))
    }

    // SCO-02: chase

    @Test
    fun `the target is the first innings score plus one`() {
        val state = settings.script().bowl(Runs(6), Runs(4)).startChase().state

        assertEquals(11, state.target)
        assertEquals(11, state.chase?.target)
    }

    @Test
    fun `there is no chase in the first innings`() {
        val state = settings.script().bowl(Runs(4)).state

        assertNull(state.chase)
        assertNull(state.target)
    }

    @Test
    fun `runs needed and balls left update after every ball`() {
        val script = settings.script().bowl(Runs(6), Runs(4)).startChase()
        assertEquals(Chase(target = 11, runsNeeded = 11, ballsLeft = 30), script.state.chase)

        script.bowl(Runs(4))
        assertEquals(Chase(target = 11, runsNeeded = 7, ballsLeft = 29), script.state.chase)

        script.bowl(Runs(0))
        assertEquals(Chase(target = 11, runsNeeded = 7, ballsLeft = 28), script.state.chase)
    }

    @Test
    fun `wides do not reduce the balls left`() {
        val state = settings.script().bowl(Runs(6), Runs(4)).startChase().bowl(Wide).state

        assertEquals(Chase(target = 11, runsNeeded = 10, ballsLeft = 30), state.chase)
    }

    // SCO-07: auto finish

    @Test
    fun `the second innings ends the moment the target is passed, even on a wide`() {
        val script = settings.script().bowl(Runs(2)).startChase().bowl(Runs(2))
        assertEquals(MatchPhase.SECOND_INNINGS, script.state.phase)

        script.bowl(Wide)

        assertEquals(MatchPhase.FINISHED, script.state.phase)
        assertEquals(InningsEnd.TARGET_REACHED, script.state.secondInnings?.end)
        assertEquals(0, script.state.chase?.runsNeeded)
    }

    @Test
    fun `a tied score does not end the chase`() {
        val state = settings.script().bowl(Runs(4)).startChase().bowl(Runs(4)).state

        assertEquals(MatchPhase.SECOND_INNINGS, state.phase)
        assertEquals(1, state.chase?.runsNeeded)
    }

    @Test
    fun `the second innings ends when the overs run out`() {
        val state = settings.script().bowl(Runs(6)).startChase().repeat(30, Runs(0)).state

        assertEquals(MatchPhase.FINISHED, state.phase)
        assertEquals(InningsEnd.OVERS_COMPLETE, state.secondInnings?.end)
    }

    @Test
    fun `the second innings ends when the wickets run out`() {
        val state = settings.script()
            .bowl(Runs(6))
            .startChase()
            .repeat(5, Wicket(Dismissal.CAUGHT))
            .state

        assertEquals(MatchPhase.FINISHED, state.phase)
        assertEquals(InningsEnd.ALL_OUT, state.secondInnings?.end)
    }

    @Test
    fun `the umpire can end the second innings, which finishes the match`() {
        val state = settings.script().bowl(Runs(6)).startChase().record(EndInnings).state

        assertEquals(MatchPhase.FINISHED, state.phase)
    }

    @Test
    fun `nothing can be recorded after the match ends`() {
        val finished = settings.script().bowl(Runs(1)).startChase().bowl(Runs(2)).state
        assertEquals(MatchPhase.FINISHED, finished.phase)

        val everything = listOf(
            Runs(1), Wide, NoBall, Byes(2), Wicket(Dismissal.BOWLED), EndInnings,
            StartSecondInnings, MatchEvent.SwapStrike, MatchEvent.BowlerChosen(2),
            MatchEvent.OpenersChosen(2, 3), MatchEvent.NewBatterChosen(4)
        )
        everything.forEach { event ->
            assertFalse("$event was allowed after the match", engine.canRecord(finished, event))
        }
    }

    // Replay

    @Test
    fun `replaying the saved events gives the same score as recording them one by one`() {
        val script = settings.script()
            .bowl(Runs(4), Wide, Runs(1), Wicket(Dismissal.BOWLED), Byes(2), Runs(6), NoBall)

        val replayed = engine.replay(settings, script.events)

        assertEquals(script.state, replayed)
    }

    @Test
    fun `replay skips an event the rules refuse`() {
        val replayed = engine.replay(settings, listOf(Runs(4)))

        assertEquals(0, replayed.currentInnings.runs)
        assertEquals(PendingChoice.OPENERS, replayed.pending)
    }
}
