package com.gullycricket.domain.result

import com.gullycricket.domain.match.TeamSide

/** Who won a finished match, and by how much (the spec's result rules). */
sealed interface MatchResult {
    /** The side that batted first scored more, so it wins by the difference in runs. */
    data class WonByRuns(val winner: TeamSide, val runs: Int) : MatchResult

    /** The chasing side passed the target, so it wins by the wickets it had left. */
    data class WonByWickets(val winner: TeamSide, val wickets: Int) : MatchResult

    /** Both sides scored the same. Nobody wins. */
    data object Tied : MatchResult
}

/** The side that won, or null for a tie. */
val MatchResult.winningSide: TeamSide?
    get() = when (this) {
        is MatchResult.WonByRuns -> winner
        is MatchResult.WonByWickets -> winner
        MatchResult.Tied -> null
    }
