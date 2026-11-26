package com.gullycricket.domain.summary

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.result.ResultCalculator
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.ScoringEngine
import com.gullycricket.testing.FakeActiveMatchRepository
import com.gullycricket.testing.FakeClock
import com.gullycricket.testing.FakeCompletedMatchRepository
import com.gullycricket.testing.completed
import com.gullycricket.testing.match
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** SUM-01, SUM-06 and SUM-09: history first, otherwise finish the match that just ended. */
class LoadSummaryUseCaseTest {

    private val engine = ScoringEngine()
    private val settings = matchSettings(oversPerInnings = 1, playersPerSide = 4)

    /** Team 1 makes 6; Team 2 wins with a six and a single. */
    private val finished = settings.script().repeat(6, Runs(1)).startChase().bowl(Runs(6), Runs(1))
    private val finishedMatch = match(MATCH_ID, settings, finished.events)

    private var history = FakeCompletedMatchRepository()
    private var active = FakeActiveMatchRepository(finishedMatch)

    private fun loadSummary(): LoadSummaryUseCase {
        val builder = MatchSummaryBuilder(
            engine = engine,
            finishDetailsCalculator = FinishDetailsCalculator(engine),
            playerOfTheMatchPicker = PlayerOfTheMatchPicker()
        )
        val finishMatch = FinishMatchUseCase(
            activeMatchReader = active,
            activeMatchWriter = active,
            completedMatchWriter = history,
            engine = engine,
            resultCalculator = ResultCalculator(),
            clock = FakeClock()
        )
        return LoadSummaryUseCase(history, finishMatch, active, active, engine, builder)
    }

    @Test
    fun `the match that just ended is finished, saved once and summarised`() = runTest {
        val result = loadSummary()(MatchId(MATCH_ID))

        val summary = (result as DataResult.Success).data
        assertEquals(listOf(summary.completed), history.storedMatches)
        assertEquals(engine.replay(settings, finished.events), summary.scorecard)
        assertNull(active.currentMatch)
    }

    @Test
    fun `a match already in history is shown from there and not saved again`() = runTest {
        val saved = finished.completed(MATCH_ID)
        history = FakeCompletedMatchRepository(saved)
        active = FakeActiveMatchRepository()

        val result = loadSummary()(MatchId(MATCH_ID))

        assertEquals(saved, (result as DataResult.Success).data.completed)
        assertTrue(history.savedMatches.isEmpty())
    }

    @Test
    fun `loading the same summary again, as after rotation or reopening, keeps one row`() =
        runTest {
            val load = loadSummary()

            load(MatchId(MATCH_ID))
            load(MatchId(MATCH_ID))
            load(MatchId(MATCH_ID))

            assertEquals(1, history.savedMatches.size)
            assertEquals(1, history.storedMatches.size)
        }

    @Test
    fun `a finished match left behind after a failed clear is cleared on the next load`() =
        runTest {
            history = FakeCompletedMatchRepository(finished.completed(MATCH_ID))

            loadSummary()(MatchId(MATCH_ID))

            assertNull(active.currentMatch)
            assertTrue(history.savedMatches.isEmpty())
        }

    @Test
    fun `an unfinished match is never cleared by loading a summary`() = runTest {
        history = FakeCompletedMatchRepository(finished.completed(MATCH_ID))
        val reopened = match(MATCH_ID, settings, engine.undo(finished.events))
        val otherMatch = match("other-match", settings, settings.script().bowl(Runs(2)).events)

        active = FakeActiveMatchRepository(reopened)
        loadSummary()(MatchId(MATCH_ID))
        assertEquals(reopened, active.currentMatch)

        active = FakeActiveMatchRepository(otherMatch)
        loadSummary()(MatchId(MATCH_ID))
        assertEquals(otherMatch, active.currentMatch)
        assertEquals(0, active.clearRequests)
    }

    @Test
    fun `a storage error becomes an error`() = runTest {
        history.readError = AppError.Storage

        assertEquals(DataResult.Error(AppError.Storage), loadSummary()(MatchId(MATCH_ID)))
        assertTrue(history.savedMatches.isEmpty())
    }

    @Test
    fun `a failed save is reported and the match stays unfinished`() = runTest {
        history.saveError = AppError.Storage

        assertEquals(DataResult.Error(AppError.Storage), loadSummary()(MatchId(MATCH_ID)))
        assertEquals(finishedMatch, active.currentMatch)
    }

    @Test
    fun `a match that is not finished is not found`() = runTest {
        active = FakeActiveMatchRepository(
            match(MATCH_ID, settings, settings.script().bowl(Runs(4)).events)
        )

        assertEquals(DataResult.Error(AppError.NotFound), loadSummary()(MatchId(MATCH_ID)))
        assertEquals(
            DataResult.Error(AppError.NotFound),
            loadSummary()(MatchId("unknown-match"))
        )
    }

    @Test
    fun `the latest finished match is the one the Summary tab opens`() = runTest {
        val older = finished.completed("older", finishedAtMillis = FakeClock.FIXED_TIME_MILLIS)
        val newer = finished.completed("newer", finishedAtMillis = FakeClock.FIXED_TIME_MILLIS + 1)
        history = FakeCompletedMatchRepository(newer, older)
        val findLatest = FindLatestFinishedMatchUseCase(history)

        assertEquals(DataResult.Success(MatchId("newer")), findLatest())

        history = FakeCompletedMatchRepository()
        assertEquals(DataResult.Success(null), FindLatestFinishedMatchUseCase(history)())
    }

    private companion object {
        const val MATCH_ID = "match-1"
    }
}
