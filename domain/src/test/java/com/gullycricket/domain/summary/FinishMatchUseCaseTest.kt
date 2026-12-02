package com.gullycricket.domain.summary

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.history.InningsTotals
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.result.MatchResult
import com.gullycricket.domain.result.ResultCalculator
import com.gullycricket.domain.scoring.InningsEnd
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.ScoringEngine
import com.gullycricket.testing.FakeActiveMatchRepository
import com.gullycricket.testing.FakeClock
import com.gullycricket.testing.FakeCompletedMatchRepository
import com.gullycricket.testing.MatchScript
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

/** SUM-06, SUM-07 and SUM-10: finishing the match saves it to history exactly once. */
class FinishMatchUseCaseTest {

    /** One over, 4 a side. Team 1 makes 6, Team 2 chases. */
    private val settings = matchSettings(oversPerInnings = 1, playersPerSide = 4)
    private val chase: MatchScript = settings.script().repeat(6, Runs(1)).startChase()

    /** Team 2 passes 6 with a wide on the third ball. */
    private val finished: MatchScript = settings.script()
        .repeat(6, Runs(1))
        .startChase()
        .bowl(Runs(4), Runs(2), MatchEvent.Wide)

    private val clock = FakeClock()
    private val history = FakeCompletedMatchRepository()
    private var active = FakeActiveMatchRepository(match(MATCH_ID, settings, finished.events))

    private fun finishMatch() = FinishMatchUseCase(
        activeMatchReader = active,
        activeMatchWriter = active,
        completedMatchWriter = history,
        engine = ScoringEngine(),
        resultCalculator = ResultCalculator(),
        clock = clock
    )

    @Test
    fun `finishing saves both scores, the result and the time to history`() = runTest {
        val result = finishMatch()(MatchId(MATCH_ID))

        val saved = (result as DataResult.Success).data
        assertEquals(listOf(saved), history.storedMatches)
        assertEquals(match(MATCH_ID, settings, finished.events), saved.match)
        assertEquals(
            InningsTotals(
                battingSide = TeamSide.TEAM_ONE,
                runs = 6,
                wickets = 0,
                legalBalls = 6,
                wides = 0,
                noBalls = 0,
                byes = 0,
                end = InningsEnd.OVERS_COMPLETE
            ),
            saved.firstInnings
        )
        assertEquals(
            InningsTotals(
                battingSide = TeamSide.TEAM_TWO,
                runs = 7,
                wickets = 0,
                legalBalls = 2,
                wides = 1,
                noBalls = 0,
                byes = 0,
                end = InningsEnd.TARGET_REACHED
            ),
            saved.secondInnings
        )
        assertEquals(MatchResult.WonByWickets(TeamSide.TEAM_TWO, wickets = 3), saved.result)
        assertEquals(FakeClock.FIXED_TIME_MILLIS, saved.finishedAtMillis)
    }

    @Test
    fun `the unfinished match is cleared after saving`() = runTest {
        finishMatch()(MatchId(MATCH_ID))

        assertNull(active.currentMatch)
        assertEquals(1, active.clearRequests)
    }

    @Test
    fun `when saving fails the unfinished match is kept, so nothing is lost`() = runTest {
        history.saveError = AppError.Storage

        val result = finishMatch()(MatchId(MATCH_ID))

        assertEquals(DataResult.Error(AppError.Storage), result)
        assertEquals(match(MATCH_ID, settings, finished.events), active.currentMatch)
        assertEquals(0, active.clearRequests)
        assertTrue(history.storedMatches.isEmpty())
    }

    @Test
    fun `running finish twice leaves one history row`() = runTest {
        val first = finishMatch()(MatchId(MATCH_ID))
        val second = finishMatch()(MatchId(MATCH_ID))

        assertTrue(first is DataResult.Success)
        // The unfinished match is gone, so there is nothing left to finish.
        assertEquals(DataResult.Error(AppError.NotFound), second)
        assertEquals(1, history.storedMatches.size)
    }

    @Test
    fun `finishing again after the unfinished match could not be cleared still keeps one row`() =
        runTest {
            active.clearError = AppError.Storage

            finishMatch()(MatchId(MATCH_ID))
            clock.now += LATER_MILLIS
            val again = finishMatch()(MatchId(MATCH_ID))

            assertTrue(again is DataResult.Success)
            assertEquals(2, history.savedMatches.size)
            assertEquals(1, history.storedMatches.size)
        }

    @Test
    fun `a match that is still being played is not found`() = runTest {
        active = FakeActiveMatchRepository(match(MATCH_ID, settings, chase.bowl(Runs(4)).events))

        val result = finishMatch()(MatchId(MATCH_ID))

        assertEquals(DataResult.Error(AppError.NotFound), result)
        assertTrue(history.savedMatches.isEmpty())
        assertEquals(0, active.clearRequests)
    }

    @Test
    fun `another match, or none, is not found`() = runTest {
        assertEquals(DataResult.Error(AppError.NotFound), finishMatch()(MatchId("other-match")))

        active = FakeActiveMatchRepository()
        assertEquals(DataResult.Error(AppError.NotFound), finishMatch()(MatchId(MATCH_ID)))
        assertTrue(history.savedMatches.isEmpty())
    }

    @OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle, runCurrent
    @Test
    fun `closing the summary while the result is saving still finishes the match`() = runTest {
        history.saveDelayMillis = SLOW_SAVE_MILLIS
        val finishing = launch { finishMatch()(MatchId(MATCH_ID)) }
        runCurrent()

        // The screen is closed mid-save: its ViewModel's scope is cancelled.
        finishing.cancel()
        advanceUntilIdle()

        assertEquals(MATCH_ID, history.storedMatches.single().id.value)
        assertNull(active.currentMatch)
    }

    @Test
    fun `a storage error while reading the unfinished match is reported`() = runTest {
        active.readError = AppError.Storage

        assertEquals(DataResult.Error(AppError.Storage), finishMatch()(MatchId(MATCH_ID)))
        assertTrue(history.savedMatches.isEmpty())
    }

    private companion object {
        const val MATCH_ID = "match-1"
        const val LATER_MILLIS = 60_000L
        const val SLOW_SAVE_MILLIS = 1_000L
    }
}
