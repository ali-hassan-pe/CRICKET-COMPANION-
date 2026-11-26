package com.gullycricket.domain.summary

import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.scoring.MatchState

/** Everything the Summary shows about a finished match. */
data class MatchSummary(
    val completed: CompletedMatch,
    /** Every batter and bowler, worked out again from the saved events. */
    val scorecard: MatchState,
    val finish: FinishDetails,
    /** Null when nobody scored a point (no runs off the bat and no wickets). */
    val playerOfTheMatch: PlayerOfTheMatch?
)
