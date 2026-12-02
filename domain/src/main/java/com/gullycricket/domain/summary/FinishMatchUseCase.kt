package com.gullycricket.domain.summary

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.Clock
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.history.CompletedMatchWriter
import com.gullycricket.domain.history.totals
import com.gullycricket.domain.match.ActiveMatchReader
import com.gullycricket.domain.match.ActiveMatchWriter
import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.result.ResultCalculator
import com.gullycricket.domain.scoring.ScoringEngine
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Finishes the unfinished match (SUM-06, SUM-07): works out the result, saves the match to
 * history, and only then clears the unfinished match. If saving fails, the unfinished match is
 * kept, so nothing is lost and the user can try again. History keeps one row per match id, so
 * finishing the same match twice still leaves one row.
 *
 * Once saving starts it runs to the end, even if the screen that asked is closed part-way and
 * its scope is cancelled: otherwise a finished match could be left looking unfinished.
 */
class FinishMatchUseCase @Inject constructor(
    private val activeMatchReader: ActiveMatchReader,
    private val activeMatchWriter: ActiveMatchWriter,
    private val completedMatchWriter: CompletedMatchWriter,
    private val engine: ScoringEngine,
    private val resultCalculator: ResultCalculator,
    private val clock: Clock
) {
    suspend operator fun invoke(id: MatchId): DataResult<CompletedMatch> {
        val active = when (val read = activeMatchReader.observeActiveMatch().first()) {
            is DataResult.Success -> read.data
            is DataResult.Error -> return read
        }
        // Not saved, or still being played: there is no result to show (SUM-10).
        val completed = active?.takeIf { it.id == id }?.let(::complete)
            ?: return DataResult.Error(AppError.NotFound)
        return withContext(NonCancellable) {
            when (val saved = completedMatchWriter.saveCompletedMatch(completed)) {
                is DataResult.Success -> {
                    // The result is safe in history now. If clearing fails, the next load of
                    // this summary clears it (LoadSummaryUseCase).
                    activeMatchWriter.clearActiveMatch()
                    DataResult.Success(completed)
                }

                is DataResult.Error -> saved
            }
        }
    }

    /** The match with its result, or null while it is still being played. */
    private fun complete(match: Match): CompletedMatch? {
        val state = engine.replay(match.settings, match.events)
        val result = resultCalculator.resultOf(state) ?: return null
        val first = state.firstInnings.totals() ?: return null
        val second = state.secondInnings?.totals() ?: return null
        return CompletedMatch(
            match = match,
            firstInnings = first,
            secondInnings = second,
            result = result,
            finishedAtMillis = clock.nowMillis()
        )
    }
}
