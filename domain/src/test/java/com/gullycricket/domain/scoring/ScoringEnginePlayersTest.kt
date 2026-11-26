package com.gullycricket.domain.scoring

import com.gullycricket.domain.scoring.MatchEvent.BowlerChosen
import com.gullycricket.domain.scoring.MatchEvent.Byes
import com.gullycricket.domain.scoring.MatchEvent.NewBatterChosen
import com.gullycricket.domain.scoring.MatchEvent.NoBall
import com.gullycricket.domain.scoring.MatchEvent.OpenersChosen
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.SwapStrike
import com.gullycricket.domain.scoring.MatchEvent.Wicket
import com.gullycricket.domain.scoring.MatchEvent.Wide
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batters, bowlers and their figures: the player details the neon design shows. */
class ScoringEnginePlayersTest {

    private val engine = ScoringEngine()
    private val settings = matchSettings(oversPerInnings = 5, playersPerSide = 6)

    // Picks before the first ball

    @Test
    fun `the first ball needs the opening batters, then the bowler`() {
        val start = engine.start(settings)
        assertEquals(PendingChoice.OPENERS, start.pending)
        assertFalse(engine.canRecord(start, Runs(1)))

        val openers = engine.record(start, OpenersChosen(striker = 2, nonStriker = 4))
        assertEquals(PendingChoice.BOWLER, openers?.pending)
        assertFalse(engine.canRecord(requireNotNull(openers), Runs(1)))

        val ready = requireNotNull(engine.record(openers, BowlerChosen(3)))
        assertNull(ready.pending)
        assertTrue(ready.isReadyToScore)
        assertEquals(2, ready.currentInnings.striker)
        assertEquals(4, ready.currentInnings.nonStriker)
        assertEquals(3, ready.currentInnings.bowler)
    }

    @Test
    fun `the openers must be two different players from the squad`() {
        val start = engine.start(settings)

        assertFalse(engine.canRecord(start, OpenersChosen(1, 1)))
        assertFalse(engine.canRecord(start, OpenersChosen(0, 6)))
        assertFalse(engine.canRecord(start, OpenersChosen(-1, 0)))
        assertTrue(engine.canRecord(start, OpenersChosen(5, 0)))
    }

    @Test
    fun `a pick is refused when it is not the one due`() {
        val start = engine.start(settings)

        assertFalse(engine.canRecord(start, BowlerChosen(0)))
        assertFalse(engine.canRecord(start, NewBatterChosen(2)))
    }

    // Strike

    @Test
    fun `odd runs change the strike and even runs keep it`() {
        listOf(1 to true, 3 to true, 0 to false, 2 to false, 4 to false, 6 to false)
            .forEach { (runs, swaps) ->
                val innings = settings.script().bowl(Runs(runs)).state.currentInnings
                val expectedStriker = if (swaps) 1 else 0

                assertEquals("striker after $runs", expectedStriker, innings.striker)
            }
    }

    @Test
    fun `odd byes change the strike and four byes keep it`() {
        assertEquals(1, settings.script().bowl(Byes(1)).state.currentInnings.striker)
        assertEquals(0, settings.script().bowl(Byes(4)).state.currentInnings.striker)
    }

    @Test
    fun `wides and no balls keep the strike`() {
        assertEquals(0, settings.script().bowl(Wide, NoBall).state.currentInnings.striker)
    }

    @Test
    fun `the batters change ends at the end of an over`() {
        val innings = settings.script().repeat(6, Runs(0)).state.currentInnings

        assertEquals(1, innings.striker)
        assertEquals(0, innings.nonStriker)
    }

    @Test
    fun `a single off the last ball keeps that batter on strike for the next over`() {
        val innings = settings.script().repeat(5, Runs(0)).bowl(Runs(1)).state.currentInnings

        assertEquals(0, innings.striker)
    }

    @Test
    fun `swap strike changes ends without bowling a ball`() {
        val state = settings.script().makePicks().record(SwapStrike).state

        assertEquals(1, state.currentInnings.striker)
        assertEquals(0, state.currentInnings.nonStriker)
        assertEquals(0, state.currentInnings.legalBalls)
    }

    @Test
    fun `swap strike needs two batters at the crease`() {
        assertFalse(engine.canRecord(engine.start(settings), SwapStrike))
        val wicket = settings.script().bowl(Wicket(Dismissal.BOWLED)).state

        assertFalse(engine.canRecord(wicket, SwapStrike))
    }

    // Bowlers

    @Test
    fun `a new over needs a new bowler, and the last over's bowler cannot bowl it`() {
        val state = settings.script().repeat(6, Runs(1)).state
        assertEquals(PendingChoice.BOWLER, state.pending)
        assertNull(state.currentInnings.bowler)
        assertEquals(0, state.currentInnings.lastOverBowler)

        assertFalse(engine.canRecord(state, BowlerChosen(0)))
        assertTrue(engine.canRecord(state, BowlerChosen(2)))
    }

    @Test
    fun `the bowler must be in the bowling side's squad`() {
        val state = settings.script().record(OpenersChosen(0, 1)).state

        assertFalse(engine.canRecord(state, BowlerChosen(6)))
        assertFalse(engine.canRecord(state, BowlerChosen(-1)))
    }

    @Test
    fun `a bowler's figures count legal balls, runs, wickets and maidens`() {
        val state = settings.script()
            // Over 1 (bowler 0): a maiden with a wicket.
            .bowl(Runs(0), Runs(0), Wicket(Dismissal.BOWLED), Runs(0), Runs(0), Runs(0))
            // Over 2 (bowler 1): 4 + wide + byes (not the bowler's) + run out (not his wicket).
            .bowl(Runs(4), Wide, Byes(2), Wicket(Dismissal.RUN_OUT), Runs(1), Runs(0), Runs(2))
            .state
        val innings = state.currentInnings

        assertEquals(
            BowlerFigures(player = 0, legalBalls = 6, maidens = 1, runs = 0, wickets = 1),
            innings.figures(0)
        )
        assertEquals(
            BowlerFigures(player = 1, legalBalls = 6, maidens = 0, runs = 8, wickets = 0),
            innings.figures(1)
        )
    }

    @Test
    fun `an over of only byes is a maiden, and an over with a wide is not`() {
        val byesOver = settings.script().repeat(6, Byes(1)).state.currentInnings
        assertEquals(1, byesOver.figures(0)?.maidens)

        val wideOver = settings.script().bowl(Wide).repeat(6, Runs(0)).state.currentInnings
        assertEquals(0, wideOver.figures(0)?.maidens)
    }

    @Test
    fun `a bowler coming back keeps the figures from earlier overs`() {
        val innings = settings.script()
            .repeat(6, Runs(1))
            .repeat(6, Runs(0))
            .bowl(Runs(4))
            .state.currentInnings

        assertEquals(2, innings.bowlers.size)
        assertEquals(
            BowlerFigures(player = 0, legalBalls = 7, maidens = 0, runs = 10, wickets = 0),
            innings.figures(0)
        )
    }

    // Batters

    @Test
    fun `a batter's score counts runs, balls faced, fours and sixes`() {
        val innings = settings.script()
            .bowl(Runs(4), Runs(6), Runs(2), Wide, NoBall, Byes(2), Runs(0))
            .state.currentInnings

        // A wide is not a ball faced; a no ball is. Byes are faced but not the batter's runs.
        assertEquals(
            BatterScore(player = 0, runs = 12, balls = 6, fours = 1, sixes = 1),
            innings.batter(0)
        )
        assertEquals(BatterScore(player = 1), innings.batter(1))
    }

    @Test
    fun `a wicket asks for a new batter, who walks in at the out batter's end`() {
        val wicket = settings.script().bowl(Runs(0), Wicket(Dismissal.CAUGHT)).state
        assertEquals(PendingChoice.NEW_BATTER, wicket.pending)
        assertNull(wicket.currentInnings.striker)
        assertEquals(Dismissal.CAUGHT, wicket.currentInnings.batter(0)?.dismissal)

        val next = requireNotNull(engine.record(wicket, NewBatterChosen(4)))

        assertNull(next.pending)
        assertEquals(4, next.currentInnings.striker)
        assertEquals(1, next.currentInnings.nonStriker)
        assertEquals(listOf(0, 1, 4), next.currentInnings.batters.map { it.player })
    }

    @Test
    fun `a new batter must not have batted already`() {
        val wicket = settings.script().bowl(Wicket(Dismissal.BOWLED)).state

        assertFalse(engine.canRecord(wicket, NewBatterChosen(0)))
        assertFalse(engine.canRecord(wicket, NewBatterChosen(1)))
        assertFalse(engine.canRecord(wicket, NewBatterChosen(6)))
        assertTrue(engine.canRecord(wicket, NewBatterChosen(2)))
    }

    @Test
    fun `a wicket off the last ball asks for the new batter first, then the bowler`() {
        val script = settings.script().repeat(5, Runs(0)).bowl(Wicket(Dismissal.LBW))
        assertEquals(PendingChoice.NEW_BATTER, script.state.pending)

        script.record(NewBatterChosen(2))
        assertEquals(PendingChoice.BOWLER, script.state.pending)

        // Ends changed for the new over: the not-out batter faces, the new one waits.
        assertEquals(1, script.state.currentInnings.striker)
        assertEquals(2, script.state.currentInnings.nonStriker)
    }

    @Test
    fun `only a run out can dismiss the non-striker`() {
        val ready = settings.script().makePicks().state

        assertFalse(engine.canRecord(ready, Wicket(Dismissal.CAUGHT, BatterEnd.NON_STRIKER)))

        val runOut = requireNotNull(
            engine.record(ready, Wicket(Dismissal.RUN_OUT, BatterEnd.NON_STRIKER))
        )
        assertEquals(Dismissal.RUN_OUT, runOut.currentInnings.batter(1)?.dismissal)
        assertNull(runOut.currentInnings.batter(0)?.dismissal)
        assertEquals(0, runOut.currentInnings.striker)
        assertNull(runOut.currentInnings.nonStriker)
        // The striker still faced the ball.
        assertEquals(1, runOut.currentInnings.batter(0)?.balls)
    }

    @Test
    fun `the scorecard remembers which bowler took each wicket, except a run out`() {
        // Bowler 0 has the first batter caught; in the next over bowler 1 runs out the striker.
        val innings = settings.script()
            .bowl(Wicket(Dismissal.CAUGHT))
            .repeat(5, Runs(0))
            .bowl(Wicket(Dismissal.RUN_OUT))
            .state
            .currentInnings

        assertEquals(Dismissal.CAUGHT, innings.batter(0)?.dismissal)
        assertEquals(0, innings.batter(0)?.dismissedBy)
        assertEquals(Dismissal.RUN_OUT, innings.batter(1)?.dismissal)
        assertNull(innings.batter(1)?.dismissedBy)
        assertNull(innings.batter(2)?.dismissal)
        assertNull(innings.batter(2)?.dismissedBy)
    }

    @Test
    fun `the second innings has its own batters and bowlers`() {
        val state = settings.script()
            .bowl(Runs(4), Runs(1))
            .startChase()
            .bowl(Runs(2))
            .state

        val second = requireNotNull(state.secondInnings)
        assertEquals(listOf(0, 1), second.batters.map { it.player })
        assertEquals(2, second.batter(0)?.runs)
        assertEquals(1, second.bowlers.size)
        assertEquals(5, state.firstInnings.batter(0)?.runs)
    }

    @Test
    fun `the last ball of the innings is remembered for the status strip`() {
        val innings = settings.script().bowl(Runs(1), Wide).state.currentInnings

        assertEquals(BallInOver(Wide, over = 0, ball = 2), innings.lastBall)
    }
}
