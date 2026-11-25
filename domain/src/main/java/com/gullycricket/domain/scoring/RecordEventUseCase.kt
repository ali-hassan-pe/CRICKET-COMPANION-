package com.gullycricket.domain.scoring

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.ActiveMatchWriter
import com.gullycricket.domain.match.Match
import javax.inject.Inject

/**
 * Records one event and saves the match straight away (SCO-09). An event the rules don't allow
 * now, such as a ball during the innings break, is refused and nothing is saved. If saving fails
 * the error comes back and the caller keeps the old score (SCO-12).
 */
class RecordEventUseCase @Inject constructor(
    private val engine: ScoringEngine,
    private val activeMatchWriter: ActiveMatchWriter
) {
    suspend operator fun invoke(match: Match, event: MatchEvent): DataResult<ScoredMatch> {
        val current = engine.replay(match.settings, match.events)
        val next = engine.record(current, event) ?: return DataResult.Error(AppError.InvalidInput)
        val updated = match.copy(events = match.events + event)
        return when (val saved = activeMatchWriter.saveActiveMatch(updated)) {
            is DataResult.Success -> DataResult.Success(ScoredMatch(updated, next))
            is DataResult.Error -> saved
        }
    }
}
