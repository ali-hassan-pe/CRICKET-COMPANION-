package com.gullycricket.domain.setup

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.testing.FakeActiveMatchRepository
import com.gullycricket.testing.FakeMatchIdGenerator
import com.gullycricket.testing.match
import com.gullycricket.testing.matchSettings
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** SET-07 and SET-08: creating and saving a match. */
class CreateMatchUseCaseTest {

    private val repository = FakeActiveMatchRepository()
    private val createMatch = CreateMatchUseCase(
        validator = MatchSetupValidator(),
        activeMatchWriter = repository,
        matchIdGenerator = FakeMatchIdGenerator()
    )

    @Test
    fun `saves trimmed names, overs and players`() = runTest {
        createMatch(
            matchSettings(
                teamOneName = "  Gully Boys ",
                teamTwoName = " Royal Challengers  ",
                oversPerInnings = 8,
                playersPerSide = 7,
                battingFirst = TeamSide.TEAM_TWO
            )
        )

        val expected = match(
            id = "match-1",
            settings = matchSettings(
                teamOneName = "Gully Boys",
                teamTwoName = "Royal Challengers",
                oversPerInnings = 8,
                playersPerSide = 7,
                battingFirst = TeamSide.TEAM_TWO,
                teamOnePlayers = List(7) { "" },
                teamTwoPlayers = List(7) { "" }
            )
        )
        assertEquals(expected, repository.currentMatch)
    }

    @Test
    fun `saves one tidied name per player, leaving unnamed places blank`() = runTest {
        createMatch(
            matchSettings(
                playersPerSide = 3,
                teamOnePlayers = listOf("  Sameer ", "", "Ali   Khan", "Extra name past the squad"),
                teamTwoPlayers = listOf("Rohan")
            )
        )

        val saved = repository.currentMatch?.settings
        assertEquals(listOf("Sameer", "", "Ali Khan"), saved?.teamOnePlayers)
        assertEquals(listOf("Rohan", "", ""), saved?.teamTwoPlayers)
    }

    @Test
    fun `two players with the same name in one squad stop the match being created`() = runTest {
        val result = createMatch(matchSettings(teamOnePlayers = listOf("Sameer", "sameer ")))

        assertEquals(DataResult.Error(AppError.InvalidInput), result)
        assertTrue(repository.savedMatches.isEmpty())
    }

    @Test
    fun `returns the new match id`() = runTest {
        val result = createMatch(matchSettings())

        assertEquals(DataResult.Success(MatchId("match-1")), result)
    }

    @Test
    fun `returns an error when saving fails`() = runTest {
        repository.saveError = AppError.Storage

        val result = createMatch(matchSettings())

        assertEquals(DataResult.Error(AppError.Storage), result)
    }

    @Test
    fun `invalid settings are rejected without saving`() = runTest {
        val result = createMatch(matchSettings(teamOneName = " "))

        assertEquals(DataResult.Error(AppError.InvalidInput), result)
        assertTrue(repository.savedMatches.isEmpty())
    }

    @Test
    fun `a new match replaces the unfinished one`() = runTest {
        createMatch(matchSettings(teamOneName = "Street Kings"))

        createMatch(matchSettings(teamOneName = "Lane Legends"))

        assertEquals(MatchId("match-2"), repository.currentMatch?.id)
        assertEquals("Lane Legends", repository.currentMatch?.settings?.teamOneName)
    }
}
