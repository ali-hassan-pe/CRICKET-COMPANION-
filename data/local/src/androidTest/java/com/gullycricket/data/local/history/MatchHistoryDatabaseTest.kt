package com.gullycricket.data.local.history

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.gullycricket.data.local.database.CricketCompanionDatabase
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.history.toHistoryEntry
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The spec's Screen 4 database tests, on a device with an in-memory Room database. */
@RunWith(AndroidJUnit4::class)
class MatchHistoryDatabaseTest {

    private lateinit var database: CricketCompanionDatabase
    private lateinit var matches: RoomCompletedMatchRepository
    private lateinit var history: RoomMatchHistoryRepository

    private val finished = matchSettings(
        teamOneName = "Gully Kings",
        teamTwoName = "لاہور قلندرز",
        oversPerInnings = 1,
        playersPerSide = 4
    ).script().repeat(6, Runs(1)).startChase().bowl(Runs(6), Runs(1))

    private val oldest = finished.completed("match-1", finishedAtMillis = 1_000L)
    private val middle = finished.completed("match-2", finishedAtMillis = 2_000L)
    private val newest = finished.completed("match-3", finishedAtMillis = 3_000L)

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CricketCompanionDatabase::class.java)
            .build()
        matches = RoomCompletedMatchRepository(database.completedMatchDao(), Dispatchers.IO)
        history = RoomMatchHistoryRepository(database.matchHistoryDao(), Dispatchers.IO)
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    private suspend fun save(vararg completed: CompletedMatch) =
        completed.forEach { matches.saveCompletedMatch(it) }

    private fun entries(vararg completed: CompletedMatch) =
        DataResult.Success(completed.map { it.toHistoryEntry() })

    @Test
    fun theList_comesBackNewestFirst() = runTest {
        save(middle, oldest, newest)

        assertEquals(entries(newest, middle, oldest), history.observeMatchHistory().first())
    }

    @Test
    fun theList_emitsAgainAfterAnInsert() = runTest {
        save(oldest)

        history.observeMatchHistory().test {
            assertEquals(entries(oldest), awaitItem())

            save(newest)

            assertEquals(entries(newest, oldest), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deletingById_removesOnlyThatMatch() = runTest {
        save(oldest, middle, newest)

        matches.deleteCompletedMatch(MatchId("match-2"))

        assertEquals(entries(newest, oldest), history.observeMatchHistory().first())
    }

    @Test
    fun deletingAll_emptiesTheTable() = runTest {
        save(oldest, middle, newest)

        assertEquals(DataResult.Success(Unit), history.clearMatchHistory())

        assertEquals(entries(), history.observeMatchHistory().first())
        assertEquals(0, database.completedMatchDao().count())
    }

    @Test
    fun aRestoredMatch_returnsToItsPlace_withItsWholeScorecard() = runTest {
        save(oldest, middle, newest)
        matches.deleteCompletedMatch(middle.id)

        matches.saveCompletedMatch(middle)

        assertEquals(entries(newest, middle, oldest), history.observeMatchHistory().first())
        assertEquals(DataResult.Success(middle), matches.findCompletedMatch(middle.id))
    }

    @Test
    fun anEmptyTable_listsNothing() = runTest {
        val list = history.observeMatchHistory().first()

        assertTrue((list as DataResult.Success).data.isEmpty())
    }
}
