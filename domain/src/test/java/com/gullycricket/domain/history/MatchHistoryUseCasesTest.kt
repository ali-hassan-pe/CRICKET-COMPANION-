package com.gullycricket.domain.history

import app.cash.turbine.test
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.testing.FakeCompletedMatchRepository
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The spec's HIS-02, HIS-06 and HIS-07 unit tests: listing, deleting, restoring and clearing. */
class MatchHistoryUseCasesTest {

    private val settings = matchSettings(oversPerInnings = 1, playersPerSide = 4)
    private val finished = settings.script().repeat(6, Runs(1)).startChase().bowl(Runs(6), Runs(1))

    private val oldest = finished.completed("match-1", finishedAtMillis = 1_000L)
    private val middle = finished.completed("match-2", finishedAtMillis = 2_000L)
    private val newest = finished.completed("match-3", finishedAtMillis = 3_000L)

    private val history = FakeCompletedMatchRepository(middle, oldest, newest)

    private fun entries(vararg matches: CompletedMatch) =
        DataResult.Success(matches.map { it.toHistoryEntry() })

    // HIS-02 and HIS-03

    @Test
    fun `the list is newest first, whatever order storage gives`() = runTest {
        val shuffled = object : MatchHistoryReader {
            override fun observeMatchHistory(): Flow<DataResult<List<MatchHistoryEntry>>> =
                flowOf(entries(middle, oldest, newest))
        }

        ObserveMatchHistoryUseCase(shuffled)().test {
            assertEquals(entries(newest, middle, oldest), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `the list updates by itself when a match is saved or deleted`() = runTest {
        val history = FakeCompletedMatchRepository(oldest)

        ObserveMatchHistoryUseCase(history)().test {
            assertEquals(entries(oldest), awaitItem())

            history.saveCompletedMatch(newest)
            assertEquals(entries(newest, oldest), awaitItem())

            history.deleteCompletedMatch(oldest.id)
            assertEquals(entries(newest), awaitItem())
        }
    }

    @Test
    fun `a storage error reaches the screen`() = runTest {
        history.historyError = AppError.Storage

        ObserveMatchHistoryUseCase(history)().test {
            assertEquals(DataResult.Error(AppError.Storage), awaitItem())
            awaitComplete()
        }
    }

    // HIS-07

    @Test
    fun `deleting one match removes only that match and hands it back whole`() = runTest {
        val result = DeleteMatchUseCase(history, history)(middle.id)

        assertEquals(DataResult.Success(middle), result)
        assertEquals(setOf(oldest, newest), history.storedMatches.toSet())
    }

    @Test
    fun `deleting a match that is already gone succeeds with nothing to undo`() = runTest {
        val result = DeleteMatchUseCase(history, history)(MatchId("gone"))

        assertEquals(DataResult.Success(null), result)
        assertEquals(3, history.storedMatches.size)
    }

    @Test
    fun `a match that can't be read can still be deleted, with nothing to undo`() = runTest {
        history.readError = AppError.Storage

        val result = DeleteMatchUseCase(history, history)(middle.id)

        assertEquals(DataResult.Success(null), result)
        assertEquals(listOf(newest, oldest).toSet(), history.storedMatches.toSet())
    }

    @Test
    fun `a match that can't be read and can't be deleted reports the error`() = runTest {
        history.readError = AppError.Storage
        history.deleteError = AppError.Storage

        val result = DeleteMatchUseCase(history, history)(middle.id)

        assertEquals(DataResult.Error(AppError.Storage), result)
        assertEquals(3, history.storedMatches.size)
    }

    @Test
    fun `a failed delete keeps the match`() = runTest {
        history.deleteError = AppError.Storage

        val result = DeleteMatchUseCase(history, history)(middle.id)

        assertEquals(DataResult.Error(AppError.Storage), result)
        assertTrue(middle in history.storedMatches)
    }

    @Test
    fun `undo restores a deleted match to its place in the list`() = runTest {
        val deleted = DeleteMatchUseCase(history, history)(middle.id)
        val match = (deleted as DataResult.Success).data ?: error("Nothing was deleted")

        assertEquals(DataResult.Success(Unit), RestoreMatchUseCase(history)(match))

        ObserveMatchHistoryUseCase(history)().test {
            assertEquals(entries(newest, middle, oldest), awaitItem())
        }
        assertEquals(DataResult.Success(middle), history.findCompletedMatch(middle.id))
    }

    @Test
    fun `a failed restore says so`() = runTest {
        history.deleteCompletedMatch(middle.id)
        history.saveError = AppError.Storage

        assertEquals(DataResult.Error(AppError.Storage), RestoreMatchUseCase(history)(middle))
        assertEquals(2, history.storedMatches.size)
    }

    // HIS-06

    @Test
    fun `clear history deletes every match`() = runTest {
        assertEquals(DataResult.Success(Unit), ClearMatchHistoryUseCase(history)())

        assertTrue(history.storedMatches.isEmpty())
    }

    @Test
    fun `a failed clear keeps every match`() = runTest {
        history.clearError = AppError.Storage

        assertEquals(DataResult.Error(AppError.Storage), ClearMatchHistoryUseCase(history)())
        assertEquals(3, history.storedMatches.size)
    }

    @Test
    fun `a list entry carries the match's teams, format, totals, result and finish time`() {
        val entry = newest.toHistoryEntry()

        assertEquals(newest.id, entry.id)
        assertEquals(settings.teamOneName, entry.teamOneName)
        assertEquals(settings.teamTwoName, entry.teamTwoName)
        assertEquals(1, entry.oversPerInnings)
        assertEquals(4, entry.playersPerSide)
        assertEquals(newest.firstInnings, entry.firstInnings)
        assertEquals(newest.secondInnings, entry.secondInnings)
        assertEquals(newest.result, entry.result)
        assertEquals(3_000L, entry.finishedAtMillis)
        assertEquals(settings.teamTwoName, entry.teamName(newest.secondInnings.battingSide))
    }
}
