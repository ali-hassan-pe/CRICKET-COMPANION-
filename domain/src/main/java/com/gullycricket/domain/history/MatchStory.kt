package com.gullycricket.domain.history

import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.result.MatchResult
import com.gullycricket.domain.scoring.InningsEnd

/**
 * How a finished match was decided, told in one line under its result on the history list (the
 * design's story line). Worked out from the saved totals, so the list never replays a match. The
 * Summary words the same moments the same way.
 */
sealed interface MatchStory {
    /** The chasing side passed the target with the last ball of its innings. */
    data object WonOffLastBall : MatchStory

    /** The chasing side passed the target with [balls] legal balls to spare. */
    data class WonWithBallsToSpare(val balls: Int) : MatchStory

    /** [winner] batted first and kept the chasing side below its [runs]. */
    data class Defended(val winner: TeamSide, val runs: Int) : MatchStory

    /** Both sides made [runs]. */
    data class ScoresLevel(val runs: Int) : MatchStory

    /** The umpire ended the chase before it was decided. */
    data object EndedEarly : MatchStory
}

/** This match's story line. */
fun MatchHistoryEntry.story(): MatchStory {
    val endedEarly = secondInnings.end == InningsEnd.ENDED_BY_UMPIRE
    return when (val result = result) {
        is MatchResult.WonByWickets -> {
            val fullInnings = CricketConstants.ballsInInnings(oversPerInnings)
            val spare = (fullInnings - secondInnings.legalBalls).coerceAtLeast(0)
            if (spare == 0) MatchStory.WonOffLastBall else MatchStory.WonWithBallsToSpare(spare)
        }

        is MatchResult.WonByRuns -> if (endedEarly) {
            MatchStory.EndedEarly
        } else {
            MatchStory.Defended(winner = result.winner, runs = firstInnings.runs)
        }

        MatchResult.Tied -> if (endedEarly) {
            MatchStory.EndedEarly
        } else {
            MatchStory.ScoresLevel(runs = firstInnings.runs)
        }
    }
}
