package com.gullycricket.data.local.activematch

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.BatterEnd
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.testing.match
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreActiveMatchRepositoryTest {

    @get:Rule
    val temporaryFolder: TemporaryFolder = TemporaryFolder.builder().assureDeletion().build()

    private fun TestScope.createRepository() = DataStoreActiveMatchRepository(
        DataStoreFactory.create(
            serializer = ActiveMatchSerializer,
            scope = backgroundScope,
            produceFile = { File(temporaryFolder.root, "active_match.json") }
        )
    )

    private val file: File
        get() = File(temporaryFolder.root, "active_match.json")

    @OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle
    @Test
    fun `the unfinished match survives the app being closed and opened again`() = runTest {
        val saved = match(
            id = "match-8",
            settings = matchSettings(oversPerInnings = 3, playersPerSide = 5),
            events = matchSettings(oversPerInnings = 3, playersPerSide = 5).script()
                .bowl(MatchEvent.Runs(4), MatchEvent.Wide, MatchEvent.Wicket(Dismissal.CAUGHT))
                .events
        )
        // The first run of the app: its store lives as long as the app does.
        val firstRun = CoroutineScope(StandardTestDispatcher(testScheduler) + Job())
        DataStoreActiveMatchRepository(activeMatchDataStore(file, firstRun)).saveActiveMatch(saved)
        firstRun.cancel()
        advanceUntilIdle()

        // The app is opened again: a new store reads the same file from disk.
        val reopened = DataStoreActiveMatchRepository(activeMatchDataStore(file, backgroundScope))

        assertEquals(DataResult.Success(saved), reopened.observeActiveMatch().first())
    }

    @Test
    fun `a file this version can't read starts again with no match, and is kept aside`() = runTest {
        // Written by a newer version that knows a kind of ball this one doesn't.
        val newer = """{"match":{"id":"m-1","teamOneName":"A","teamTwoName":"B",""" +
            """"oversPerInnings":1,"playersPerSide":2,"battingFirst":"team_one",""" +
            """"events":[{"type":"leg_byes","runs":1}]}}"""
        file.writeText(newer)
        val repository =
            DataStoreActiveMatchRepository(activeMatchDataStore(file, backgroundScope))

        assertEquals(DataResult.Success(null), repository.observeActiveMatch().first())
        assertEquals(newer, File(temporaryFolder.root, UNREADABLE_COPY).readText())
    }

    @Test
    fun `no unfinished match is read as null`() = runTest {
        val repository = createRepository()

        assertEquals(DataResult.Success(null), repository.observeActiveMatch().first())
    }

    @Test
    fun `a saved match is read back with all its settings`() = runTest {
        val repository = createRepository()
        val saved = match(
            id = "match-7",
            settings = matchSettings(
                oversPerInnings = 12,
                playersPerSide = 9,
                battingFirst = TeamSide.TEAM_TWO
            )
        )

        val result = repository.saveActiveMatch(saved)

        assertEquals(DataResult.Success(Unit), result)
        assertEquals(DataResult.Success(saved), repository.observeActiveMatch().first())
    }

    @Test
    fun `a match with squads and recorded balls is read back exactly, every ball in order`() =
        runTest {
            val repository = createRepository()
            val settings = matchSettings(
                oversPerInnings = 2,
                playersPerSide = 4,
                teamOnePlayers = listOf("Sameer", "", "Ali", "Bilal"),
                teamTwoPlayers = listOf("Rohan", "Kabir", "", "")
            )
            val played = settings.script()
                .bowl(MatchEvent.Runs(4), MatchEvent.Wide, MatchEvent.Byes(1), MatchEvent.NoBall)
                .bowl(MatchEvent.Wicket(Dismissal.RUN_OUT, BatterEnd.NON_STRIKER))
                .makePicks()
                .record(MatchEvent.SwapStrike)
                .record(MatchEvent.EndInnings)
                .record(MatchEvent.StartSecondInnings)
            val saved = match(settings = settings, events = played.events)

            repository.saveActiveMatch(saved)

            assertEquals(DataResult.Success(saved), repository.observeActiveMatch().first())
        }

    @Test
    fun `saving a new match replaces the unfinished one`() = runTest {
        val repository = createRepository()
        repository.saveActiveMatch(match(id = "match-1"))

        repository.saveActiveMatch(match(id = "match-2"))

        assertEquals(
            DataResult.Success(match(id = "match-2")),
            repository.observeActiveMatch().first()
        )
    }

    @Test
    fun `clearing removes the unfinished match`() = runTest {
        val repository = createRepository()
        repository.saveActiveMatch(match(id = "match-1"))

        val result = repository.clearActiveMatch()

        assertEquals(DataResult.Success(Unit), result)
        assertEquals(DataResult.Success(null), repository.observeActiveMatch().first())
    }

    @Test
    fun `a failed clear returns a storage error`() = runTest {
        val repository = DataStoreActiveMatchRepository(BrokenDataStore())

        assertEquals(DataResult.Error(AppError.Storage), repository.clearActiveMatch())
    }

    @Test
    fun `a failed save returns a storage error`() = runTest {
        val repository = DataStoreActiveMatchRepository(BrokenDataStore())

        assertEquals(DataResult.Error(AppError.Storage), repository.saveActiveMatch(match()))
    }

    @Test
    fun `a failed read emits a storage error`() = runTest {
        val repository = DataStoreActiveMatchRepository(BrokenDataStore())

        assertEquals(DataResult.Error(AppError.Storage), repository.observeActiveMatch().first())
    }

    /** A DataStore whose disk always fails. */
    private class BrokenDataStore : DataStore<StoredActiveMatch> {
        override val data: Flow<StoredActiveMatch> = flow { throw IOException("Disk unavailable") }

        override suspend fun updateData(
            transform: suspend (t: StoredActiveMatch) -> StoredActiveMatch
        ): StoredActiveMatch = throw IOException("Disk full")
    }
}
