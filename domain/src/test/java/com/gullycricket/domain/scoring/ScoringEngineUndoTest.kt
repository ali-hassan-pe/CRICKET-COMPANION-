package com.gullycricket.domain.scoring

import com.gullycricket.domain.scoring.MatchEvent.BowlerChosen
import com.gullycricket.domain.scoring.MatchEvent.Byes
import com.gullycricket.domain.scoring.MatchEvent.EndInnings
import com.gullycricket.domain.scoring.MatchEvent.NewBatterChosen
import com.gullycricket.domain.scoring.MatchEvent.NoBall
import com.gullycricket.domain.scoring.MatchEvent.OpenersChosen
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.StartSecondInnings
import com.gullycricket.domain.scoring.MatchEvent.SwapStrike
import com.gullycricket.domain.scoring.MatchEvent.Wicket
import com.gullycricket.domain.scoring.MatchEvent.Wide
import com.gullycricket.testing.MatchScript
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** SCO-05 and the guidelines' undo cases (§7.4). */
class ScoringEngineUndoTest {

    private val engine = ScoringEngine()
    private val settings = matchSettings(oversPerInnings = 2, playersPerSide = 4)

    /** The state after Undo, worked out the way the app does it. */
    private fun MatchScript.afterUndo(): MatchState = engine.replay(settings, engine.undo(events))

    @Test
    fun `undo restores the exact previous state after each kind of ball`() {
        val balls = listOf(
            Runs(0), Runs(1), Runs(2), Runs(3), Runs(4), Runs(6), Wide, NoBall, Byes(1),
            Byes(4), Wicket(Dismissal.BOWLED), Wicket(Dismissal.RUN_OUT, BatterEnd.NON_STRIKER)
        )
        balls.forEach { ball ->
            val before = settings.script().bowl(Runs(4), Wide).makePicks()
            val expected = before.state

            val after = before.bowl(ball)

            assertEquals("undo after $ball", expected, after.afterUndo())
        }
    }

    @Test
    fun `undo with nothing recorded does nothing`() {
        assertEquals(emptyList<MatchEvent>(), engine.undo(emptyList()))
        assertFalse(engine.start(settings).canUndo)
    }

    @Test
    fun `undo is available once anything is recorded`() {
        assertTrue(settings.script().record(OpenersChosen(0, 1)).state.canUndo)
    }

    @Test
    fun `undo works back to the first ball and then to the opening picks`() {
        val script = settings.script().bowl(Runs(1), Runs(2), Runs(3))
        var events = script.events

        repeat(3) { events = engine.undo(events) }
        val beforeFirstBall = engine.replay(settings, events)
        assertEquals(0, beforeFirstBall.currentInnings.runs)
        assertTrue(beforeFirstBall.isReadyToScore)

        events = engine.undo(events)
        assertEquals(emptyList<MatchEvent>(), events)
        assertEquals(PendingChoice.OPENERS, engine.replay(settings, events).pending)
    }

    @Test
    fun `undo after a wicket brings the wicket back, not only the new batter`() {
        val script = settings.script().bowl(Runs(2), Wicket(Dismissal.CAUGHT)).makePicks()
        assertEquals(NewBatterChosen(2), script.events.last())

        val after = script.afterUndo()

        assertEquals(0, after.currentInnings.wickets)
        assertEquals(2, after.currentInnings.runs)
        assertEquals(0, after.currentInnings.striker)
        assertTrue(after.isReadyToScore)
    }

    @Test
    fun `undo after the next bowler is picked brings back the over's last ball`() {
        val script = settings.script().repeat(6, Runs(1)).makePicks()
        assertEquals(BowlerChosen(1), script.events.last())

        val after = script.afterUndo()

        assertEquals(5, after.currentInnings.legalBalls)
        assertEquals(0, after.currentInnings.bowler)
        assertEquals(5, after.currentInnings.thisOver.size)
    }

    @Test
    fun `undoing the ball that ended an innings returns to that innings`() {
        val script = settings.script().repeat(12, Runs(1))
        assertEquals(MatchPhase.INNINGS_BREAK, script.state.phase)

        val after = script.afterUndo()

        assertEquals(MatchPhase.FIRST_INNINGS, after.phase)
        assertEquals(11, after.currentInnings.legalBalls)
        assertTrue(after.isReadyToScore)
    }

    @Test
    fun `undoing end innings keeps the last ball`() {
        val script = settings.script().bowl(Runs(4)).record(EndInnings)

        val after = script.afterUndo()

        assertEquals(MatchPhase.FIRST_INNINGS, after.phase)
        assertEquals(4, after.currentInnings.runs)
    }

    @Test
    fun `undo works across the innings break`() {
        val script = settings.script().bowl(Runs(6)).record(EndInnings).record(StartSecondInnings)
        var events = script.events

        events = engine.undo(events)
        assertEquals(MatchPhase.INNINGS_BREAK, engine.replay(settings, events).phase)

        events = engine.undo(events)
        val firstInnings = engine.replay(settings, events)
        assertEquals(MatchPhase.FIRST_INNINGS, firstInnings.phase)
        assertEquals(6, firstInnings.currentInnings.runs)
    }

    @Test
    fun `undo before the first chasing ball takes back the opening picks, then the start`() {
        val script = settings.script().bowl(Runs(6)).startChase()
        var events = script.events

        events = engine.undo(events)
        val picksUndone = engine.replay(settings, events)
        assertEquals(MatchPhase.SECOND_INNINGS, picksUndone.phase)
        assertEquals(PendingChoice.OPENERS, picksUndone.pending)

        events = engine.undo(events)
        assertEquals(MatchPhase.INNINGS_BREAK, engine.replay(settings, events).phase)
    }

    @Test
    fun `undo from the final result returns to the second innings`() {
        val script = settings.script().bowl(Runs(1)).startChase().bowl(Runs(0), Runs(2))
        assertEquals(MatchPhase.FINISHED, script.state.phase)

        val after = script.afterUndo()

        assertEquals(MatchPhase.SECOND_INNINGS, after.phase)
        assertEquals(0, after.currentInnings.runs)
        assertEquals(1, after.currentInnings.legalBalls)
        assertTrue(after.isReadyToScore)
    }

    @Test
    fun `undoing a strike swap swaps back`() {
        val script = settings.script().makePicks().record(SwapStrike)

        val after = script.afterUndo()

        assertEquals(0, after.currentInnings.striker)
    }

    @Test
    fun `undo leaves no trace in the figures`() {
        val script = settings.script().bowl(Runs(6), Wicket(Dismissal.BOWLED)).makePicks()

        val innings = script.afterUndo().currentInnings

        assertEquals(BatterScore(player = 0, runs = 6, balls = 1, sixes = 1), innings.batter(0))
        assertEquals(BowlerFigures(player = 0, legalBalls = 1, runs = 6), innings.figures(0))
        assertEquals(2, innings.batters.size)
    }
}
