package com.gullycricket.domain.history

import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.InningsEnd
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** SUM-04: the numbers saved for each innings. */
class InningsTotalsTest {

    private val settings = matchSettings(oversPerInnings = 1, playersPerSide = 4)

    @Test
    fun `a finished innings keeps its score, overs, extras and how it ended`() {
        val innings = settings.script()
            .bowl(Runs(4), MatchEvent.Wide, MatchEvent.NoBall, MatchEvent.Byes(2))
            .repeat(4, Runs(1))
            .state
            .firstInnings

        assertEquals(
            InningsTotals(
                battingSide = TeamSide.TEAM_ONE,
                runs = 12,
                wickets = 0,
                legalBalls = 6,
                wides = 1,
                noBalls = 1,
                byes = 2,
                end = InningsEnd.OVERS_COMPLETE
            ),
            innings.totals()
        )
        assertEquals(4, innings.totals()?.extras)
    }

    @Test
    fun `an innings still being played has no totals yet`() {
        val innings = settings.script().bowl(Runs(4)).state.firstInnings

        assertNull(innings.totals())
    }
}
