package com.gullycricket.domain.result

import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.scoring.MatchPhase
import com.gullycricket.domain.scoring.MatchState
import javax.inject.Inject

/**
 * Works out the result of a finished match (spec "Result rules"), in plain Kotlin with no
 * Android code:
 * - the second side scored more: it wins by (players − 1 − wickets lost) wickets;
 * - it scored less: the first side wins by the difference in runs;
 * - the scores are level: the match is tied.
 */
class ResultCalculator @Inject constructor() {

    /** The result once [state] is finished, or null while the match is still being played. */
    fun resultOf(state: MatchState): MatchResult? {
        val first = state.firstInnings
        val second = state.secondInnings
        if (state.phase != MatchPhase.FINISHED || second == null) return null
        return when {
            second.runs > first.runs -> MatchResult.WonByWickets(
                winner = second.battingSide,
                wickets = CricketConstants.wicketsToAllOut(state.settings.playersPerSide) -
                    second.wickets
            )

            second.runs < first.runs -> MatchResult.WonByRuns(
                winner = first.battingSide,
                runs = first.runs - second.runs
            )

            else -> MatchResult.Tied
        }
    }
}
