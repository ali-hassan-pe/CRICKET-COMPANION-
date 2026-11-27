package com.gullycricket.domain.history

import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.Wicket
import com.gullycricket.testing.MatchScript
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import org.junit.Assert.assertEquals
import org.junit.Test

/** The story line under each result on the history list, from the saved totals alone. */
class MatchStoryTest {

    /** One over, 4 a side: Team 1 makes 6 off the over, so the chase needs 7 off 6 balls. */
    private val settings = matchSettings(oversPerInnings = 1, playersPerSide = 4)
    private val chase = settings.script().repeat(6, Runs(1)).startChase()

    private fun MatchScript.story(): MatchStory = completed().toHistoryEntry().story()

    @Test
    fun `a chase won early counts the legal balls to spare`() {
        val story = chase.bowl(Runs(6), MatchEvent.Wide).story()

        assertEquals(MatchStory.WonWithBallsToSpare(5), story)
    }

    @Test
    fun `a chase won with the last ball of the innings is won off the last ball`() {
        val story = chase.repeat(5, Runs(1)).bowl(Runs(2)).story()

        assertEquals(MatchStory.WonOffLastBall, story)
    }

    @Test
    fun `the side batting first that stays ahead defended its total`() {
        val story = chase.repeat(6, Runs(0)).story()

        assertEquals(MatchStory.Defended(winner = TeamSide.TEAM_ONE, runs = 6), story)
    }

    @Test
    fun `a defended total names the side that batted first, whichever team it is`() {
        val story = matchSettings(
            oversPerInnings = 1,
            playersPerSide = 4,
            battingFirst = TeamSide.TEAM_TWO
        ).script()
            .repeat(6, Runs(2))
            .startChase()
            .bowl(Wicket(Dismissal.BOWLED), Wicket(Dismissal.CAUGHT), Wicket(Dismissal.LBW))
            .story()

        assertEquals(MatchStory.Defended(winner = TeamSide.TEAM_TWO, runs = 12), story)
    }

    @Test
    fun `a first innings the umpire ended still sets the total that was defended`() {
        val story = settings.script()
            .bowl(Runs(4))
            .startChase()
            .repeat(6, Runs(0))
            .story()

        assertEquals(MatchStory.Defended(winner = TeamSide.TEAM_ONE, runs = 4), story)
    }

    @Test
    fun `level scores give the runs both sides made`() {
        val story = chase.repeat(6, Runs(1)).story()

        assertEquals(MatchStory.ScoresLevel(runs = 6), story)
    }

    @Test
    fun `a chase the umpire ended short of the target ended early`() {
        val story = chase.bowl(Runs(2)).record(MatchEvent.EndInnings).story()

        assertEquals(MatchStory.EndedEarly, story)
    }

    @Test
    fun `a chase the umpire ended level ended early, not level after a full innings`() {
        val story = chase.bowl(Runs(6)).record(MatchEvent.EndInnings).story()

        assertEquals(MatchStory.EndedEarly, story)
    }
}
