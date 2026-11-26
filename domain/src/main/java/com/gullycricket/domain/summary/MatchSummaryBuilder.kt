package com.gullycricket.domain.summary

import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.scoring.ScoringEngine
import javax.inject.Inject

/** Turns a saved finished match into the Summary's scorecard, finish details and star player. */
class MatchSummaryBuilder @Inject constructor(
    private val engine: ScoringEngine,
    private val finishDetailsCalculator: FinishDetailsCalculator,
    private val playerOfTheMatchPicker: PlayerOfTheMatchPicker
) {
    fun build(completed: CompletedMatch): MatchSummary {
        val match = completed.match
        val scorecard = engine.replay(match.settings, match.events)
        return MatchSummary(
            completed = completed,
            scorecard = scorecard,
            finish = finishDetailsCalculator.detailsOf(completed, scorecard),
            playerOfTheMatch = playerOfTheMatchPicker.pick(scorecard, completed.result)
        )
    }
}
