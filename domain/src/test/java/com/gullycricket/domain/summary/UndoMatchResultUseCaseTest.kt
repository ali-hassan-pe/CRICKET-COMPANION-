package com.gullycricket.domain.summary

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchPhase
import com.gullycricket.domain.scoring.ScoringEngine
import com.gullycricket.testing.FakeActiveMatchRepository
import com.gullycricket.testing.FakeCompletedMatchRepository
import com.gullycricket.testing.completed
import com.gullycricket.testing.match
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The guidelines' "Undo from the final result removes the saved history entry" (§7.4). */
class UndoMatchResultUseCaseTest {

    private val engine = ScoringEngine()
    private val settings = matchSettings(oversPerInnings = 1, playersPerSide = 4)

    /** Team 1 makes 6; Team 2 wins with a six and then a single. */
    private val finished = settings.script().repeat(6, Runs(1)).startChase().bowl(Runs(6), Runs(1))
    private val saved = finished.completed(MATCH_ID)

    private val history = FakeCompletedMatchRepository(saved)
    private var active = FakeActiveMatchRepository()

    private fun undo() = UndoMatchResultUseCase(history, history, active, active, engine)

    @Test
    fun `undo reopens the match one ball earlier and removes its result from history`() = runTest {
        val result = undo()(MatchId(MATCH_ID))

        assertEquals(DataResult.Success(MatchId(MATCH_ID)), result)
        val reopened = active.currentMatch
        assertEquals(finished.events.dropLast(1), reopened?.events)
        assertTrue(history.storedMatches.isEmpty())
        val state = engine.replay(settings, reopened?.events.orEmpty())
        assertEquals(MatchPhase.SECOND_INNINGS, state.phase)
        assertEquals(6, state.currentInnings.runs)
        assertTrue(state.isReadyToScore)
    }

    @OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle, runCurrent
    @Test
    fun `closing the summary while undoing still reopens the match and removes its result`() =
        runTest {
            active.saveDelayMillis = SLOW_SAVE_MILLIS
            val undoing = launch { undo()(MatchId(MATCH_ID)) }
            runCurrent()

            // The screen is closed mid-save: its ViewModel's scope is cancelled.
            undoing.cancel()
            advanceUntilIdle()

            assertEquals(finished.events.dropLast(1), active.currentMatch?.events)
            assertTrue(history.storedMatches.isEmpty())
        }

    @Test
    fun `undo after the umpire ended the match takes back End innings`() = runTest {
        val endedEarly = settings.script()
            .repeat(6, Runs(1))
            .startChase()
            .bowl(Runs(2))
            .record(MatchEvent.EndInnings)
        val history = FakeCompletedMatchRepository(endedEarly.completed(MATCH_ID))

        UndoMatchResultUseCase(history, history, active, active, engine)(MatchId(MATCH_ID))

        assertEquals(endedEarly.events.dropLast(1), active.currentMatch?.events)
    }

    @Test
    fun `undo never replaces a different match that is being played`() = runTest {
        val other = match("other-match", settings, settings.script().bowl(Runs(4)).events)
        active = FakeActiveMatchRepository(other)

        val result = undo()(MatchId(MATCH_ID))

        assertEquals(DataResult.Error(AppError.InvalidInput), result)
        assertEquals(other, active.currentMatch)
        assertEquals(listOf(saved), history.storedMatches)
    }

    @Test
    fun `undo replaces the same match left behind after a failed clear`() = runTest {
        active = FakeActiveMatchRepository(saved.match)

        val result = undo()(MatchId(MATCH_ID))

        assertTrue(result is DataResult.Success)
        assertEquals(finished.events.dropLast(1), active.currentMatch?.events)
    }

    @Test
    fun `a match that is not in history is not found`() = runTest {
        assertEquals(DataResult.Error(AppError.NotFound), undo()(MatchId("unknown-match")))
        assertNull(active.currentMatch)
    }

    @Test
    fun `storage errors while reading are reported and change nothing`() = runTest {
        history.readError = AppError.Storage
        assertEquals(DataResult.Error(AppError.Storage), undo()(MatchId(MATCH_ID)))

        history.readError = null
        active.readError = AppError.Storage
        assertEquals(DataResult.Error(AppError.Storage), undo()(MatchId(MATCH_ID)))

        assertEquals(listOf(saved), history.storedMatches)
        assertTrue(active.savedMatches.isEmpty())
    }

    @Test
    fun `if the match can't be reopened its result stays in history`() = runTest {
        active.saveError = AppError.Storage

        val result = undo()(MatchId(MATCH_ID))

        assertEquals(DataResult.Error(AppError.Storage), result)
        assertEquals(listOf(saved), history.storedMatches)
        assertNull(active.currentMatch)
    }

    @Test
    fun `if the result can't be removed the reopened match is cleared again`() = runTest {
        history.deleteError = AppError.Storage

        val result = undo()(MatchId(MATCH_ID))

        assertEquals(DataResult.Error(AppError.Storage), result)
        assertEquals(listOf(saved), history.storedMatches)
        assertNull(active.currentMatch)
        assertEquals(1, active.clearRequests)
    }

    private companion object {
        const val MATCH_ID = "match-1"
        const val SLOW_SAVE_MILLIS = 1_000L
    }
}
