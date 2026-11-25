package com.gullycricket.domain.scoring

import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.ActiveMatchWriter
import com.gullycricket.domain.match.Match
import javax.inject.Inject

/**
 * Takes back the last thing recorded (SCO-05; see [ScoringEngine.undo]) and saves the match.
 * With nothing recorded it does nothing and saves nothing.
 */
class UndoLastEventUseCase @Inject constructor(
    private val engine: ScoringEngine,
    private val activeMatchWriter: ActiveMatchWriter
) {
    suspend operator fun invoke(match: Match): DataResult<ScoredMatch> {
        if (match.events.isEmpty()) {
            return DataResult.Success(
                ScoredMatch(match, engine.replay(match.settings, match.events))
            )
        }
        val updated = match.copy(events = engine.undo(match.events))
        return when (val saved = activeMatchWriter.saveActiveMatch(updated)) {
            is DataResult.Success ->
                DataResult.Success(
                    ScoredMatch(updated, engine.replay(updated.settings, updated.events))
                )

            is DataResult.Error -> saved
        }
    }
}
