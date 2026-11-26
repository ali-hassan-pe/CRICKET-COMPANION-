package com.gullycricket.domain.summary

import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.result.MatchResult
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchPhase
import com.gullycricket.domain.scoring.MatchState
import com.gullycricket.domain.scoring.ScoringEngine
import javax.inject.Inject

/**
 * Works out how a finished match ended: the balls the winners had to spare, what the chasing
 * side needed before the last ball, and who hit the winning runs. The last ball is found by
 * replaying every event except it.
 */
class FinishDetailsCalculator @Inject constructor(private val engine: ScoringEngine) {

    fun detailsOf(completed: CompletedMatch, scorecard: MatchState): FinishDetails {
        val events = completed.match.events
        // A finished match takes no more events, so its last event is the ball that ended it,
        // or "End innings" when the umpire ended the match.
        val lastBall = events.lastOrNull() as? MatchEvent.Delivery
        val beforeLastBall = lastBall?.let {
            engine.replay(completed.settings, events.dropLast(1))
                .takeIf { state -> state.phase == MatchPhase.SECOND_INNINGS }
        }
        val chasingSideWon = completed.result is MatchResult.WonByWickets
        val winningStriker = beforeLastBall?.currentInnings?.striker
        return FinishDetails(
            ballsToSpare = if (chasingSideWon) scorecard.chase?.ballsLeft else null,
            beforeLastBall = beforeLastBall?.chase,
            winningHit = if (chasingSideWon && lastBall is MatchEvent.Runs &&
                winningStriker != null
            ) {
                WinningHit(batter = winningStriker, runs = lastBall.runs)
            } else {
                null
            }
        )
    }
}
