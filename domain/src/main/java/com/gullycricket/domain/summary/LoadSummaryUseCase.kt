package com.gullycricket.domain.summary

import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.history.CompletedMatchReader
import com.gullycricket.domain.match.ActiveMatchReader
import com.gullycricket.domain.match.ActiveMatchWriter
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.scoring.MatchPhase
import com.gullycricket.domain.scoring.ScoringEngine
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Opens a match's summary. It looks in history first (SUM-09); a match found there is never
 * saved again (SUM-06). A match not there yet is the one that has just ended, so it is finished
 * and saved now (SUM-01).
 */
class LoadSummaryUseCase @Inject constructor(
    private val completedMatchReader: CompletedMatchReader,
    private val finishMatch: FinishMatchUseCase,
    private val activeMatchReader: ActiveMatchReader,
    private val activeMatchWriter: ActiveMatchWriter,
    private val engine: ScoringEngine,
    private val summaryBuilder: MatchSummaryBuilder
) {
    suspend operator fun invoke(id: MatchId): DataResult<MatchSummary> {
        val saved = when (val found = completedMatchReader.findCompletedMatch(id)) {
            is DataResult.Success -> found.data
            is DataResult.Error -> return found
        }
        val completed = if (saved != null) {
            clearLeftover(id)
            saved
        } else {
            when (val finished = finishMatch(id)) {
                is DataResult.Success -> finished.data
                is DataResult.Error -> return finished
            }
        }
        return DataResult.Success(summaryBuilder.build(completed))
    }

    /**
     * If clearing the unfinished match failed right after it was saved, Setup still offers the
     * finished match on its resume card. It is safe in history, so clear it now. Errors are
     * ignored: the summary shows either way, and the next visit tries again.
     */
    private suspend fun clearLeftover(id: MatchId) {
        val read = activeMatchReader.observeActiveMatch().first()
        val active = (read as? DataResult.Success)?.data ?: return
        val finished = active.id == id &&
            engine.replay(active.settings, active.events).phase == MatchPhase.FINISHED
        if (finished) activeMatchWriter.clearActiveMatch()
    }
}
