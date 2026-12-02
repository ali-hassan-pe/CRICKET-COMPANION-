package com.gullycricket.data.local.history

import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.result.MatchResult
import com.gullycricket.domain.scoring.BatterEnd
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.InningsEnd
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** A finished match is saved in its own columns, and read back exactly as it was. */
class CompletedMatchMapperTest {

    /** Names in any script; 1 over, 4 a side; Team 2 bats first. */
    private val settings = matchSettings(
        teamOneName = "لاہور قلندرز",
        teamTwoName = "Street Tigers 🐯",
        oversPerInnings = 1,
        playersPerSide = 4,
        battingFirst = TeamSide.TEAM_TWO,
        teamOnePlayers = listOf("Sameer", "", "अर्जुन", ""),
        teamTwoPlayers = listOf("", "Farhan", "", "Bunty")
    )

    /** Every kind of event, and a chase won by wickets. */
    private val wonByWickets = settings.script()
        .bowl(Runs(4), MatchEvent.Wide, MatchEvent.NoBall, MatchEvent.Byes(2))
        .bowl(MatchEvent.Wicket(Dismissal.RUN_OUT, BatterEnd.NON_STRIKER))
        .makePicks()
        .record(MatchEvent.SwapStrike)
        .repeat(3, Runs(0))
        .startChase()
        .bowl(Runs(6), Runs(3))
        .completed(id = "match-9", finishedAtMillis = 1_234_567L)

    @Test
    fun `a match won by wickets is read back exactly as it was saved`() {
        assertEquals(wonByWickets, wonByWickets.toEntity().toDomain())
    }

    @Test
    fun `matches won by runs, tied, or ended by the umpire are read back exactly`() {
        val chase = settings.script().repeat(6, Runs(1)).startChase()
        val wonByRuns = settings.script().repeat(6, Runs(1)).startChase().repeat(6, Runs(0))
        val tied = chase.bowl(Runs(6)).repeat(5, Runs(0))
        val endedEarly = settings.script()
            .repeat(6, Runs(1))
            .startChase()
            .bowl(Runs(2))
            .record(MatchEvent.EndInnings)

        listOf(wonByRuns, tied, endedEarly).forEach { script ->
            val saved = script.completed()
            assertEquals(saved, saved.toEntity().toDomain())
        }
    }

    @Test
    fun `scores and the result have their own columns`() {
        val entity = wonByWickets.toEntity()

        assertEquals("match-9", entity.id)
        assertEquals(1_234_567L, entity.finishedAt)
        assertEquals("team_two", entity.battingFirst)
        assertEquals("won_by_wickets", entity.result)
        assertEquals("team_one", entity.winner)
        // Team 1 chased 9 without losing a wicket: 3 wickets left with 4 a side.
        assertEquals(3, entity.margin)
        assertEquals(
            InningsTotalsColumns(
                battingSide = "team_two",
                runs = 8,
                wickets = 1,
                legalBalls = 6,
                wides = 1,
                noBalls = 1,
                byes = 2,
                endReason = "overs_complete"
            ),
            entity.firstInnings
        )
        assertEquals("target_reached", entity.secondInnings.endReason)
    }

    @Test
    fun `a tie has no winner and no margin`() {
        val tied = settings.script()
            .repeat(6, Runs(1))
            .startChase()
            .bowl(Runs(6))
            .repeat(5, Runs(0))
            .completed()
            .toEntity()

        assertEquals("tied", tied.result)
        assertNull(tied.winner)
        assertEquals(0, tied.margin)
    }

    @Test
    fun `a row this version can't read is reported, not guessed`() {
        val entity = wonByWickets.toEntity()

        listOf(
            entity.copy(events = "not json"),
            entity.copy(teamOnePlayers = "[1, 2"),
            entity.copy(battingFirst = "team_three"),
            entity.copy(result = "abandoned"),
            entity.copy(result = "won_by_runs", winner = null),
            entity.copy(firstInnings = entity.firstInnings.copy(endReason = "rain"))
        ).forEach { unreadable ->
            assertThrows(IllegalArgumentException::class.java) { unreadable.toDomain() }
        }
    }

    /**
     * The codes the first version wrote into the table. Never edit them: rows saved then must
     * always read the same.
     */
    @Test
    fun `codes saved by the first version still read the same`() {
        assertEquals(TeamSide.TEAM_ONE, teamSide("team_one"))
        assertEquals(TeamSide.TEAM_TWO, teamSide("team_two"))
        assertEquals(
            MatchResult.WonByRuns(TeamSide.TEAM_ONE, 6),
            matchResult("won_by_runs", "team_one", 6)
        )
        assertEquals(
            MatchResult.WonByWickets(TeamSide.TEAM_TWO, 3),
            matchResult("won_by_wickets", "team_two", 3)
        )
        assertEquals(MatchResult.Tied, matchResult("tied", null, 0))

        val row = wonByWickets.toEntity()
        mapOf(
            "overs_complete" to InningsEnd.OVERS_COMPLETE,
            "all_out" to InningsEnd.ALL_OUT,
            "target_reached" to InningsEnd.TARGET_REACHED,
            "ended_by_umpire" to InningsEnd.ENDED_BY_UMPIRE
        ).forEach { (code, end) ->
            val saved = row.copy(firstInnings = row.firstInnings.copy(endReason = code))
            assertEquals(end, saved.toDomain().firstInnings.end)
        }
    }
}
