package com.gullycricket.data.local.history

import android.database.sqlite.SQLiteException
import app.cash.turbine.test
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.history.MatchHistoryEntry
import com.gullycricket.domain.history.toHistoryEntry
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.Wicket
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The history list's mapping and error handling, with a DAO that can fail (the real database is
 * tested on a device).
 */
class RoomMatchHistoryRepositoryTest {

    private val settings = matchSettings(
        teamOneName = "Gully Kings",
        teamTwoName = "Street Tigers",
        oversPerInnings = 1,
        playersPerSide = 4,
        battingFirst = TeamSide.TEAM_TWO
    )

    /** Street Tigers bat first and make 9 with extras; Gully Kings win by 2 wickets. */
    private val chaseWon = settings.script()
        .bowl(Runs(4), MatchEvent.Wide, MatchEvent.NoBall, MatchEvent.Byes(2), Runs(1), Runs(0))
        .bowl(Runs(0), Runs(0))
        .startChase()
        .bowl(Wicket(Dismissal.BOWLED), Runs(6), Runs(4))
        .completed("match-1", finishedAtMillis = 1_000L)

    /** A tie, finished later. */
    private val tied = settings.script()
        .repeat(6, Runs(1))
        .startChase()
        .repeat(6, Runs(1))
        .completed("match-2", finishedAtMillis = 2_000L)

    private val dao = FakeMatchHistoryDao()

    private fun TestScope.repository() =
        RoomMatchHistoryRepository(dao, StandardTestDispatcher(testScheduler))

    @Test
    fun `rows become list entries with the same teams, totals and result`() = runTest {
        dao.rows.value = listOf(tied.toRow(), chaseWon.toRow())

        repository().observeMatchHistory().test {
            assertEquals(
                DataResult.Success(listOf(tied.toHistoryEntry(), chaseWon.toHistoryEntry())),
                awaitItem()
            )
        }
    }

    @Test
    fun `the list follows the table as it changes`() = runTest {
        repository().observeMatchHistory().test {
            assertEquals(DataResult.Success(emptyList<MatchHistoryEntry>()), awaitItem())

            dao.rows.value = listOf(chaseWon.toRow())
            assertEquals(DataResult.Success(listOf(chaseWon.toHistoryEntry())), awaitItem())
        }
    }

    @Test
    fun `a row this version can't read is left out, and the rest still show`() = runTest {
        dao.rows.value = listOf(tied.toRow().copy(result = "abandoned"), chaseWon.toRow())

        repository().observeMatchHistory().test {
            assertEquals(DataResult.Success(listOf(chaseWon.toHistoryEntry())), awaitItem())
        }
    }

    @Test
    fun `a database failure becomes a storage error`() = runTest {
        dao.failure = SQLiteException("no such table")

        repository().observeMatchHistory().test {
            assertEquals(DataResult.Error(AppError.Storage), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `clearing empties the table`() = runTest {
        dao.rows.value = listOf(tied.toRow(), chaseWon.toRow())

        assertEquals(DataResult.Success(Unit), repository().clearMatchHistory())

        assertEquals(emptyList<MatchHistoryRow>(), dao.rows.value)
    }

    @Test
    fun `a failed clear becomes a storage error`() = runTest {
        dao.failure = SQLiteException("disk I/O error")

        assertEquals(DataResult.Error(AppError.Storage), repository().clearMatchHistory())
    }

    /** The row Room would read back for this match. */
    private fun CompletedMatch.toRow(): MatchHistoryRow = toEntity().let { entity ->
        MatchHistoryRow(
            id = entity.id,
            finishedAt = entity.finishedAt,
            teamOneName = entity.teamOneName,
            teamTwoName = entity.teamTwoName,
            oversPerInnings = entity.oversPerInnings,
            playersPerSide = entity.playersPerSide,
            firstInnings = entity.firstInnings,
            secondInnings = entity.secondInnings,
            result = entity.result,
            winner = entity.winner,
            margin = entity.margin
        )
    }

    /** Rows in a live list, like Room's; every call throws [failure] when it is set. */
    private class FakeMatchHistoryDao : MatchHistoryDao {
        val rows = MutableStateFlow(emptyList<MatchHistoryRow>())

        var failure: SQLiteException? = null

        override fun observeAll(): Flow<List<MatchHistoryRow>> = flow {
            failure?.let { throw it }
            emitAll(rows)
        }

        override suspend fun deleteAll() {
            failure?.let { throw it }
            rows.value = emptyList()
        }
    }
}
