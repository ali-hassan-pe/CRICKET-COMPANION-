package com.gullycricket.data.local.history

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gullycricket.data.local.database.CricketCompanionDatabase
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The spec's database tests, on a device with an in-memory Room database. */
@RunWith(AndroidJUnit4::class)
class CompletedMatchDatabaseTest {

    private lateinit var database: CricketCompanionDatabase
    private lateinit var dao: CompletedMatchDao
    private lateinit var repository: RoomCompletedMatchRepository

    private val settings = matchSettings(
        teamOneName = "Gully Kings",
        teamTwoName = "Street Tigers",
        oversPerInnings = 1,
        playersPerSide = 4,
        teamOnePlayers = listOf("Sameer", "", "Zubair", "")
    )
    private val finished = settings.script().repeat(6, Runs(1)).startChase().bowl(Runs(6), Runs(1))

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CricketCompanionDatabase::class.java)
            .build()
        dao = database.completedMatchDao()
        repository = RoomCompletedMatchRepository(dao, Dispatchers.IO)
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun savingAndFindingById_returnsTheSameMatch() = runTest {
        val match = finished.completed("match-1")

        repository.saveCompletedMatch(match)

        assertEquals(DataResult.Success(match), repository.findCompletedMatch(MatchId("match-1")))
    }

    @Test
    fun savingTheSameIdTwice_keepsOneRow() = runTest {
        repository.saveCompletedMatch(finished.completed("match-1", finishedAtMillis = 1_000L))
        val again = finished.completed("match-1", finishedAtMillis = 2_000L)

        repository.saveCompletedMatch(again)

        assertEquals(1, database.finishedMatchRows())
        assertEquals(DataResult.Success(again), repository.findCompletedMatch(MatchId("match-1")))
    }

    @Test
    fun findingAnUnknownId_returnsNothing() = runTest {
        repository.saveCompletedMatch(finished.completed("match-1"))

        assertEquals(DataResult.Success(null), repository.findCompletedMatch(MatchId("unknown")))
        assertNull(dao.findById("unknown"))
    }

    @Test
    fun theLatestMatch_isTheOneThatFinishedLast() = runTest {
        repository.saveCompletedMatch(finished.completed("older", finishedAtMillis = 1_000L))
        repository.saveCompletedMatch(finished.completed("newest", finishedAtMillis = 3_000L))
        repository.saveCompletedMatch(finished.completed("middle", finishedAtMillis = 2_000L))

        assertEquals(DataResult.Success(MatchId("newest")), repository.findLatestCompletedMatchId())
    }

    @Test
    fun deletingById_removesOnlyThatMatch() = runTest {
        repository.saveCompletedMatch(finished.completed("match-1"))
        repository.saveCompletedMatch(finished.completed("match-2"))

        repository.deleteCompletedMatch(MatchId("match-1"))

        assertEquals(1, database.finishedMatchRows())
        assertNull(dao.findById("match-1"))
        assertEquals("match-2", dao.findById("match-2")?.id)
    }
}
