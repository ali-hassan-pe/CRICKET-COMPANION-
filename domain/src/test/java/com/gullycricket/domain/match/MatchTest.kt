package com.gullycricket.domain.match

import app.cash.turbine.test
import com.gullycricket.domain.common.DataResult
import com.gullycricket.testing.FakeActiveMatchRepository
import com.gullycricket.testing.match
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchTest {

    @Test
    fun `each team's opponent is the other team`() {
        assertEquals(TeamSide.TEAM_TWO, TeamSide.TEAM_ONE.opponent)
        assertEquals(TeamSide.TEAM_ONE, TeamSide.TEAM_TWO.opponent)
    }

    @Test
    fun `generated match ids are not blank and differ`() {
        val generator = UuidMatchIdGenerator()

        val first = generator.newId()
        val second = generator.newId()

        assertTrue(first.value.isNotBlank())
        assertNotEquals(first, second)
    }

    @Test
    fun `observing the unfinished match follows the repository`() = runTest {
        val repository = FakeActiveMatchRepository()
        val observeActiveMatch = ObserveActiveMatchUseCase(repository)

        observeActiveMatch().test {
            assertEquals(DataResult.Success(null), awaitItem())

            repository.saveActiveMatch(match())

            assertEquals(DataResult.Success(match()), awaitItem())
        }
    }
}
