package com.gullycricket.domain.scoring

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.Wide
import com.gullycricket.testing.FakeActiveMatchRepository
import com.gullycricket.testing.match
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Record, undo and load: the scorepad's use cases (spec "Backend"). */
class ScoringUseCasesTest {

    private val engine = ScoringEngine()
    private val settings = matchSettings(oversPerInnings = 2, playersPerSide = 4)
    private val ready = settings.script().makePicks()
    private val readyMatch = match(settings = settings, events = ready.events)
    private val repository = FakeActiveMatchRepository(readyMatch)
    private val record = RecordEventUseCase(engine, repository)
    private val undo = UndoLastEventUseCase(engine, repository)
    private val load = LoadMatchUseCase(repository, engine)

    // Record (SCO-09)

    @Test
    fun `recording a ball saves the match with that ball added`() = runTest {
        val result = record(readyMatch, Runs(4))

        val scored = (result as DataResult.Success).data
        assertEquals(readyMatch.events + Runs(4), scored.match.events)
        assertEquals(4, scored.state.currentInnings.runs)
        assertEquals(scored.match, repository.currentMatch)
    }

    @Test
    fun `an event the rules refuse is not saved`() = runTest {
        val notReady = match(settings = settings)

        val result = record(notReady, Runs(4))

        assertEquals(DataResult.Error(AppError.InvalidInput), result)
        assertTrue(repository.savedMatches.isEmpty())
    }

    @Test
    fun `a failed save reports the error and keeps the saved match as it was`() = runTest {
        repository.saveError = AppError.Storage

        val result = record(readyMatch, Wide)

        assertEquals(DataResult.Error(AppError.Storage), result)
        assertEquals(readyMatch, repository.currentMatch)
    }

    // Undo (SCO-05)

    @Test
    fun `undo saves the match without its last ball`() = runTest {
        val played = match(settings = settings, events = ready.events + Runs(6))

        val result = undo(played)

        val scored = (result as DataResult.Success).data
        assertEquals(ready.events, scored.match.events)
        assertEquals(0, scored.state.currentInnings.runs)
        assertEquals(scored.match, repository.currentMatch)
    }

    @Test
    fun `undo with nothing recorded saves nothing`() = runTest {
        val empty = match(settings = settings)

        val result = undo(empty)

        assertEquals(empty, (result as DataResult.Success).data.match)
        assertTrue(repository.savedMatches.isEmpty())
    }

    @Test
    fun `a failed undo save reports the error`() = runTest {
        repository.saveError = AppError.Storage

        val result = undo(readyMatch)

        assertEquals(DataResult.Error(AppError.Storage), result)
        assertEquals(readyMatch, repository.currentMatch)
    }

    // Load

    @Test
    fun `loading returns the saved match with its score`() = runTest {
        val played = match(settings = settings, events = ready.events + Runs(2) + Wide)
        repository.saveActiveMatch(played)

        val result = load(played.id)

        val scored = (result as DataResult.Success).data
        assertEquals(played, scored.match)
        assertEquals(3, scored.state.currentInnings.runs)
    }

    @Test
    fun `loading a match that is not saved is not found`() = runTest {
        assertEquals(DataResult.Error(AppError.NotFound), load(MatchId("another-match")))

        repository.clearActiveMatch()
        assertEquals(DataResult.Error(AppError.NotFound), load(readyMatch.id))
    }

    @Test
    fun `a storage error while loading is reported`() = runTest {
        repository.readError = AppError.Storage

        assertEquals(DataResult.Error(AppError.Storage), load(readyMatch.id))
    }
}
