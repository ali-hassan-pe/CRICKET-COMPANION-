package com.gullycricket.data.local.history

import android.database.sqlite.SQLiteException
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** The repository's error handling, with a DAO that can fail (the real database is tested on a device). */
class RoomCompletedMatchRepositoryTest {

    private val settings = matchSettings(oversPerInnings = 1, playersPerSide = 4)
    private val finished = settings.script().repeat(6, Runs(1)).startChase().bowl(Runs(6), Runs(1))
    private val dao = FakeCompletedMatchDao()

    private fun TestScope.repository() =
        RoomCompletedMatchRepository(dao, StandardTestDispatcher(testScheduler))

    @Test
    fun `a saved match can be found by its id`() = runTest {
        val match = finished.completed("match-3")
        val repository = repository()

        assertEquals(DataResult.Success(Unit), repository.saveCompletedMatch(match))

        assertEquals(DataResult.Success(match), repository.findCompletedMatch(MatchId("match-3")))
        assertEquals(
            DataResult.Success(MatchId("match-3")),
            repository.findLatestCompletedMatchId()
        )
    }

    @Test
    fun `an unknown id finds nothing, and empty history has no latest match`() = runTest {
        val repository = repository()

        assertEquals(DataResult.Success(null), repository.findCompletedMatch(MatchId("nope")))
        assertEquals(DataResult.Success(null), repository.findLatestCompletedMatchId())
    }

    @Test
    fun `a deleted match is gone`() = runTest {
        val repository = repository()
        repository.saveCompletedMatch(finished.completed("match-3"))

        assertEquals(DataResult.Success(Unit), repository.deleteCompletedMatch(MatchId("match-3")))

        assertEquals(DataResult.Success(null), repository.findCompletedMatch(MatchId("match-3")))
    }

    @Test
    fun `a database failure becomes a storage error`() = runTest {
        dao.failure = SQLiteException("disk I/O error")
        val repository = repository()
        val id = MatchId("match-1")

        assertEquals(
            DataResult.Error(AppError.Storage),
            repository.saveCompletedMatch(finished.completed())
        )
        assertEquals(DataResult.Error(AppError.Storage), repository.findCompletedMatch(id))
        assertEquals(DataResult.Error(AppError.Storage), repository.findLatestCompletedMatchId())
        assertEquals(DataResult.Error(AppError.Storage), repository.deleteCompletedMatch(id))
    }

    @Test
    fun `a database this version can't open becomes a storage error, not a crash`() = runTest {
        dao.failure = IllegalStateException("A migration from 2 to 1 was required but not found.")
        val repository = repository()

        assertEquals(DataResult.Error(AppError.Storage), repository.findLatestCompletedMatchId())
        assertEquals(
            DataResult.Error(AppError.Storage),
            repository.saveCompletedMatch(finished.completed())
        )
    }

    @Test(expected = CancellationException::class)
    fun `cancelling a read still cancels it`() = runTest {
        dao.failure = CancellationException("The screen was closed.")

        repository().findLatestCompletedMatchId()
    }

    @Test
    fun `a row that can't be read becomes a storage error`() = runTest {
        dao.upsert(finished.completed("match-1").toEntity().copy(events = "{broken"))

        assertEquals(
            DataResult.Error(AppError.Storage),
            repository().findCompletedMatch(MatchId("match-1"))
        )
    }

    /** Keeps rows in a map keyed by id, like the table's primary key. */
    private class FakeCompletedMatchDao : CompletedMatchDao {
        private val rows = linkedMapOf<String, CompletedMatchEntity>()

        /** When set, every call throws it. */
        var failure: RuntimeException? = null

        override suspend fun upsert(match: CompletedMatchEntity) {
            failure?.let { throw it }
            rows[match.id] = match
        }

        override suspend fun findById(id: String): CompletedMatchEntity? {
            failure?.let { throw it }
            return rows[id]
        }

        override suspend fun findLatestId(): String? {
            failure?.let { throw it }
            return rows.values.maxByOrNull { it.finishedAt }?.id
        }

        override suspend fun deleteById(id: String) {
            failure?.let { throw it }
            rows.remove(id)
        }
    }
}
